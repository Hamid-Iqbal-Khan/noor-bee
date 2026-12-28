package com.hamidiqbal.noorbee

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.hamidiqbal.noorbee.ui.screens.ChildSetupScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** An impatient double tap on Save must create only one child profile. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaveProfileOnceTest {
  @get:Rule val compose = createComposeRule()

  @Test fun doubleTapOnSave_savesOnce() {
    var saves = 0
    compose.setContent { ChildSetupScreen(onBackPressed = {}, onSaveProfile = { _, _, _, _, _ -> saves++ }) }
    compose.onNodeWithTag("username_input").performTextInput("Adam")
    val save = compose.onNodeWithTag("save_profile_button")
    try { save.performScrollTo() } catch (_: AssertionError) {}
    save.performClick(); save.performClick()
    compose.waitForIdle()
    assertEquals(1, saves)
  }
}
