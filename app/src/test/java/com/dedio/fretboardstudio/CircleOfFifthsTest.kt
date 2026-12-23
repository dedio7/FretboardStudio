package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.model.CircleKeyMode
import com.dedio.fretboardstudio.model.CircleOfFifthsRepository
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.TriadType
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.UiStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CircleOfFifthsTest {

    @Test
    fun circleKeySignaturesFollowTheOrderOfSharpsAndFlats() {
        val signatures = CircleOfFifthsRepository.STEPS.map { step ->
            when {
                step.isTritoneDual -> "6♯/6♭"
                step.sharpCount > 0 -> "${step.sharpCount}♯"
                step.flatCount > 0 -> "${step.flatCount}♭"
                else -> "0"
            }
        }
        assertEquals(
            listOf("0", "1♯", "2♯", "3♯", "4♯", "5♯", "6♯/6♭", "5♭", "4♭", "3♭", "2♭", "1♭"),
            signatures
        )
    }

    @Test
    fun flatSideKeysUseFlatSpellingsForMajorsAndRelativeMinors() {
        val dbMajor = CircleOfFifthsRepository.stepForIndex(7)
        assertEquals("Db", dbMajor.majorLabel(NoteNotation.ENGLISH))
        assertEquals("REb", dbMajor.majorLabel(NoteNotation.ITALIAN))
        assertEquals("Bbm", dbMajor.minorLabel(NoteNotation.ENGLISH))
        assertEquals("SIbm", dbMajor.minorLabel(NoteNotation.ITALIAN))
        assertEquals("5♭", dbMajor.signatureBadge())

        val dual = CircleOfFifthsRepository.stepForIndex(6)
        assertEquals("F#/Gb", dual.majorLabel(NoteNotation.ENGLISH))
        assertEquals("FA#/SOLb", dual.majorLabel(NoteNotation.ITALIAN))
        assertEquals("D#m/Ebm", dual.minorLabel(NoteNotation.ENGLISH))
        assertEquals("6♯ / 6♭", dual.signatureBadge())

        assertEquals(
            listOf("Db", "Eb", "F", "Gb", "Ab", "Bb", "C"),
            CircleOfFifthsRepository.scaleNotes(dbMajor, CircleKeyMode.MAJOR, NoteNotation.ENGLISH)
        )
        assertEquals(
            listOf("Bb", "C", "Db", "Eb", "F", "Gb", "Ab"),
            CircleOfFifthsRepository.scaleNotes(dbMajor, CircleKeyMode.MINOR, NoteNotation.ENGLISH)
        )
        // Single-accidental name tables: the 7th degree of F# major (E#) is labelled F.
        assertEquals(
            listOf("F#", "G#", "A#", "B", "C#", "D#", "F"),
            CircleOfFifthsRepository.scaleNotes(dual, CircleKeyMode.MAJOR, NoteNotation.ENGLISH)
        )
    }

    @Test
    fun diatonicChordsUseTheKeySignatureSpelling() {
        val dbMajor = CircleOfFifthsRepository.stepForIndex(7)
        assertEquals(
            listOf("Db", "Ebm", "Fm", "Gb", "Ab", "Bbm", "Cdim"),
            CircleOfFifthsRepository.diatonicChords(dbMajor, CircleKeyMode.MAJOR)
                .map { it.displayName(NoteNotation.ENGLISH) }
        )
        assertEquals(
            listOf("Bbm", "Cdim", "Db", "Ebm", "Fm", "Gb", "Ab"),
            CircleOfFifthsRepository.diatonicChords(dbMajor, CircleKeyMode.MINOR)
                .map { it.displayName(NoteNotation.ENGLISH) }
        )
        assertEquals(
            listOf("REb", "MIbm", "FAm", "SOLb", "LAb", "SIbm", "DOdim"),
            CircleOfFifthsRepository.diatonicChords(dbMajor, CircleKeyMode.MAJOR)
                .map { it.displayName(NoteNotation.ITALIAN) }
        )
    }

    @Test
    fun enharmonicPreferenceMatchesConventionalMajorAndMinorKeys() {
        val flatMajorRoots = setOf(1, 3, 5, 8, 10) // Db, Eb, F, Ab, Bb
        val flatMinorRoots = setOf(10, 5, 0, 7, 2) // Bbm, Fm, Cm, Gm, Dm

        Pitch.ALL.forEach { root ->
            assertEquals(
                "major root $root",
                root.semitone in flatMajorRoots,
                CircleOfFifthsRepository.preferFlatForMajorRoot(root.semitone)
            )
            assertEquals(
                "minor root $root",
                root.semitone in flatMinorRoots,
                CircleOfFifthsRepository.preferFlatForMinorRoot(root.semitone)
            )
        }

        assertFalse(CircleOfFifthsRepository.preferFlatForChord(Pitch(6), TriadType.MAJOR.intervals)) // F#
        assertTrue(CircleOfFifthsRepository.preferFlatForChord(Pitch(10), TriadType.MINOR.intervals)) // Bbm
        assertTrue(CircleOfFifthsRepository.preferFlatForTriad(Pitch(1), TriadType.MAJOR)) // Db
        assertFalse(CircleOfFifthsRepository.preferFlatForTriad(Pitch(3), TriadType.MINOR)) // D#m
    }

    @Test
    fun keySignatureStringsRenderBothNotations() {
        val italian = UiStrings(UiLanguage.ITALIAN)
        val english = UiStrings(UiLanguage.ENGLISH)

        assertEquals("Senza alterazioni", italian.circleKeySignature(0, false))
        assertEquals("1 bemolle", italian.circleKeySignature(1, false))
        assertEquals("5 bemolli", italian.circleKeySignature(5, false))
        assertEquals("6 diesis", italian.circleKeySignature(6, true))
        assertEquals("6 diesis / 6 bemolli", italian.circleDualSignature)

        assertEquals("No accidentals", english.circleKeySignature(0, false))
        assertEquals("1 flat", english.circleKeySignature(1, false))
        assertEquals("5 flats", english.circleKeySignature(5, false))
        assertEquals("6 sharps", english.circleKeySignature(6, true))
        assertEquals("6 sharps / 6 flats", english.circleDualSignature)
    }
}
