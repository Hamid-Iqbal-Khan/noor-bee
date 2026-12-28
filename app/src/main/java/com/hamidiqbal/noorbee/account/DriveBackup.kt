package com.hamidiqbal.noorbee.account

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.hamidiqbal.noorbee.BuildConfig
import com.hamidiqbal.noorbee.data.NoorBeeDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

/** One backup in the parent's Drive. */
data class DriveBackupInfo(val id: String, val modifiedTime: String, val sizeBytes: Long)

/** Drive needs the parent's OK first: launch [pendingIntent], then call again. */
class DriveConsentNeeded(val pendingIntent: PendingIntent) : Exception("Google Drive permission needed")

/**
 * Learning progress backup in the parent's OWN Google Drive, in the hidden app folder
 * (drive.appdata: Noor Bee can only see its own backup file, never the parent's other files).
 * Nothing in here goes to the developer's Firebase.
 */
object DriveBackup {
    const val FILE_NAME = "noorbee-backup.zip"
    private const val PREFS = "noorbee_backup"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"

    private val http by lazy {
        OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
    }

    // ---------- permission ----------

    /** Returns a Drive access token, or throws [DriveConsentNeeded] when the parent must approve. */
    suspend fun accessToken(context: Context, allowPrompt: Boolean = true): String {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(AccountConfig.DRIVE_APPDATA_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(context).authorize(request).await()
        if (result.hasResolution()) {
            val pi = result.pendingIntent
            if (allowPrompt && pi != null) throw DriveConsentNeeded(pi)
            throw IllegalStateException("Google Drive isn't connected yet.")
        }
        return result.accessToken ?: throw IllegalStateException("Google Drive didn't answer. Please try again.")
    }

    /** Reads the token from the consent screen's result. */
    fun tokenFromConsent(context: Context, data: Intent?): String? = runCatching {
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).accessToken
    }.getOrNull()

    // ---------- Drive calls ----------

    suspend fun find(token: String): DriveBackupInfo? = withContext(Dispatchers.IO) {
        val url = "$API?spaces=appDataFolder&fields=files(id,name,modifiedTime,size)&orderBy=modifiedTime%20desc" +
            "&q=" + java.net.URLEncoder.encode("name='$FILE_NAME'", "UTF-8")
        val body = call(Request.Builder().url(url).header("Authorization", "Bearer $token").build())
        val files = JSONObject(body).optJSONArray("files") ?: return@withContext null
        if (files.length() == 0) return@withContext null
        val f = files.getJSONObject(0)
        DriveBackupInfo(f.getString("id"), f.optString("modifiedTime"), f.optString("size", "0").toLongOrNull() ?: 0)
    }

