package com.hamidiqbal.noorbee.account

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private val Brown = Color(0xFF3E2723)
private val Green = Color(0xFF1B5E20)
private val Cream = Color(0xFFFFFAEC)

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

// ---------------- Parent gate ----------------

/** A simple grown-ups check before any sign-in or personal details (Google Play Families policy). */
data class GateQuestion(val a: Int, val b: Int) {
    val text get() = "$a × $b = ?"
    fun isRight(answer: String) = answer.trim().toIntOrNull() == a * b
    companion object { fun random(r: Random = Random.Default) = GateQuestion(r.nextInt(6, 10), r.nextInt(3, 10)) }
}

@Composable
fun ParentGateDialog(onPassed: () -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf(GateQuestion.random()) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("For parents 🔐", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Please ask a grown-up to answer:", fontSize = 14.sp)
                Text(q.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Brown)
                OutlinedTextField(
                    value = answer, onValueChange = { answer = it.filter(Char::isDigit).take(3); wrong = false },
                    singleLine = true, label = { Text("Answer") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = wrong, modifier = Modifier.testTag("parent_gate_answer"),
                )
                if (wrong) Text("Not quite. Try this one.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (q.isRight(answer)) onPassed() else { wrong = true; answer = ""; q = GateQuestion.random() }
            }, modifier = Modifier.testTag("parent_gate_ok")) { Text("Continue") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------- Google Drive steps (shared by sign-in and the profile screen) ----------------

enum class DriveAction {
    /** Right after sign-in: bring back an earlier backup by itself when this phone has no children yet. */
    AUTO_RESTORE,
    CHECK, BACKUP, RESTORE, DELETE_ACCOUNT
}

/** Runs Drive backup steps; shows Google's permission sheet the first time. */
class DriveController internal constructor(
    private val context: Context,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val repo: AccountRepository,
) {
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    /** An earlier backup found right after sign-in: the restore question is open while this is set. */
    var found by mutableStateOf<DriveBackupInfo?>(null)
    var lastBackup by mutableLongStateOf(DriveBackup.lastBackup(context))
    /** Called when a step ends: the action and whether it went through. */
    var onFinished: (DriveAction, Boolean) -> Unit = { _, _ -> }
    internal var launchConsent: (IntentSenderRequest) -> Unit = {}
    private var token: String? = null
    private var pending: DriveAction? = null

    fun run(action: DriveAction, givenToken: String? = token) {
        busy = true
        scope.launch {
            var ok = false
            try {
                val t = givenToken ?: DriveBackup.accessToken(context)
                token = t
                when (action) {
                    DriveAction.AUTO_RESTORE -> {
                        val f = DriveBackup.find(t)
                        val children = DriveBackup.childCount(context)
                        when {
                            f != null && f.sizeBytes > 0 && children == 0 -> {
                                message = "Bringing back your progress…"
                                DriveBackup.restore(context, t, f)   // restarts the app into the restored progress
                            }
                            f != null && f.sizeBytes > 0 -> {
                                // this phone already has its own progress: never replace it without asking
                                message = "Your Google Drive has a backup. You can restore it from Profile & privacy."
                            }
                            children > 0 -> {
                                DriveBackup.backupNow(context, t); lastBackup = DriveBackup.lastBackup(context)
                                message = "Google Drive backup is on ✅"
                            }
                            else -> { DriveBackup.markOn(context); message = "Google Drive backup is on ✅" }
                        }
                    }
                    DriveAction.CHECK -> {
                        val f = DriveBackup.find(t)
                        if (f != null && f.sizeBytes > 0) { found = f; busy = false; return@launch }
                        if (DriveBackup.childCount(context) > 0) {
                            DriveBackup.backupNow(context, t); lastBackup = DriveBackup.lastBackup(context)
                        } else DriveBackup.markOn(context)
                        message = "Google Drive backup is on ✅"
                    }
                    DriveAction.BACKUP -> {
                        DriveBackup.backupNow(context, t); lastBackup = DriveBackup.lastBackup(context)
                        message = "Progress saved to your Google Drive ✅"
                    }
                    DriveAction.RESTORE -> {
                        val info = found ?: DriveBackup.find(t) ?: throw IllegalStateException("No backup found in this Google Drive.")
                        message = "Restoring… the app will restart."
                        DriveBackup.restore(context, t, info)
                    }
                    DriveAction.DELETE_ACCOUNT -> {
                        runCatching { DriveBackup.delete(t) }
                        DriveBackup.turnOff(context)
                        repo.deleteAccount(context)
                        message = "Your account and its backup were deleted."
                    }
                }
                ok = true
            } catch (e: DriveConsentNeeded) {
                pending = action
                launchConsent(IntentSenderRequest.Builder(e.pendingIntent.intentSender).build())
                return@launch
            } catch (e: Exception) {
                message = AccountRepository.friendlyError(e)
            }
            busy = false
            onFinished(action, ok)
        }
    }

    internal fun consentResult(data: Intent?) {
        val t = DriveBackup.tokenFromConsent(context, data)
        val action = pending
        if (t != null && action != null) run(action, t)
        else {
            busy = false
            message = "Google Drive wasn't connected, so progress isn't backed up yet."
            action?.let { onFinished(it, false) }
        }
    }

    /** The parent chose not to restore: keep the old backup safe (no automatic backup over it). */
    fun skipRestore() {
        found = null
        DriveBackup.turnOff(context)
        message = "Not restored. Your old backup is kept. Tap \"Back up now\" later to replace it with this phone's progress."
    }
}

@Composable
fun rememberDriveController(): DriveController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = remember { DriveController(context, scope, AccountRepository.get(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { c.consentResult(it.data) }
    c.launchConsent = { launcher.launch(it) }
    return c
}

@Composable
fun RestoreDialog(c: DriveController, onRestoreSkipped: () -> Unit = {}) {
    val context = LocalContext.current
    val f = c.found ?: return
    AlertDialog(
        onDismissRequest = {},
        icon = { Text("📚", fontSize = 30.sp) },
        title = { Text("Welcome back!", fontWeight = FontWeight.Bold) },
        text = { Text("We found your Noor Bee progress in Google Drive, saved ${driveDate(f.modifiedTime)}. Bring it back to this phone?") },
        confirmButton = {
            Button(onClick = { FirstRunSignIn.markSeen(context); c.run(DriveAction.RESTORE) }, colors = ButtonDefaults.buttonColors(containerColor = Green),
                modifier = Modifier.testTag("restore_yes")) { Text("Restore my progress") }
        },
        dismissButton = { TextButton(onClick = { c.skipRestore(); onRestoreSkipped() }) { Text("Start fresh") } },
    )
}

// ---------------- First-open sign-in ----------------

object FirstRunSignIn {
    private const val PREFS = "noorbee_backup"
    /** Shown once: on the first start after install (or after this update), until signed in or skipped. */
    fun shouldShow(context: Context): Boolean = runCatching {
        AccountConfig.enabled && AccountRepository.get(context).enabled && AccountRepository.get(context).user.value == null &&
            !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("signin_seen", false)
    }.getOrDefault(false)

    fun markSeen(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("signin_seen", true).apply()
}

/** The first screen after the welcome: one tap with Google, or email; a small "Skip for now". */
@Composable
fun SignInScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AccountRepository.get(context) }
    val drive = rememberDriveController()
    var signedIn by remember { mutableStateOf(false) }
    drive.onFinished = { action, _ -> if (action == DriveAction.AUTO_RESTORE) { FirstRunSignIn.markSeen(context); onDone() } }

    LaunchedEffect(signedIn) {
        if (signedIn) { FirstRunSignIn.markSeen(context); drive.run(DriveAction.AUTO_RESTORE, null) }
    }

    Box(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFE082), Cream)))
            .systemBarsPadding().testTag("signin_screen"),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.clip(RoundedCornerShape(50)).background(Green).padding(horizontal = 22.dp, vertical = 6.dp)) {
                Text("السَّلَامُ عَلَيْكُمْ", color = Color(0xFFFFE082), fontSize = 24.sp)
            }
            Spacer(Modifier.height(18.dp))
            Image(androidx.compose.ui.res.painterResource(com.hamidiqbal.noorbee.R.drawable.noor_bee_logo), null,
                Modifier.size(120.dp).clip(RoundedCornerShape(28.dp)))
            Spacer(Modifier.height(14.dp))
            Text("Welcome to Noor Bee", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Brown, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Parents, sign in once to keep your child's progress safe. If the phone changes or the app is reinstalled, it all comes back.",
                fontSize = 15.sp, color = Color(0xFF5D4037), textAlign = TextAlign.Center, lineHeight = 21.sp)
            Spacer(Modifier.height(26.dp))

            if (signedIn || drive.busy) {
                CircularProgressIndicator(color = Green)
                Spacer(Modifier.height(10.dp))
                Text(drive.message ?: "Signing you in…", color = Brown, textAlign = TextAlign.Center)
            } else {
                SignInPanel(
                    repo = repo,
                    beforeSignIn = { action -> action() },
                    onSignedIn = { signedIn = true },
                )
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = { FirstRunSignIn.markSeen(context); onDone() }, modifier = Modifier.testTag("signin_skip")) {
                    Text("Skip for now", color = Color(0xFF6D4C41), fontSize = 14.sp)
                }
            }
            drive.message?.let { Spacer(Modifier.height(8.dp)); InfoCard(it) }
        }
    }

}

