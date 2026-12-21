package com.dedio.fretboardstudio.model

enum class CircleKeyMode {
    MAJOR,
    MINOR
}

enum class CircleHarmonicRelation {
    PRIMARY,
    RELATIVE,
    NEIGHBOR_PRIMARY,
    NEIGHBOR_SECONDARY,
    NONE
}

data class CircleKeyStep(
    val stepIndex: Int,
    val majorPitch: Pitch,
    val minorPitch: Pitch,
    val preferFlat: Boolean,
    val sharpCount: Int = 0,
    val flatCount: Int = 0,
    val isTritoneDual: Boolean = false
) {
    fun majorLabel(notation: NoteNotation): String {
        if (isTritoneDual) {
            return if (notation == NoteNotation.ITALIAN) "FA#/SOLb" else "F#/Gb"
        }
        return majorPitch.getDisplayName(notation, preferFlat = preferFlat)
    }

    fun minorLabel(notation: NoteNotation): String {
        if (isTritoneDual) {
            return if (notation == NoteNotation.ITALIAN) "RE#m/MIbm" else "D#m/Ebm"
        }
        return "${minorPitch.getDisplayName(notation, preferFlat = preferFlat)}m"
    }

    fun signatureBadge(): String = when {
        isTritoneDual -> "6♯ / 6♭"
        sharpCount > 0 -> "${sharpCount}♯"
        flatCount > 0 -> "${flatCount}♭"
        else -> "0"
    }

    fun alteredNotes(notation: NoteNotation): List<String> {
        val sharpOrder = if (notation == NoteNotation.ITALIAN) {
            listOf("FA#", "DO#", "SOL#", "RE#", "LA#", "MI#", "SI#")
        } else {
            listOf("F#", "C#", "G#", "D#", "A#", "E#", "B#")
        }
        val flatOrder = if (notation == NoteNotation.ITALIAN) {
            listOf("SIb", "MIb", "LAb", "REb", "SOLb", "DOb", "FAb")
        } else {
            listOf("Bb", "Eb", "Ab", "Db", "Gb", "Cb", "Fb")
        }
        return when {
            isTritoneDual -> sharpOrder.take(6)
            sharpCount > 0 -> sharpOrder.take(sharpCount)
            flatCount > 0 -> flatOrder.take(flatCount)
            else -> emptyList()
        }
    }
}

data class DiatonicChordInfo(
    val romanNumeral: String,
    val pitch: Pitch,
    val quality: TriadType,
    val dictionaryTypeId: String,
    val preferFlat: Boolean
) {
    fun displayName(notation: NoteNotation): String {
        val note = pitch.getDisplayName(notation, preferFlat = preferFlat)
        return when (quality) {
            TriadType.MAJOR -> note
            TriadType.MINOR -> "${note}m"
            TriadType.DIMINISHED -> "${note}dim"
            else -> "$note ${quality.symbol}".trim()
        }
    }
}

object CircleOfFifthsRepository {

    fun preferFlatForMajorRoot(rootSemitone: Int): Boolean =
        STEPS.firstOrNull { it.majorPitch.semitone == ((rootSemitone % 12) + 12) % 12 }?.preferFlat
            ?: (rootSemitone in setOf(1, 3, 5, 8, 10))

    fun preferFlatForMinorRoot(rootSemitone: Int): Boolean =
        STEPS.firstOrNull { it.minorPitch.semitone == ((rootSemitone % 12) + 12) % 12 }?.preferFlat
            ?: (rootSemitone in setOf(1, 3, 5, 8, 10))

    fun preferFlatForPitch(root: Pitch, scaleType: ScaleType? = null): Boolean =
        scaleType?.prefersFlatForRoot(root) ?: preferFlatForMajorRoot(root.semitone)

    fun preferFlatForTriad(root: Pitch, triadType: TriadType): Boolean =
        preferFlatForChord(root, triadType.intervals)

