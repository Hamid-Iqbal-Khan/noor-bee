package com.hamidiqbal.noorbee.account

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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

// ---------------- Account screen ----------------

private enum class DriveAction { CHECK, BACKUP, RESTORE, DELETE_ACCOUNT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(onBackPressed: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AccountRepository.get(context) }
    val user by repo.user.collectAsState()
    val profile by repo.profile.collectAsState()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf(false) }
    var backupFound by remember { mutableStateOf<DriveBackupInfo?>(null) }
    var pendingToken by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<DriveAction?>(null) }
    var lastBackup by remember { mutableStateOf(DriveBackup.lastBackup(context)) }
    var confirmDelete by remember { mutableStateOf(false) }
    var checkedAfterSignIn by remember { mutableStateOf(false) }

    // Runs a Drive step with a token; the consent sheet appears the first time.
    lateinit var runDrive: (DriveAction, String?) -> Unit
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val token = DriveBackup.tokenFromConsent(context, result.data)
        val action = pendingAction
        if (token != null && action != null) runDrive(action, token)
        else { busy = false; message = "Google Drive wasn't connected, so progress isn't backed up yet." }
    }
    runDrive = { action, givenToken ->
        busy = true
        scope.launch {
            try {
                val token = givenToken ?: DriveBackup.accessToken(context)
                when (action) {
                    DriveAction.CHECK -> {
                        val found = DriveBackup.find(token)
                        if (found != null && found.sizeBytes > 0) { backupFound = found; pendingToken = token }
                        else { DriveBackup.backupNow(context, token); lastBackup = DriveBackup.lastBackup(context); message = "Google Drive backup is on ✅" }
                    }
                    DriveAction.BACKUP -> {
                        DriveBackup.backupNow(context, token); lastBackup = DriveBackup.lastBackup(context)
                        message = "Progress saved to your Google Drive ✅"
                    }
                    DriveAction.RESTORE -> {
                        val info = backupFound ?: DriveBackup.find(token) ?: throw IllegalStateException("No backup found in this Google Drive.")
                        message = "Restoring… the app will restart."
                        DriveBackup.restore(context, token, info)
                    }
                    DriveAction.DELETE_ACCOUNT -> {
                        runCatching { DriveBackup.delete(token) }
                        DriveBackup.turnOff(context)
                        repo.deleteAccount(context)
                        message = "Your account and its backup were deleted."
                    }
                }
            } catch (e: DriveConsentNeeded) {
                pendingAction = action
                consent.launch(IntentSenderRequest.Builder(e.pendingIntent.intentSender).build())
                return@launch
            } catch (e: Exception) {
                message = AccountRepository.friendlyError(e)
            }
            busy = false
        }
    }

    LaunchedEffect(user?.uid) {
        if (user != null) runCatching { repo.loadProfile() }
    }
    // Right after signing in: look for an earlier backup in this parent's Drive.
    LaunchedEffect(user?.uid, profile?.isComplete) {
        if (user != null && profile?.isComplete == true && !checkedAfterSignIn && !DriveBackup.isOn(context)) {
            checkedAfterSignIn = true
            runDrive(DriveAction.CHECK, null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Parent account ☁️", fontWeight = FontWeight.Bold, color = Brown) },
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
                user == null -> SignInPanel(repo, busy, onBusy = { busy = it }, onMessage = { message = it })
                profile == null -> Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator() }
                editing || profile?.isComplete != true -> ProfileForm(
                    initial = profile!!, busy = busy,
                    onSave = { name, phone, photo ->
                        busy = true
                        scope.launch {
                            try { repo.saveProfile(name, phone, photo); editing = false; message = "Profile saved ✅" }
                            catch (e: Exception) { message = AccountRepository.friendlyError(e) }
                            busy = false
                        }
                    },
                    onCancel = if (profile?.isComplete == true) ({ editing = false }) else null,
                )
                else -> {
                    ProfileCard(profile!!, onEdit = { editing = true })
                    BackupCard(
                        lastBackup = lastBackup, busy = busy,
                        onBackup = { runDrive(DriveAction.BACKUP, null) },
                        onRestore = { backupFound = null; runDrive(DriveAction.RESTORE, null) },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { scope.launch { repo.signOut(context) } }, enabled = !busy) { Text("Sign out") }
                        TextButton(onClick = { confirmDelete = true }, enabled = !busy) {
                            Text("Delete account", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            message?.let { InfoCard(it) }
            PrivacyNote()
        }
    }

    backupFound?.let { found ->
        if (pendingToken != null) AlertDialog(
            onDismissRequest = { backupFound = null; busy = false },
            title = { Text("Restore progress? 📚") },
            text = { Text("We found a Noor Bee backup in your Google Drive from ${driveDate(found.modifiedTime)}. Restore it on this phone? Progress on this phone will be replaced.") },
            confirmButton = { Button(onClick = { runDrive(DriveAction.RESTORE, pendingToken) }) { Text("Restore") } },
            dismissButton = {
                TextButton(onClick = {
                    backupFound = null; busy = false
                    message = "Not restored. Tap \"Back up now\" to save this phone's progress instead."
                }) { Text("Not now") }
            },
        )
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete your account?") },
        text = { Text("This deletes your name, email, phone number and photo from Noor Bee, and the backup in your Google Drive. Progress on this phone stays. This can't be undone.") },
        confirmButton = {
            Button(onClick = { confirmDelete = false; runDrive(DriveAction.DELETE_ACCOUNT, null) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun SignInPanel(repo: AccountRepository, busy: Boolean, onBusy: (Boolean) -> Unit, onMessage: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    fun run(block: suspend () -> Unit) {
        onBusy(true); onMessage(null)
        scope.launch {
            try { block() } catch (e: Exception) { onMessage(AccountRepository.friendlyError(e)) }
            onBusy(false)
        }
    }
    Text("Sign in to save your child's progress to your own Google Drive, so it comes back if the app is reinstalled.",
        fontSize = 14.sp, color = Brown)
    Button(
        onClick = { run { repo.signInWithGoogle(context.findActivity() ?: error("No screen")) } },
        enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in"),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Brown),
        border = BorderStroke(1.dp, Color(0xFFDADCE0)), shape = RoundedCornerShape(26.dp),
    ) { Text("G", fontWeight = FontWeight.ExtraBold, color = Color(0xFF4285F4), fontSize = 18.sp); Spacer(Modifier.width(10.dp)); Text("Continue with Google", fontWeight = FontWeight.Bold) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f)); Text("  or with email  ", fontSize = 12.sp, color = Color.Gray); HorizontalDivider(Modifier.weight(1f))
    }
    OutlinedTextField(email, { email = it.trim() }, label = { Text("Email") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth().testTag("email_field"))
    OutlinedTextField(password, { password = it }, label = { Text("Password (6+ characters)") }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth().testTag("password_field"))
    val ok = email.contains('@') && password.length >= 6
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { run { repo.signInWithEmail(email, password) } }, enabled = ok && !busy, modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Sign in") }
        OutlinedButton(onClick = { run { repo.createEmailAccount(email, password) } }, enabled = ok && !busy, modifier = Modifier.weight(1f)) { Text("Create account") }
    }
    TextButton(onClick = {
        if (!email.contains('@')) onMessage("Type your email above first.")
        else run { repo.sendPasswordReset(email); onMessage("We sent a password reset link to $email.") }
    }, enabled = !busy) { Text("Forgot password?") }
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
                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Brown)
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
private fun PrivacyNote() {
    Text(
        "Noor Bee keeps only your name, email, mobile number and photo, to know who you are. Your child's learning stays on this phone and in your own Google Drive. You can delete your account here at any time.",
        fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Start, lineHeight = 15.sp,
    )
}

private fun driveDate(iso: String): String = runCatching {
    val d = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.parse(iso.take(19))
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(d!!)
}.getOrDefault(iso.take(10))