// ---------------- Profile & privacy screen ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(onBackPressed: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AccountRepository.get(context) }
    val user by repo.user.collectAsState()
    val profile by repo.profile.collectAsState()
    val scope = rememberCoroutineScope()
    val drive = rememberDriveController()
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var checkedAfterSignIn by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val busy = drive.busy || saving

    LaunchedEffect(user?.uid) {
        if (user != null) runCatching { repo.loadProfile() }
    }
    var confirmRestore by remember { mutableStateOf(false) }
    // Signed in here (not on the first screen): bring back a backup by itself if this phone is empty.
    LaunchedEffect(user?.uid, profile != null) {
        if (user != null && profile != null && !checkedAfterSignIn && !DriveBackup.isOn(context)) {
            checkedAfterSignIn = true
            drive.run(DriveAction.AUTO_RESTORE, null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & privacy 🔒", fontWeight = FontWeight.Bold, color = Brown) },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Brown) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFFFDE7)),
            )
        },
        containerColor = Cream,
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp)
                .testTag("account_root"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                !repo.enabled -> InfoCard("Sign-in isn't available in this version yet.")
                user == null -> {
                    Text("Sign in to keep your child's progress safe in your own Google Drive.", fontSize = 14.sp, color = Brown)
                    SignInPanel(repo, beforeSignIn = { it() }, onSignedIn = {})
                }
                profile == null -> Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator() }
                editing -> ProfileForm(
                    initial = profile!!, busy = busy,
                    onSave = { name, phone, photo ->
                        saving = true
                        scope.launch {
                            try { repo.saveProfile(name, phone, photo); editing = false; drive.message = "Saved ✅" }
                            catch (e: Exception) { drive.message = AccountRepository.friendlyError(e) }
                            saving = false
                        }
                    },
                    onCancel = { editing = false },
                )
                else -> {
                    ProfileCard(profile!!, onEdit = { editing = true })
                    BackupCard(
                        lastBackup = drive.lastBackup, busy = busy,
                        onBackup = { drive.run(DriveAction.BACKUP) },
                        onRestore = {
                            scope.launch {
                                drive.found = null
                                if (DriveBackup.childCount(context) > 0) confirmRestore = true
                                else drive.run(DriveAction.RESTORE)
                            }
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { scope.launch { repo.signOut(context) } }, enabled = !busy) { Text("Sign out") }
                        TextButton(onClick = { confirmDelete = true }, enabled = !busy) {
                            Text("Delete account", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Green)
            drive.message?.let { InfoCard(it) }
            PrivacyNote()
        }
    }

    if (confirmRestore) AlertDialog(
        onDismissRequest = { confirmRestore = false },
        title = { Text("Restore from Google Drive?") },
        text = { Text("The progress on this phone will be replaced by your Google Drive backup. The app restarts when it's done.") },
        confirmButton = {
            Button(onClick = { confirmRestore = false; drive.run(DriveAction.RESTORE) },
                colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete your account?") },
        text = { Text("This deletes your name, email, phone number and photo from Noor Bee, and the backup in your Google Drive. Progress on this phone stays. This can't be undone.") },
        confirmButton = {
            Button(onClick = { confirmDelete = false; drive.run(DriveAction.DELETE_ACCOUNT) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

/** Google first (one tap); email folded away underneath. */
@Composable
private fun SignInPanel(repo: AccountRepository, beforeSignIn: (() -> Unit) -> Unit, onSignedIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var showEmail by remember { mutableStateOf(false) }
    var newAccount by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    fun run(block: suspend () -> Unit) = beforeSignIn {
        busy = true; error = null; info = null
        scope.launch {
            try { block() } catch (e: Exception) { error = AccountRepository.friendlyError(e) }
            busy = false
        }
    }

    Column(Modifier.fillMaxWidth().widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { run { repo.signInWithGoogle(context.findActivity() ?: error("No screen")); onSignedIn() } },
            enabled = !busy, modifier = Modifier.fillMaxWidth().height(56.dp).testTag("google_sign_in"),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Brown),
            border = BorderStroke(1.dp, Color(0xFFDADCE0)), shape = RoundedCornerShape(28.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        ) {
            GoogleG()
            Spacer(Modifier.width(12.dp))
            Text("Continue with Google", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (!showEmail) {
            OutlinedButton(onClick = { showEmail = true }, enabled = !busy, shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("use_email")) {
                Text("✉️  Use email instead", fontWeight = FontWeight.SemiBold, color = Brown)
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFEFE3C2)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (newAccount) "Create an account" else "Sign in with email", fontWeight = FontWeight.Bold, color = Brown)
                    OutlinedTextField(email, { email = it.trim() }, label = { Text("Email") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                        modifier = Modifier.fillMaxWidth().testTag("email_field"))
                    OutlinedTextField(password, { password = it }, label = { Text(if (newAccount) "New password (6+ letters or numbers)" else "Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Hide" else "Show", fontSize = 12.sp) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth().testTag("password_field"))
                    val ok = email.contains('@') && email.contains('.') && password.length >= 6
                    Button(
                        onClick = { run {
                            if (newAccount) repo.createEmailAccount(email, password) else repo.signInWithEmail(email, password)
                            onSignedIn()
                        } },
                        enabled = ok && !busy, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("email_submit"),
                        colors = ButtonDefaults.buttonColors(containerColor = Green), shape = RoundedCornerShape(24.dp),
                    ) { Text(if (newAccount) "Create account" else "Sign in", fontWeight = FontWeight.Bold) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { newAccount = !newAccount; error = null }) {
                            Text(if (newAccount) "I have an account" else "New here? Create account", fontSize = 13.sp)
                        }
                        if (!newAccount) TextButton(onClick = {
                            if (!email.contains('@')) error = "Type your email first."
                            else run { repo.sendPasswordReset(email); info = "Password reset link sent to $email." }
                        }) { Text("Forgot password?", fontSize = 13.sp) }
                    }
                }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Green)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, textAlign = TextAlign.Center) }
        info?.let { Text(it, color = Green, fontSize = 13.sp, textAlign = TextAlign.Center) }
    }
}

/** The four-colour Google "G", drawn so no Google artwork is bundled. */
@Composable
private fun GoogleG() {
    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
}

@Composable
private fun ProfileForm(initial: ParentProfile, busy: Boolean, onSave: (String, String, String) -> Unit, onCancel: (() -> Unit)?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var photo by remember { mutableStateOf(initial.photo) }
    var photoError by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            photo = runCatching { AccountRepository.photoToBase64(context, uri) }.getOrElse { photoError = it.message; photo }
        }
    }
    Text("Your details", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Brown)
    Text(initial.email, fontSize = 13.sp, color = Color.Gray)
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Avatar(photo, name, 96, Modifier.clickable {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text(if (photo.isBlank()) "Add a photo (optional)" else "Change photo")
        }
        if (photo.isNotBlank()) TextButton(onClick = { photo = "" }) { Text("Remove") }
    }
    photoError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
    OutlinedTextField(name, { name = it.take(60) }, label = { Text("Your name") }, singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("profile_name"))
    OutlinedTextField(phone, { v -> phone = v.filter { it.isDigit() || it == '+' || it == ' ' }.take(18) },
        label = { Text("Mobile number (optional)") }, placeholder = { Text("+91 98765 43210") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("profile_phone"))
    val phoneOk = phone.isBlank() || phone.count(Char::isDigit) in 7..15
    if (!phoneOk) Text("Please check the number, or leave it empty.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = { onSave(name, phone, photo) }, enabled = name.isNotBlank() && phoneOk && !busy,
            colors = ButtonDefaults.buttonColors(containerColor = Green), modifier = Modifier.testTag("profile_save")) { Text("Save") }
        if (onCancel != null) OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun ProfileCard(p: ParentProfile, onEdit: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.photo, p.name, 64)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name.ifBlank { "Add your name" }, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    color = if (p.name.isBlank()) Color.Gray else Brown)
                Text(p.email, fontSize = 13.sp, color = Color.Gray)
                if (p.phone.isNotBlank()) Text(p.phone, fontSize = 13.sp, color = Color.Gray)
            }
            TextButton(onClick = onEdit) { Text("Edit") }
        }
    }
}