    /** Root/chord spelling: minor chords follow their relative minor key. */
    fun preferFlatForChord(root: Pitch, intervals: List<Int>): Boolean =
        if (intervals.getOrNull(1) == 3) {
            preferFlatForMinorRoot(root.semitone)
        } else {
            preferFlatForMajorRoot(root.semitone)
        }

    /**
     * Degree-aware spelling for educational formula text. Altered fifths are named
     * by their alteration (flat for diminished, sharp for augmented) instead of
     * inheriting the key signature.
     */
    fun preferFlatForTriadDegree(root: Pitch, triadType: TriadType, degreeIndex: Int): Boolean =
        when (degreeIndex) {
            2 -> when {
                triadType.isDiminishedFifth -> true
                triadType.isAugmentedFifth -> false
                else -> preferFlatForTriad(root, triadType)
            }
            else -> preferFlatForTriad(root, triadType)
        }

    val STEPS: List<CircleKeyStep> = listOf(
        CircleKeyStep(0, Pitch(0), Pitch(9), preferFlat = false),                       // C / Am
        CircleKeyStep(1, Pitch(7), Pitch(4), preferFlat = false, sharpCount = 1),       // G / Em
        CircleKeyStep(2, Pitch(2), Pitch(11), preferFlat = false, sharpCount = 2),      // D / Bm
        CircleKeyStep(3, Pitch(9), Pitch(6), preferFlat = false, sharpCount = 3),       // A / F#m
        CircleKeyStep(4, Pitch(4), Pitch(1), preferFlat = false, sharpCount = 4),       // E / C#m
        CircleKeyStep(5, Pitch(11), Pitch(8), preferFlat = false, sharpCount = 5),      // B / G#m
        CircleKeyStep(6, Pitch(6), Pitch(3), preferFlat = false, sharpCount = 6, flatCount = 6, isTritoneDual = true), // F#-Gb / D#m-Ebm
        CircleKeyStep(7, Pitch(1), Pitch(10), preferFlat = true, flatCount = 5),        // Db / Bbm
        CircleKeyStep(8, Pitch(8), Pitch(5), preferFlat = true, flatCount = 4),         // Ab / Fm
        CircleKeyStep(9, Pitch(3), Pitch(0), preferFlat = true, flatCount = 3),         // Eb / Cm
        CircleKeyStep(10, Pitch(10), Pitch(7), preferFlat = true, flatCount = 2),       // Bb / Gm
        CircleKeyStep(11, Pitch(5), Pitch(2), preferFlat = true, flatCount = 1)         // F / Dm
    )

    fun stepForIndex(index: Int): CircleKeyStep {
        val normalized = ((index % 12) + 12) % 12
        return STEPS[normalized]
    }

    fun stepIndexForPitch(pitch: Pitch, mode: CircleKeyMode): Int {
        val found = when (mode) {
            CircleKeyMode.MAJOR -> STEPS.indexOfFirst { it.majorPitch == pitch }
            CircleKeyMode.MINOR -> STEPS.indexOfFirst { it.minorPitch == pitch }
        }
        return if (found >= 0) found else 0
    }

    fun activePitch(step: CircleKeyStep, mode: CircleKeyMode): Pitch =
        if (mode == CircleKeyMode.MAJOR) step.majorPitch else step.minorPitch

    fun activeScaleType(mode: CircleKeyMode): ScaleType =
        if (mode == CircleKeyMode.MAJOR) ScaleType.MAJOR else ScaleType.MINOR_NATURAL

    fun scaleNotes(step: CircleKeyStep, mode: CircleKeyMode, notation: NoteNotation): List<String> {
        val root = activePitch(step, mode)
        val scale = activeScaleType(mode)
        return scale.intervals.map { interval ->
            Pitch.fromSemitone(root.semitone + interval)
                .getDisplayName(notation, preferFlat = step.preferFlat)
        }
    }

