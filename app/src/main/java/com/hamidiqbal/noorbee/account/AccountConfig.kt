package com.hamidiqbal.noorbee.account

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.hamidiqbal.noorbee.BuildConfig

/**
 * Parent sign-in settings, from firebase.properties at build time.
 *
 * What is stored where:
 *  - Firebase (the developer's database): only the parent's account: name, email, optional phone
 *    number and a small profile photo, in users/{uid}.
 *  - The parent's own Google Drive (hidden app folder): the learning progress backup.
 *
 * While the settings are blank, [enabled] is false and the app shows no sign-in at all.
 */
object AccountConfig {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    /** The app ID of the build that is running: the test build is registered as its own Firebase app. */
    val appId: String
        get() = if (BuildConfig.APPLICATION_ID.endsWith(".test") && BuildConfig.FIREBASE_APP_ID_TEST.isNotBlank())
            BuildConfig.FIREBASE_APP_ID_TEST else BuildConfig.FIREBASE_APP_ID

    val enabled: Boolean
        get() = isComplete(BuildConfig.FIREBASE_API_KEY, appId, BuildConfig.FIREBASE_PROJECT_ID, BuildConfig.GOOGLE_WEB_CLIENT_ID)

    val webClientId: String get() = BuildConfig.GOOGLE_WEB_CLIENT_ID

    fun isComplete(vararg values: String) = values.all { it.isNotBlank() }

    /** Starts Firebase once, from the settings above (no google-services.json needed). */
    fun firebase(context: Context): FirebaseApp? {
        if (!enabled) return null
        FirebaseApp.getApps(context).firstOrNull()?.let { return it }
        val options = FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setApplicationId(appId)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setStorageBucket("${BuildConfig.FIREBASE_PROJECT_ID}.firebasestorage.app")
            .build()
        return FirebaseApp.initializeApp(context.applicationContext, options)
    }
}
