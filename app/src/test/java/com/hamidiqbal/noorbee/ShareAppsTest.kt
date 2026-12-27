package com.hamidiqbal.noorbee

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.hamidiqbal.noorbee.share.OurApps
import com.hamidiqbal.noorbee.share.ShareAppsDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareAppsTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun `share text carries the Play Store link`() {
    val text = OurApps.shareText()
    assertTrue(text, text.contains("https://play.google.com/store/apps/details?id=com.aistudio.noorbee.newwhiteboard"))
    assertTrue(OurApps.others.none { it.packageName == OurApps.THIS_PACKAGE })
  }

  @Test
  fun `share button opens the Android share sheet with the link`() {
    compose.setContent { ShareAppsDialog(urdu = false, onDismiss = {}) }
    compose.onNodeWithTag("share_app_button").assertIsDisplayed().performClick()
    val app = ApplicationProvider.getApplicationContext<Application>()
    val started = shadowOf(app).nextStartedActivity
    assertEquals(Intent.ACTION_CHOOSER, started.action)
    @Suppress("DEPRECATION")
    val inner = started.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
    assertEquals(Intent.ACTION_SEND, inner.action)
    assertTrue(inner.getStringExtra(Intent.EXTRA_TEXT)!!.contains("play.google.com/store/apps/details?id="))
  }
}
