package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.model.ChordPreset
import com.dedio.fretboardstudio.model.ChordSlot
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.PresetRepository
import com.dedio.fretboardstudio.model.TriadType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PresetRepositoryTest {

    @Before
    fun setUp() {
        PresetRepository.resetForTests()
    }

    @Test
    fun defaultsAreAvailableWithoutAndroidContext() {
        val presets = PresetRepository.getPresets()
        assertEquals(3, presets.size)
        assertEquals("preset-1", presets.first().id)
        assertTrue(presets.all { it.slots.size == 4 })
    }

    @Test
    fun saveRenameAndDeleteRoundTrip() {
        val preset = ChordPreset(
            id = "preset-test",
            name = "Test",
            slots = listOf(ChordSlot(root = Pitch(0), quality = TriadType.MAJOR))
        )

        PresetRepository.savePreset(preset)
        assertEquals(4, PresetRepository.getPresets().size)

        PresetRepository.renamePreset("preset-test", "Rinominato")
        assertEquals("Rinominato", PresetRepository.getPresets().last().name)

        PresetRepository.deletePreset("preset-test")
        assertEquals(3, PresetRepository.getPresets().size)
        assertFalse(PresetRepository.getPresets().any { it.id == "preset-test" })
    }

    @Test
    fun updateReplacesSlotList() {
        val newSlots = listOf(
            ChordSlot(root = Pitch(7), quality = TriadType.MINOR, slotIndex = 0),
            ChordSlot(root = Pitch(2), quality = TriadType.MAJOR, slotIndex = 1)
        )
        PresetRepository.updatePreset("preset-1", newSlots)

        val preset = PresetRepository.getPresets().first { it.id == "preset-1" }
        assertEquals(2, preset.slots.size)
        assertEquals(7, preset.slots.first().root.semitone)
        assertEquals(TriadType.MINOR, preset.slots.first().quality)
    }

    @Test
    fun movePresetChangesOrderOnly() {
        val before = PresetRepository.getPresets().map { it.id }
        assertTrue(PresetRepository.movePreset("preset-2", -1))
        assertEquals(listOf("preset-2", "preset-1", "preset-3"), PresetRepository.getPresets().map { it.id })

        assertFalse(PresetRepository.movePreset("preset-2", -1))
        assertFalse(PresetRepository.movePreset("preset-3", 1))
        assertFalse(PresetRepository.movePreset("missing", 1))
        assertEquals(before.toSet(), PresetRepository.getPresets().map { it.id }.toSet())
    }

    @Test
    fun duplicateCreatesIndependentCopy() {
        val copy = PresetRepository.duplicatePreset("preset-1", "Copia")
        assertNotNull(copy)

        val presets = PresetRepository.getPresets()
        assertEquals(4, presets.size)
        assertEquals("Copia", presets[1].name)
        assertFalse(presets[1].slots.first().id == presets[0].slots.first().id)
        assertEquals(
            presets[0].slots.map { it.root.semitone },
            presets[1].slots.map { it.root.semitone }
        )
    }

    @Test
    fun restoreDefaultsDiscardsUserPresets() {
        PresetRepository.savePreset(ChordPreset(id = "tmp", name = "Tmp", slots = emptyList()))
        assertEquals(4, PresetRepository.getPresets().size)

        PresetRepository.restoreDefaults()
        assertEquals(3, PresetRepository.getPresets().size)
        assertEquals(listOf("preset-1", "preset-2", "preset-3"), PresetRepository.getPresets().map { it.id })
    }
}