    fun diatonicChords(step: CircleKeyStep, mode: CircleKeyMode): List<DiatonicChordInfo> {
        val root = activePitch(step, mode)
        val specs = if (mode == CircleKeyMode.MAJOR) {
            listOf(
                Triple("I", 0, TriadType.MAJOR to "maj"),
                Triple("ii", 2, TriadType.MINOR to "min"),
                Triple("iii", 4, TriadType.MINOR to "min"),
                Triple("IV", 5, TriadType.MAJOR to "maj"),
                Triple("V", 7, TriadType.MAJOR to "maj"),
                Triple("vi", 9, TriadType.MINOR to "min"),
                Triple("vii°", 11, TriadType.DIMINISHED to "dim")
            )
        } else {
            listOf(
                Triple("i", 0, TriadType.MINOR to "min"),
                Triple("ii°", 2, TriadType.DIMINISHED to "dim"),
                Triple("III", 3, TriadType.MAJOR to "maj"),
                Triple("iv", 5, TriadType.MINOR to "min"),
                Triple("v", 7, TriadType.MINOR to "min"),
                Triple("VI", 8, TriadType.MAJOR to "maj"),
                Triple("VII", 10, TriadType.MAJOR to "maj")
            )
        }

        return specs.map { (roman, offset, typePair) ->
            DiatonicChordInfo(
                romanNumeral = roman,
                pitch = Pitch.fromSemitone(root.semitone + offset),
                quality = typePair.first,
                dictionaryTypeId = typePair.second,
                preferFlat = step.preferFlat
            )
        }
    }

    fun relationFor(
        selectedStepIndex: Int,
        selectedMode: CircleKeyMode,
        candidateStepIndex: Int,
        isCandidateMinorRing: Boolean
    ): CircleHarmonicRelation {
        val sel = ((selectedStepIndex % 12) + 12) % 12
        val cand = ((candidateStepIndex % 12) + 12) % 12
        val left = (sel + 11) % 12
        val right = (sel + 1) % 12

        return when (selectedMode) {
            CircleKeyMode.MAJOR -> when {
                cand == sel && !isCandidateMinorRing -> CircleHarmonicRelation.PRIMARY
                cand == sel && isCandidateMinorRing -> CircleHarmonicRelation.RELATIVE
                (cand == left || cand == right) && !isCandidateMinorRing -> CircleHarmonicRelation.NEIGHBOR_PRIMARY
                (cand == left || cand == right) && isCandidateMinorRing -> CircleHarmonicRelation.NEIGHBOR_SECONDARY
                else -> CircleHarmonicRelation.NONE
            }
            CircleKeyMode.MINOR -> when {
                cand == sel && isCandidateMinorRing -> CircleHarmonicRelation.PRIMARY
                cand == sel && !isCandidateMinorRing -> CircleHarmonicRelation.RELATIVE
                (cand == left || cand == right) && isCandidateMinorRing -> CircleHarmonicRelation.NEIGHBOR_PRIMARY
                (cand == left || cand == right) && !isCandidateMinorRing -> CircleHarmonicRelation.NEIGHBOR_SECONDARY
                else -> CircleHarmonicRelation.NONE
            }
        }
    }

    fun buildCadenceSlots(step: CircleKeyStep, mode: CircleKeyMode): List<ChordSlot> {
        val chords = diatonicChords(step, mode)
        // I - IV - V in Major, i - iv - v in Minor
        val indices = listOf(0, 3, 4)
        return indices.mapIndexed { slotIdx, degreeIdx ->
            val chord = chords[degreeIdx]
            ChordSlot(
                root = chord.pitch,
                quality = chord.quality,
                slotIndex = slotIdx
            )
        }
    }

    fun buildPopProgressionSlots(step: CircleKeyStep, mode: CircleKeyMode): List<ChordSlot> {
        val chords = diatonicChords(step, mode)
        // I - V - vi - IV in Major, i - VI - III - VII in Minor
        val indices = if (mode == CircleKeyMode.MAJOR) listOf(0, 4, 5, 3) else listOf(0, 5, 2, 6)
        return indices.mapIndexed { slotIdx, degreeIdx ->
            val chord = chords[degreeIdx]
            ChordSlot(
                root = chord.pitch,
                quality = chord.quality,
                slotIndex = slotIdx
            )
        }
    }
}
