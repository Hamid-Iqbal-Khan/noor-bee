package com.hamidiqbal.noorbee.account

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.ClearCredentialStateRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** The parent's account as saved in Firestore users/{uid}. Nothing about the child is stored here. */
data class ParentProfile(
    val uid: String,
    val email: String,
    val name: String = "",
    val phone: String = "",
    /** A small JPEG (about 256 px), base64. Kept in the document so no paid Storage bucket is needed. */
    val photo: String = "",
    val provider: String = "",
) {
    val isComplete get() = name.isNotBlank()
}

/** Firebase sign-in (Google or email) and the parent profile document. */
class AccountRepository private constructor(private val appContext: Context) {

    private val auth: FirebaseAuth? by lazy { runCatching { AccountConfig.firebase(appContext)?.let { FirebaseAuth.getInstance(it) } }.getOrNull() }
    private val db: FirebaseFirestore? by lazy { runCatching { AccountConfig.firebase(appContext)?.let { FirebaseFirestore.getInstance(it) } }.getOrNull() }

    private val _user = MutableStateFlow<FirebaseUser?>(null)
    val user: StateFlow<FirebaseUser?> = _user

    private val _profile = MutableStateFlow<ParentProfile?>(null)
    val profile: StateFlow<ParentProfile?> = _profile

    init {
        // known straight away (Firebase keeps the sign-in on the phone), not only after the first callback
        _user.value = auth?.currentUser
        auth?.addAuthStateListener { _user.value = it.currentUser }
    }

    val enabled get() = AccountConfig.enabled && auth != null

    /** Shows Android's "Sign in with Google" sheet, then signs in to Firebase with that account. */
    suspend fun signInWithGoogle(activity: Activity): FirebaseUser {
        val auth = requireAuth()
        val option = GetSignInWithGoogleOption.Builder(AccountConfig.webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IllegalStateException("Google didn't return an account. Please try again.")
        }
        val google = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseUser = auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await().user
            ?: throw IllegalStateException("Sign-in failed. Please try again.")
        afterSignIn(firebaseUser, "google", google.displayName.orEmpty())
        return firebaseUser
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser {
        val u = requireAuth().signInWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Sign-in failed. Please try again.")
        afterSignIn(u, "email", "")
        return u
    }

    suspend fun createEmailAccount(email: String, password: String): FirebaseUser {
        val u = requireAuth().createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Couldn't create the account. Please try again.")
        runCatching { u.sendEmailVerification().await() }
        afterSignIn(u, "email", "")
        return u
    }

    suspend fun sendPasswordReset(email: String) {
        requireAuth().sendPasswordResetEmail(email.trim()).await()
    }

    /** Loads the profile, creating the document with the email the first time. */
    suspend fun loadProfile(): ParentProfile? {
        val u = auth?.currentUser ?: return null.also { _profile.value = null }
        val doc = requireDb().collection(USERS).document(u.uid).get().await()
        val p = ParentProfile(
            uid = u.uid,
            email = doc.getString("email") ?: u.email.orEmpty(),
            name = doc.getString("name").orEmpty(),
            phone = doc.getString("phone").orEmpty(),
            photo = doc.getString("photo").orEmpty(),
            provider = doc.getString("provider").orEmpty(),
        )
        _profile.value = p
        return p
    }

    suspend fun saveProfile(name: String, phone: String, photo: String) {
        val u = auth?.currentUser ?: throw IllegalStateException("Please sign in first.")
        val data = mapOf(
            "name" to name.trim(),
            "phone" to phone.trim(),
            "photo" to photo,
            "email" to u.email.orEmpty(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        requireDb().collection(USERS).document(u.uid).set(data, SetOptions.merge()).await()
        _profile.value = (_profile.value ?: ParentProfile(u.uid, u.email.orEmpty()))
            .copy(name = name.trim(), phone = phone.trim(), photo = photo)
    }

    suspend fun signOut(context: Context) {
        auth?.signOut()
        _profile.value = null
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    /**
     * Deletes the profile document and the sign-in account (Google Play requires this in-app).
     * The Drive backup is in the parent's own Drive and is removed separately with [DriveBackup.delete].
     */
    suspend fun deleteAccount(context: Context) {
        val u = auth?.currentUser ?: return
        requireDb().collection(USERS).document(u.uid).delete().await()
        u.delete().await()
        signOut(context)
    }

    private suspend fun afterSignIn(u: FirebaseUser, provider: String, displayName: String) {
        _user.value = u
        val ref = requireDb().collection(USERS).document(u.uid)
        val existing = ref.get().await()
        val first = mutableMapOf<String, Any>(
            "email" to u.email.orEmpty(),
            "provider" to provider,
            "lastSignIn" to FieldValue.serverTimestamp(),
        )
        if (!existing.exists()) {
            first["createdAt"] = FieldValue.serverTimestamp()
            first["name"] = displayName.ifBlank { u.displayName.orEmpty() }
        }
        ref.set(first, SetOptions.merge()).await()
        loadProfile()
    }

    private fun requireAuth() = auth ?: throw IllegalStateException("Sign-in isn't set up in this build.")
    private fun requireDb() = db ?: throw IllegalStateException("Sign-in isn't set up in this build.")

    companion object {
        const val USERS = "users"

        @Volatile private var instance: AccountRepository? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: AccountRepository(context.applicationContext).also { instance = it }
        }

        /** Shrinks a picked photo to a small square-ish JPEG and returns it as base64. */
        suspend fun photoToBase64(context: Context, uri: Uri, maxSide: Int = 256): String = withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSide && bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw IllegalStateException("Couldn't read that picture.")
            val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
            val small = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            val out = ByteArrayOutputStream()
            small.compress(Bitmap.CompressFormat.JPEG, 80, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }

        fun base64ToBitmap(photo: String): Bitmap? = runCatching {
            val bytes = Base64.decode(photo, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()

        /** Turns Firebase errors into short messages a parent understands. */
        fun friendlyError(e: Throwable): String {
            val m = e.message.orEmpty()
            return when {
                e is androidx.credentials.exceptions.GetCredentialCancellationException -> "Sign-in was cancelled."
                e is androidx.credentials.exceptions.NoCredentialException -> "No Google account found on this phone. Add one in Settings, or use email."
                "INVALID_LOGIN_CREDENTIALS" in m || "password is invalid" in m || "incorrect" in m -> "Wrong email or password."
                "no user record" in m -> "No account with this email. Tap \"Create account\"."
                "already in use" in m -> "This email already has an account. Tap \"Sign in\"."
                "badly formatted" in m -> "Please check the email address."
                "at least 6" in m || "WEAK_PASSWORD" in m -> "Use a password of at least 6 characters."
                "network" in m.lowercase() -> "No internet connection. Please try again."
                "recent" in m && "login" in m -> "For safety, please sign out, sign in again, then delete."
                else -> m.ifBlank { "Something went wrong. Please try again." }
            }
        }
    }
}
