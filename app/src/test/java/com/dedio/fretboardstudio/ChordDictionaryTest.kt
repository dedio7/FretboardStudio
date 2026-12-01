package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.model.ChordDictionaryRepository
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.TriadRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordDictionaryTest {

    private fun typeOf(id: String) = ChordDictionaryRepository.ALL_TYPES.first { it.id == id }

    @Test
    fun everyChordTypeReturnsAtLeastOneDiagramWithSixStrings() {
        ChordDictionaryRepository.ALL_TYPES.forEach { typeInfo ->
            val diagrams = ChordDictionaryRepository.getDiagramsForChord(
                root = Pitch(0),
                typeInfo = typeInfo,
                notation = NoteNotation.ENGLISH
            )
            assertTrue("Missing diagrams for ${typeInfo.id}", diagrams.isNotEmpty())
            diagrams.forEach { diagram ->
                assertEquals("Wrong string count for ${typeInfo.id}", 6, diagram.stringFrets.size)
                assertEquals("Wrong finger hint count for ${typeInfo.id}", 6, diagram.fingerHints.size)
            }
        }
    }

    @Test
    fun diagramForRequestedRootUsesThatRootInTheTitle() {
        val diagrams = ChordDictionaryRepository.getDiagramsForChord(
            root = Pitch(7),
            typeInfo = typeOf("maj"),
            notation = NoteNotation.ITALIAN
        )
        assertTrue(diagrams.all { it.title.startsWith("SOL") })
        assertTrue(diagrams.any { it.positionLabel.contains("Posizione Aperta") })
    }

    @Test
    fun seventhAndExtendedTypesKeepTheirIntervals() {
        assertEquals(listOf(0, 4, 7, 10), typeOf("dom7").intervals)
        assertEquals(listOf(0, 3, 7, 10), typeOf("m7").intervals)
        assertEquals(listOf(0, 4, 7, 9), typeOf("6").intervals)
        assertEquals(listOf(0, 3, 7, 10, 14), typeOf("m9").intervals)
    }

    @Test
    fun sus2AndSus4TypesUseSecondAndFourth() {
        val sus2 = typeOf("sus2")
        val sus4 = typeOf("sus4")
        assertEquals(listOf(0, 2, 7), sus2.intervals)
        assertEquals(listOf(0, 5, 7), sus4.intervals)
        assertEquals("Tonica + 2M + 5G", sus2.description)
        assertEquals("Tonica + 4G + 5G", sus4.description)
        assertEquals("1", TriadRole.ROOT.shortLabel)
    }

    @Test
    fun powerchordDiagramsContainOnlyRootAndFifth() {
        val root = 5 // F
        val diagrams = ChordDictionaryRepository.getDiagramsForChord(
            root = Pitch(root),
            typeInfo = typeOf("power"),
            notation = NoteNotation.ENGLISH,
            tuning = GuitarTuning.STANDARD
        )
        assertTrue(diagrams.isNotEmpty())

        val openSemitonesByStringNumber = GuitarTuning.STANDARD.getStringInfoList()
            .associate { it.stringNumber to it.openPitch.semitone }
        diagrams.forEach { diagram ->
            // stringFrets goes from string 6 (low E) to string 1 (high E).
            val sounded = diagram.stringFrets.mapIndexedNotNull { index, fret ->
                if (fret < 0) null else (openSemitonesByStringNumber[6 - index]!! + fret) % 12
            }.toSet()
            assertTrue("Unexpected notes in powerchord: $sounded", sounded.all { it == root || it == (root + 7) % 12 })
        }
    }

    @Test
    fun nonStandardTuningIsHonoured() {
        val standard = ChordDictionaryRepository.getDiagramsForChord(
            root = Pitch(0), typeInfo = typeOf("power"), notation = NoteNotation.ENGLISH,
            tuning = GuitarTuning.STANDARD
        )
        val dropD = ChordDictionaryRepository.getDiagramsForChord(
            root = Pitch(0), typeInfo = typeOf("power"), notation = NoteNotation.ENGLISH,
            tuning = GuitarTuning.DROP_D
        )
        assertFalse("Drop D should expose a low-root voicing", standard == dropD)
    }
}
