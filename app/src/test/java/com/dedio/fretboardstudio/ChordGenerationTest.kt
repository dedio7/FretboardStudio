package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.model.ChordDictionaryRepository
import com.dedio.fretboardstudio.model.CircleOfFifthsRepository
import com.dedio.fretboardstudio.model.GuitarConstants
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.TriadCalculator
import com.dedio.fretboardstudio.model.TriadInversion
import com.dedio.fretboardstudio.model.TriadType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordGenerationTest {

    private fun soundedPitches(frets: List<Int>, tuning: GuitarTuning): Set<Int> {
        val strings = tuning.getStringInfoList()
        return frets.mapIndexedNotNull { index, fret ->
            if (fret < 0) null else {
                val stringNumber = 6 - index
                val open = strings.first { it.stringNumber == stringNumber }.openPitch.semitone
                (open + fret) % 12
            }
        }.toSet()
    }

    private fun assertDiagramIsMusicallyCorrect(
        root: Pitch,
        intervals: List<Int>,
        frets: List<Int>,
        tuning: GuitarTuning,
        context: String
    ) {
        val pitches = soundedPitches(frets, tuning)
        val expected = intervals.map { (root.semitone + it) % 12 }.toSet()

        assertTrue("$context: no sounded notes", pitches.isNotEmpty())
        assertTrue("$context: root ${root.semitone} missing from $pitches", root.semitone in pitches)
        assertTrue(
            "$context: unexpected notes ${pitches - expected} in chord $expected",
            (pitches - expected).isEmpty()
        )
        assertTrue(
            "$context: missing chord tones ${expected - pitches}",
            pitches.containsAll(expected)
        )
    }

    @Test
    fun standardDictionaryDiagramsAreMusicallyCorrectForEveryRootAndType() {
        ChordDictionaryRepository.ALL_TYPES.forEach { type ->
            Pitch.ALL.forEach { root ->
                val diagrams = ChordDictionaryRepository.getDiagramsForChord(
                    root = root,
                    typeInfo = type,
                    notation = NoteNotation.ENGLISH,
                    tuning = GuitarTuning.STANDARD
                )
                assertTrue("No ${type.id} diagram for root ${root.semitone}", diagrams.isNotEmpty())
                diagrams.forEach { diagram ->
                    assertDiagramIsMusicallyCorrect(
                        root, type.intervals, diagram.stringFrets, GuitarTuning.STANDARD,
                        "${type.id} root ${root.semitone} (${diagram.positionLabel})"
                    )
                }
            }
        }
    }

    @Test
    fun dictionaryDiagramsAreMusicallyCorrectForEveryTuning() {
        GuitarTuning.entries.forEach { tuning ->
            ChordDictionaryRepository.ALL_TYPES.forEach { type ->
                Pitch.ALL.forEach { root ->
                    val diagrams = ChordDictionaryRepository.getDiagramsForChord(
                        root = root,
                        typeInfo = type,
                        notation = NoteNotation.ENGLISH,
                        tuning = tuning
                    )
                    assertTrue(
                        "No ${type.id} diagram for root ${root.semitone} in ${tuning.name}",
                        diagrams.isNotEmpty()
                    )
                    diagrams.forEach { diagram ->
                        assertDiagramIsMusicallyCorrect(
                            root, type.intervals, diagram.stringFrets, tuning,
                            "${type.id} root ${root.semitone} in ${tuning.name} (${diagram.positionLabel})"
                        )
                    }
                }
            }
        }
    }

    @Test
    fun dictionaryLabelsDoNotExposeShapeNames() {
        GuitarTuning.entries.forEach { tuning ->
            ChordDictionaryRepository.ALL_TYPES.forEach { type ->
                val diagrams = ChordDictionaryRepository.getDiagramsForChord(
                    root = Pitch(0), typeInfo = type, notation = NoteNotation.ENGLISH, tuning = tuning
                )
                diagrams.forEach { diagram ->
                    assertTrue(
                        "Shape name still visible: ${diagram.positionLabel}",
                        !diagram.positionLabel.contains("Forma") && !diagram.positionLabel.contains("-Shape")
                    )
                }
            }
        }
    }

    @Test
    fun everyDiagramFitsTheFiveFretWindowDrawnByTheUi() {
        GuitarTuning.entries.forEach { tuning ->
            ChordDictionaryRepository.ALL_TYPES.forEach { type ->
                Pitch.ALL.forEach { root ->
                    val diagrams = ChordDictionaryRepository.getDiagramsForChord(
                        root = root, typeInfo = type, notation = NoteNotation.ENGLISH, tuning = tuning
                    )
                    diagrams.forEach { diagram ->
                        diagram.stringFrets.filter { it > 0 }.forEach { fret ->
                            val relativeFret = if (diagram.baseFret > 1) {
                                fret - diagram.baseFret + 1
                            } else {
                                fret
                            }
                            assertTrue(
                                "${type.id} root ${root.semitone} in ${tuning.name}: " +
                                    "fret $fret renders at $relativeFret (base ${diagram.baseFret})",
                                relativeFret in 1..5
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun triadVoicingsArePlayableAndMatchTheirInversionForEveryRootTypeAndTuning() {
        val expectedRoles = mapOf(
            TriadInversion.ROOT_POSITION to listOf(0, 1, 2),
            TriadInversion.FIRST_INVERSION to listOf(1, 2, 0),
            TriadInversion.SECOND_INVERSION to listOf(2, 0, 1)
        )

        GuitarTuning.entries.forEach { tuning ->
            Pitch.ALL.forEach { root ->
                TriadType.entries.forEach { type ->
                    (1..6).forEach { baseString ->
                        val stringSet = TriadCalculator.getStringSetForBaseString(baseString)
                        val voicings = TriadCalculator.findVoicings(root, type, stringSet, tuning)
                        assertTrue(
                            "No ${type.name} voicing for root ${root.semitone}, string $baseString in ${tuning.name}",
                            voicings.isNotEmpty()
                        )
                        voicings.forEach { voicing ->
                            assertEquals(3, voicing.notes.size)
                            assertEquals(stringSet, voicing.notes.map { it.stringNumber })
                            val indexes = expectedRoles.getValue(voicing.inversion)
                            val expectedPitches = indexes.map { type.intervals[it] }
                                .map { (root.semitone + it) % 12 }
                            assertEquals(expectedPitches, voicing.notes.map { it.pitch.semitone })
                            assertTrue(voicing.notes.all { it.fret in 0..GuitarConstants.TOTAL_FRETS })
                            val playedFrets = voicing.notes.map { it.fret }.filter { it > 0 }
                            val span = if (playedFrets.isEmpty()) 0 else playedFrets.max() - playedFrets.min()
                            assertTrue("Voicing span too wide: $voicing", span <= 12)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun everySelectableInversionHasAtLeastOneVoicing() {
        val selectable = TriadInversion.entries.filter { it != TriadInversion.ALL }

        GuitarTuning.entries.forEach { tuning ->
            Pitch.ALL.forEach { root ->
                TriadType.entries.forEach { type ->
                    (3..6).forEach { baseString ->
                        val voicings = TriadCalculator.findVoicings(
                            root, type, TriadCalculator.getStringSetForBaseString(baseString), tuning
                        )
                        selectable.forEach { inversion ->
                            assertTrue(
                                "No ${inversion.name} voicing for ${type.name} root ${root.semitone}, " +
                                    "string $baseString in ${tuning.name}",
                                voicings.any { it.inversion == inversion }
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun triadFormulaDescribesTheRealIntervalBetweenThirdAndFifth() {
        val fifthLabels = mapOf(
            TriadType.MAJOR to "3ª Minore",
            TriadType.MINOR to "3ª Maggiore",
            TriadType.DIMINISHED to "3ª Minore",
            TriadType.AUGMENTED to "3ª Maggiore",
            TriadType.SUS2 to "4ª Giusta",
            TriadType.SUS4 to "2ª Maggiore"
        )

        Pitch.ALL.forEach { root ->
            TriadType.entries.forEach { type ->
                val details = TriadCalculator.buildFormulaExplanation(root, type, NoteNotation.ITALIAN)
                val third = Pitch.fromSemitone(root.semitone + type.intervals[1])
                val fifth = Pitch.fromSemitone(root.semitone + type.intervals[2])

                val thirdPreferFlat = CircleOfFifthsRepository.preferFlatForTriadDegree(root, type, 1)
                val fifthPreferFlat = CircleOfFifthsRepository.preferFlatForTriadDegree(root, type, 2)
                assertEquals(
                    "${type.name} root ${root.semitone}: wrong third spelling",
                    third.getDisplayName(NoteNotation.ITALIAN, thirdPreferFlat),
                    details.thirdName
                )
                assertEquals(
                    "${type.name} root ${root.semitone}: wrong fifth spelling",
                    fifth.getDisplayName(NoteNotation.ITALIAN, fifthPreferFlat),
                    details.fifthName
                )
                assertTrue(
                    "${type.name} root ${root.semitone}: wrong fifth label in ${details.secondIntervalDescription}",
                    details.secondIntervalDescription.contains(fifthLabels.getValue(type))
                )
            }
        }
    }
}
