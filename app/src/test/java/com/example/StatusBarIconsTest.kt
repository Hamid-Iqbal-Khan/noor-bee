package com.example

import androidx.core.view.WindowCompat
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Status bar icons (time, network, battery) must be dark on the app's light screens, even in phone dark mode. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "night")
class StatusBarIconsTest {
  @Test
  fun `status and navigation bar icons are dark in phone dark mode`() {
    val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
    val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
    assertTrue("status bar icons should be dark", c.isAppearanceLightStatusBars)
    assertTrue("navigation bar icons should be dark", c.isAppearanceLightNavigationBars)
  }
}
