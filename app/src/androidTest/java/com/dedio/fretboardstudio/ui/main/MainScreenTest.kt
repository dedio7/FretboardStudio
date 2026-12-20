package com.dedio.fretboardstudio.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dedio.fretboardstudio.settings.SettingsRepository
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    SettingsRepository.resetForTests()
    composeTestRule.setContent { MainScreen() }
  }

  @Test
  fun appTitle_exists() {
    composeTestRule.onNodeWithText("Fretboard Studio").assertExists()
  }

  @Test
  fun settingsDialogExposesTheLeftHandedSwitch() {
    composeTestRule.onNodeWithText("Settings").performClick()

    composeTestRule.onAllNodesWithText("LEFT-HANDED").assertCountEquals(2)
    composeTestRule.onAllNodesWithText("Reverse the string order on the fretboard").assertCountEquals(1)
  }

  @Test
  fun leftHandedChoiceIsPersisted() {
    composeTestRule.onNodeWithText("Settings").performClick()
    composeTestRule.onAllNodesWithText("LEFT-HANDED")[1].performClick()
    composeTestRule.waitForIdle()

    assertTrue(SettingsRepository.current().isLeftHanded)
  }

  @Test
  fun circleOfFifthsSelectsAMajorRoot() {
    composeTestRule.onNodeWithContentDescription("Circle of fifths").performClick()
    composeTestRule.onNodeWithContentDescription("G Major").performClick()
    composeTestRule.onNodeWithText("Done").performClick()

    composeTestRule.onNodeWithText("G Major (Ionian)").assertExists()
  }

  @Test
  fun circleOfFifthsSelectsARelativeMinorRoot() {
    composeTestRule.onNodeWithContentDescription("Circle of fifths").performClick()
    composeTestRule.onNodeWithContentDescription("E Minor").performClick()
    composeTestRule.onNodeWithText("Done").performClick()

    composeTestRule.onNodeWithText("E Natural Minor (Aeolian)").assertExists()
  }
}
