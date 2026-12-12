package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.ChildProfile
import com.example.ui.screens.AddChildPrompt
import com.example.ui.screens.GUEST_PROFILE_NAME
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.detailsLine
import com.example.ui.screens.isGuest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** First start asks whether to add a child; "Skip" goes straight in with a guest profile. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SkipChildSetupTest {
  @get:Rule val compose = createComposeRule()

  @Test fun `prompt offers add child and skip`() {
    var added = 0; var skipped = 0
    compose.setContent { AddChildPrompt(onAddChild = { added++ }, onSkip = { skipped++ }) }
    compose.onNodeWithText("Add your child's name?").assertIsDisplayed()
    compose.onNodeWithTag("add_child_skip").assertIsDisplayed().performClick()
    assertEquals(1, skipped); assertEquals(0, added)
    compose.onNodeWithTag("add_child_yes").performClick()
    assertEquals(1, added)
  }

  @Test fun `guest profile shows no age or gender`() {
    val guest = ChildProfile(name = GUEST_PROFILE_NAME, gender = "", age = 6)
    assertTrue(guest.isGuest())
    assertFalse(guest.detailsLine().contains("Age"))
    val child = ChildProfile(name = "Aisha", gender = "Female", age = 5)
    assertFalse(child.isGuest())
    assertEquals("Age 5 • Female", child.detailsLine())
  }

  @Test fun `dashboard greets a guest without age or gender`() {
    val guest = ChildProfile(id = 1, name = GUEST_PROFILE_NAME, gender = "", age = 6)
    compose.setContent {
      HomeDashboardScreen(profile = guest, onTopicSelected = {}, onNavigateToLanguagePicker = {},
        onNavigateToStickerRoom = {}, onNavigateToParentPanel = {}, onNavigateToDua = {}, onNavigateToQuran = {})
    }
    compose.onNodeWithText("Hello, Friend! 👋").assertIsDisplayed()
    compose.onNodeWithText(guest.detailsLine()).assertIsDisplayed()
  }
}
