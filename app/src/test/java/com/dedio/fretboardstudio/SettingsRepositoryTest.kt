package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.audio.MetronomeMeter
import com.dedio.fretboardstudio.audio.MetronomeUiState
import com.dedio.fretboardstudio.model.DotLabelMode
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.VisualTheme
import com.dedio.fretboardstudio.settings.AppSettings
import com.dedio.fretboardstudio.settings.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SettingsRepositoryTest {

    @Before
    fun setUp() {
        SettingsRepository.resetForTests()
    }

    @Test
    fun freshInstallDefaultsToEnglish() {
        val settings = SettingsRepository.current()

        assertEquals(UiLanguage.ENGLISH, settings.language)
        assertEquals(NoteNotation.ENGLISH, settings.notation)
        assertEquals(VisualTheme.DEFAULT, settings.theme)
        assertEquals(GuitarTuning.STANDARD, settings.tuning)
        assertEquals(DotLabelMode.NOTES, settings.dotLabelMode)
        assertFalse(settings.showTuningNotes)
        assertFalse(settings.highlightTonic)
        assertFalse(settings.isLeftHanded)
        assertEquals(MetronomeUiState.DEFAULT_BPM, settings.metronomeBpm)
        assertEquals(MetronomeMeter.FOUR_FOUR, settings.metronomeMeter)
        assertEquals(0, settings.metronomeAccentBeat)
        assertTrue(settings.metronomeVisible)
        assertFalse(settings.metronomeExpanded)
    }

    @Test
    fun allPreferencesRoundTripThroughTheStorage() {
        val storage = TestSettingsStorage()
        SettingsRepository.setStorageForTests(storage)

        SettingsRepository.update {
            it.copy(
                language = UiLanguage.ITALIAN,
                notation = NoteNotation.ITALIAN,
                theme = VisualTheme.NEON,
                tuning = GuitarTuning.DROP_D,
                dotLabelMode = DotLabelMode.INTERVALS,
                showTuningNotes = true,
                highlightTonic = true,
                isLeftHanded = true,
                metronomeBpm = 132,
                metronomeMeter = MetronomeMeter.SIX_EIGHT,
                metronomeAccentBeat = 3,
                metronomeVisible = false,
                metronomeExpanded = true,
            )
        }

        assertEquals(UiLanguage.ITALIAN, storage.saved.language)
        assertEquals(NoteNotation.ITALIAN, storage.saved.notation)
        assertEquals(VisualTheme.NEON, storage.saved.theme)
        assertEquals(GuitarTuning.DROP_D, storage.saved.tuning)
        assertEquals(DotLabelMode.INTERVALS, storage.saved.dotLabelMode)
        assertTrue(storage.saved.showTuningNotes)
        assertTrue(storage.saved.highlightTonic)
        assertTrue(storage.saved.isLeftHanded)
        assertEquals(132, storage.saved.metronomeBpm)
        assertEquals(MetronomeMeter.SIX_EIGHT, storage.saved.metronomeMeter)
        assertEquals(3, storage.saved.metronomeAccentBeat)
        assertFalse(storage.saved.metronomeVisible)
        assertTrue(storage.saved.metronomeExpanded)

        assertEquals(storage.saved, SettingsRepository.current())
    }

    @Test
    fun storedMetronomeValuesAreClampedToSafeRanges() {
        val storage = TestSettingsStorage()
        SettingsRepository.setStorageForTests(storage)

        SettingsRepository.update {
            it.copy(
                metronomeBpm = 999,
                metronomeMeter = MetronomeMeter.THREE_FOUR,
                metronomeAccentBeat = 7,
            )
        }

        assertEquals(MetronomeUiState.MAX_BPM, storage.saved.metronomeBpm)
        assertEquals(2, storage.saved.metronomeAccentBeat)

        SettingsRepository.update {
            it.copy(
                metronomeBpm = -5,
                metronomeAccentBeat = null,
            )
        }

        assertEquals(MetronomeUiState.MIN_BPM, storage.saved.metronomeBpm)
        assertNull(storage.saved.metronomeAccentBeat)
    }

    @Test
    fun resetForTestsRestoresTheDefaultLanguage() {
        SettingsRepository.update { it.copy(language = UiLanguage.ITALIAN) }
        assertEquals(UiLanguage.ITALIAN, SettingsRepository.current().language)

        SettingsRepository.resetForTests()
        assertEquals(AppSettings.DEFAULT_LANGUAGE, SettingsRepository.current().language)
    }
}