    /** Makes a fresh backup of this phone's progress and saves it to Drive (replacing the old one). */
    suspend fun backupNow(context: Context, token: String): DriveBackupInfo = withContext(Dispatchers.IO) {
        val zip = BackupArchive.create(context)
        val existing = find(token)
        val zipType = "application/zip".toMediaType()
        val json = if (existing == null) {
            val meta = JSONObject().put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder"))
            val multipart = MultipartBody.Builder().setType("multipart/related".toMediaType())
                .addPart(meta.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .addPart(zip.toRequestBody(zipType))
                .build()
            call(Request.Builder().url("$UPLOAD?uploadType=multipart&fields=id,modifiedTime,size")
                .header("Authorization", "Bearer $token").post(multipart).build())
        } else {
            call(Request.Builder().url("$UPLOAD/${existing.id}?uploadType=media&fields=id,modifiedTime,size")
                .header("Authorization", "Bearer $token").patch(zip.toRequestBody(zipType)).build())
        }
        val f = JSONObject(json)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("lastBackup", System.currentTimeMillis()).putBoolean("driveOn", true).apply()
        DriveBackupInfo(f.getString("id"), f.optString("modifiedTime"), zip.size.toLong())
    }

    /** Downloads the Drive backup and puts it back on this phone, then restarts the app. */
    suspend fun restore(context: Context, token: String, info: DriveBackupInfo) {
        val bytes = withContext(Dispatchers.IO) {
            val resp = http.newCall(Request.Builder().url("$API/${info.id}?alt=media")
                .header("Authorization", "Bearer $token").build()).execute()
            resp.use {
                if (!it.isSuccessful) throw IllegalStateException("Couldn't download the backup (${it.code}).")
                it.body.bytes()
            }
        }
        withContext(Dispatchers.IO) { BackupArchive.restore(context, bytes) }
        // the app restarts next: remember that sign-in is done and the backup is in use,
        // so the restarted app goes straight to the restored progress
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("driveOn", true).putBoolean("signin_seen", true).putBoolean("open_home_once", true)
            .putLong("lastBackup", System.currentTimeMillis()).commit()
        restartApp(context)
    }

    suspend fun delete(token: String) = withContext(Dispatchers.IO) {
        val existing = find(token) ?: return@withContext
        http.newCall(Request.Builder().url("$API/${existing.id}").header("Authorization", "Bearer $token").delete().build())
            .execute().close()
    }

    /** How many child profiles this phone has. */
    suspend fun childCount(context: Context): Int = runCatching {
        NoorBeeDatabase.getDatabase(context).dao.getAllProfilesFlow().first().size
    }.getOrDefault(0)

    fun lastBackup(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("lastBackup", 0)

    fun isOn(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("driveOn", false)

    /** True once, on the start right after a restore: the app then opens straight on the home screen. */
    fun takeOpenHomeOnce(context: Context): Boolean {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val v = p.getBoolean("open_home_once", false)
        if (v) p.edit().putBoolean("open_home_once", false).apply()
        return v
    }

    fun markOn(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("driveOn", true).apply()

    fun turnOff(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("driveOn", false).apply()

    /** Quiet backup when the app goes to the background: only if already approved, at most every 6 hours. */
    suspend fun autoBackupIfDue(context: Context) {
        if (!AccountConfig.enabled || !isOn(context)) return
        if (System.currentTimeMillis() - lastBackup(context) < TimeUnit.HOURS.toMillis(6)) return
        // never let an automatic backup of an empty phone replace a good backup
        if (childCount(context) == 0) return
        runCatching { backupNow(context, accessToken(context, allowPrompt = false)) }
    }

    private fun call(request: Request): String = http.newCall(request).execute().use { resp ->
        val text = resp.body.string()
        if (!resp.isSuccessful) {
            val msg = runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrNull()
            throw IllegalStateException("Google Drive: ${msg ?: "error ${resp.code}"}")
        }
        text
    }

    private fun restartApp(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        exitProcess(0)
    }
}

/**
 * The backup file: a zip of the app's own progress (Room database, progress settings and
 * parents' dua recordings). Sign-in data is never included.
 */
object BackupArchive {
    const val FORMAT = 1
    private const val DB_NAME = "noor_bee_database"
    private const val MAX_BYTES = 40L * 1024 * 1024

    /** Settings files that belong to Google/Firebase libraries or to the backup itself, not to the child's progress. */
    fun keepPrefs(fileName: String): Boolean {
        val n = fileName.removeSuffix(".xml")
        return fileName.endsWith(".xml") && !n.startsWith("com.google") && !n.startsWith("FirebaseHeartBeat") &&
            !n.startsWith("com.firebase") && n != "noorbee_backup" && !n.startsWith("WebView")
    }

    /** Only these folders may be written back, so a bad file can never touch anything else. */
    fun isAllowedEntry(name: String): Boolean {
        if (name.contains("..") || name.startsWith("/") || name.contains('\\')) return false
        return name == "databases/$DB_NAME" || name == "databases/$DB_NAME-wal" ||
            (name.startsWith("files/profile_pics/") && !name.removePrefix("files/profile_pics/").contains('/') && name.length > "files/profile_pics/".length) ||
            (name.startsWith("shared_prefs/") && keepPrefs(name.removePrefix("shared_prefs/")) && !name.removePrefix("shared_prefs/").contains('/')) ||
            (name.startsWith("files/dua_voice/") && !name.removePrefix("files/dua_voice/").contains('/') && name.length > "files/dua_voice/".length)
    }

    fun create(context: Context): ByteArray {
        // write everything from the database's journal into the main file first
        runCatching {
            NoorBeeDatabase.getDatabase(context).openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        }
        val dataDir = File(context.applicationInfo.dataDir)
        val files = mutableListOf<Pair<String, File>>()
        File(dataDir, "databases/$DB_NAME").takeIf { it.isFile }?.let { files += "databases/$DB_NAME" to it }
        // recent changes can still be in the journal next to the database; SQLite reads it back on open
        File(dataDir, "databases/$DB_NAME-wal").takeIf { it.isFile && it.length() > 0 }?.let { files += "databases/$DB_NAME-wal" to it }
        File(dataDir, "shared_prefs").listFiles()?.filter { it.isFile && keepPrefs(it.name) }?.sortedBy { it.name }
            ?.forEach { files += "shared_prefs/${it.name}" to it }
        File(context.filesDir, "dua_voice").listFiles()?.filter { it.isFile }?.sortedBy { it.name }
            ?.forEach { files += "files/dua_voice/${it.name}" to it }
        File(context.filesDir, "profile_pics").listFiles()?.filter { it.isFile }?.sortedBy { it.name }
            ?.forEach { files += "files/profile_pics/${it.name}" to it }
        return zip(files.map { (name, f) -> name to f.readBytes() })
    }

    fun zip(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("manifest.json"))
            z.write(JSONObject().put("format", FORMAT).put("app", BuildConfig.VERSION_NAME)
                .put("createdAt", System.currentTimeMillis()).toString().toByteArray())
            z.closeEntry()
            for ((name, bytes) in entries) {
                z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    /** Reads a backup; throws if it isn't a Noor Bee backup. Returns only the allowed entries. */
    fun read(bytes: ByteArray): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        var total = 0L
        var manifest = false
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val data = z.readBytes()
                total += data.size
                if (total > MAX_BYTES) throw IllegalStateException("The backup is too large.")
                when {
                    e.name == "manifest.json" -> manifest = JSONObject(String(data)).optInt("format") in 1..FORMAT
                    isAllowedEntry(e.name) -> entries[e.name] = data
                }
            }
        }
        if (!manifest) throw IllegalStateException("This isn't a Noor Bee backup.")
        return entries
    }

    fun restore(context: Context, bytes: ByteArray) {
        val entries = read(bytes)
        NoorBeeDatabase.closeForRestore()
        val dataDir = File(context.applicationInfo.dataDir)
        if (entries.containsKey("databases/$DB_NAME")) {
            // the backup's own journal (if any) is written below; old ones must not be mixed in
            listOf("-wal", "-shm", "-journal").forEach { File(dataDir, "databases/$DB_NAME$it").delete() }
        }
        for ((name, data) in entries) {
            val target = if (name.startsWith("files/")) File(context.filesDir, name.removePrefix("files/")) else File(dataDir, name)
            target.parentFile?.mkdirs()
            val tmp = File(target.path + ".restore")
            tmp.writeBytes(data)
            if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
        }
    }
}