@Composable
private fun BackupCard(lastBackup: Long, busy: Boolean, onBackup: () -> Unit, onRestore: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Google Drive backup", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Brown)
            Text(
                if (lastBackup > 0) "Last saved: ${SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(lastBackup))}. It also saves by itself every few hours."
                else "Not backed up yet.",
                fontSize = 13.sp, color = Color.Gray,
            )
            Text("Lessons, Qaida and Quran progress, stars and your dua recordings are saved in a hidden Noor Bee folder in YOUR Google Drive.",
                fontSize = 12.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onBackup, enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Green),
                    modifier = Modifier.testTag("backup_now")) { Text("Back up now") }
                OutlinedButton(onClick = onRestore, enabled = !busy, modifier = Modifier.testTag("restore_now")) { Text("Restore") }
            }
        }
    }
}

@Composable
fun Avatar(photo: String, name: String, sizeDp: Int, modifier: Modifier = Modifier) {
    val bmp = remember(photo) { if (photo.isBlank()) null else AccountRepository.base64ToBitmap(photo) }
    Box(modifier.size(sizeDp.dp).clip(CircleShape).background(Color(0xFFFFE082)), Alignment.Center) {
        if (bmp != null) Image(bmp.asImageBitmap(), "Profile photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(name.trim().firstOrNull()?.uppercase() ?: "👤", fontSize = (sizeDp / 2.4).sp, fontWeight = FontWeight.Bold, color = Brown)
    }
}

@Composable
private fun InfoCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(14.dp), fontSize = 13.sp, color = Brown)
    }
}

@Composable
private fun PrivacyNote(centered: Boolean = false) {
    Text(
        "Noor Bee keeps only your name, email, mobile number and photo, to know who you are. Your child's learning stays on this phone and in your own Google Drive. You can delete your account here at any time.",
        fontSize = 11.sp, color = Color.Gray, textAlign = if (centered) TextAlign.Center else TextAlign.Start, lineHeight = 15.sp,
    )
}

private fun driveDate(iso: String): String = runCatching {
    val d = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.parse(iso.take(19))
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(d!!)
}.getOrDefault(iso.take(10))
