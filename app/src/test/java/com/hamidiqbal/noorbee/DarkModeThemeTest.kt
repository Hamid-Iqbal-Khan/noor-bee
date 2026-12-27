package com.hamidiqbal.noorbee

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.hamidiqbal.noorbee.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The phone's dark mode must not darken dialogs and cards: the letters and text use fixed
 * dark colours, so dark surfaces made them invisible (letter pop-up in Qaida, etc.).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "night")
class DarkModeThemeTest {
  @get:Rule val compose = createComposeRule()

  @Test
  fun `app stays light when the phone is in dark mode`() {
    var surface = Color.Unspecified
    var background = Color.Unspecified
    var onSurface = Color.Unspecified
    compose.setContent {
      MyApplicationTheme {
        surface = MaterialTheme.colorScheme.surface
        background = MaterialTheme.colorScheme.background
        onSurface = MaterialTheme.colorScheme.onSurface
      }
    }
    compose.waitForIdle()
    assertEquals(Color.White, surface)
    assertEquals(Color(0xFF1A1C1E), onSurface)
    assert(background.red > 0.8f && background.green > 0.8f && background.blue > 0.8f) {
      "background should be light, was $background"
    }
  }
}
