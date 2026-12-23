package com.dedio.fretboardstudio.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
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
  fun settingsDialogExposesVoluntarySupportButton() {
    composeTestRule.onNodeWithText("Settings").performClick()

    composeTestRule.onNodeWithText("SUPPORT THE DEVELOPER").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("☕ Buy me a coffee").assertIsDisplayed()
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

  @Test
  fun circleOfFifthsShowsCorrectFlatKeySignatures() {
    composeTestRule.onNodeWithContentDescription("Circle of fifths").performClick()

    composeTestRule.onNodeWithContentDescription("Db Major").performClick()
    composeTestRule.onNodeWithText("5 flats").assertExists()
    composeTestRule.onNodeWithContentDescription("Bb Minor").performClick()
    composeTestRule.onNodeWithText("5 flats").assertExists()
    composeTestRule.onNodeWithContentDescription("Ab Major").performClick()
    composeTestRule.onNodeWithText("4 flats").assertExists()
    composeTestRule.onNodeWithContentDescription("Eb Major").performClick()
    composeTestRule.onNodeWithText("3 flats").assertExists()
    composeTestRule.onNodeWithContentDescription("Bb Major").performClick()
    composeTestRule.onNodeWithText("2 flats").assertExists()
    composeTestRule.onNodeWithContentDescription("F Major").performClick()
    composeTestRule.onNodeWithText("1 flat").assertExists()
    composeTestRule.onNodeWithContentDescription("F# Major").performClick()
    composeTestRule.onNodeWithText("6 sharps / 6 flats").assertExists()

    composeTestRule.onNodeWithContentDescription("Db Major").performClick()
    composeTestRule.onNodeWithText("Done").performClick()
    composeTestRule.onNodeWithText("Db Major (Ionian)").assertExists()
  }
}
