package com.hamidiqbal.noorbee

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.hamidiqbal.noorbee.ui.screens.SplashScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The welcome page must fit on one screen: the start button is visible without scrolling. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WelcomeFitsScreenTest {
  @get:Rule val compose = createComposeRule()

  private fun check() {
    compose.setContent { SplashScreen(onStartClick = {}, onParentSetupClick = {}) }
    compose.waitForIdle()
    compose.onNodeWithTag("submit_button").assertIsDisplayed()
    compose.onNodeWithTag("developer_hub_button").assertIsDisplayed()
    compose.onNodeWithTag("welcome_dua_card").assertIsDisplayed()
    compose.onNodeWithTag("app_logo_hero").assertIsDisplayed()
  }

  @Config(qualifiers = "w320dp-h568dp-port", fontScale = 1.3f) @Test fun `small phone with large text`() = check()
  @Config(qualifiers = "w411dp-h891dp-port", fontScale = 1.3f) @Test fun `big phone with large text`() = check()
  @Config(qualifiers = "w800dp-h1280dp-port") @Test fun `tablet portrait`() = check()
  @Config(qualifiers = "w1280dp-h800dp-land") @Test fun `tablet or desktop landscape`() = check()
  @Config(qualifiers = "w891dp-h411dp-land") @Test fun `phone landscape`() = check()
}
