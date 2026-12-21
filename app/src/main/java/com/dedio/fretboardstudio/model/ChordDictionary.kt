package com.dedio.fretboardstudio.model

enum class ChordCategory(val title: String) {
    TRIADS("Triadi Base"),
    SEVENTHS("Accordi di 7ª"),
    EXTENDED("Estesi & Sesti"),
    POWERCHORDS("Powerchords")
}

data class ChordTypeInfo(
    val id: String,
    val name: String,
    val symbol: String,
    val category: ChordCategory,
    val intervals: List<Int>,
    val description: String
)

data class ChordDiagram(
    val title: String,
    val baseFret: Int,
    // 6 integers representing frets for strings 6 to 1 (Low E to High E):
    // -1 = Muted (X), 0 = Open (O), >0 = Fret relative or absolute
    val stringFrets: List<Int>,
    // 6 integers for finger numbers (1=Index, 2=Middle, 3=Ring, 4=Pinky, 0=None)
    val fingerHints: List<Int>,
    val barreFret: Int? = null,
    val positionLabel: String = ""
)

object ChordDictionaryRepository {

    val ALL_TYPES = listOf(
        // Triads
        ChordTypeInfo("maj", "Maggiore", "", ChordCategory.TRIADS, listOf(0, 4, 7), "Tonica + 3M + 5G"),
        ChordTypeInfo("min", "Minore", "m", ChordCategory.TRIADS, listOf(0, 3, 7), "Tonica + 3m + 5G"),
        ChordTypeInfo("dim", "Diminuita", "dim", ChordCategory.TRIADS, listOf(0, 3, 6), "Tonica + 3m + 5♭"),
        ChordTypeInfo("aug", "Aumentata", "aug", ChordCategory.TRIADS, listOf(0, 4, 8), "Tonica + 3M + 5♯"),
        ChordTypeInfo("sus2", "Sus2", "sus2", ChordCategory.TRIADS, listOf(0, 2, 7), "Tonica + 2M + 5G"),
        ChordTypeInfo("sus4", "Sus4", "sus4", ChordCategory.TRIADS, listOf(0, 5, 7), "Tonica + 4G + 5G"),

        // Sevenths
        ChordTypeInfo("dom7", "Dominante 7", "7", ChordCategory.SEVENTHS, listOf(0, 4, 7, 10), "Tonica + 3M + 5G + 7m"),
        ChordTypeInfo("maj7", "Maggiore 7", "Maj7", ChordCategory.SEVENTHS, listOf(0, 4, 7, 11), "Tonica + 3M + 5G + 7M"),
        ChordTypeInfo("m7", "Minore 7", "m7", ChordCategory.SEVENTHS, listOf(0, 3, 7, 10), "Tonica + 3m + 5G + 7m"),
        ChordTypeInfo("m7b5", "Semidiminuito", "m7♭5", ChordCategory.SEVENTHS, listOf(0, 3, 6, 10), "Tonica + 3m + 5♭ + 7m"),
        ChordTypeInfo("dim7", "Diminuito 7", "dim7", ChordCategory.SEVENTHS, listOf(0, 3, 6, 9), "Tonica + 3m + 5♭ + 7dim"),
        ChordTypeInfo("mMaj7", "Minore-Maggiore 7", "mMaj7", ChordCategory.SEVENTHS, listOf(0, 3, 7, 11), "Tonica + 3m + 5G + 7M"),

        // Extended & Sixths
        ChordTypeInfo("add9", "Add9", "add9", ChordCategory.EXTENDED, listOf(0, 4, 7, 14), "Tonica + 3M + 5G + 9M"),
        ChordTypeInfo("6", "Sesta", "6", ChordCategory.EXTENDED, listOf(0, 4, 7, 9), "Tonica + 3M + 5G + 6M"),
        ChordTypeInfo("m6", "Minore 6", "m6", ChordCategory.EXTENDED, listOf(0, 3, 7, 9), "Tonica + 3m + 5G + 6M"),
        ChordTypeInfo("9", "Nona Dominante", "9", ChordCategory.EXTENDED, listOf(0, 4, 7, 10, 14), "Tonica + 3M + 5G + 7m + 9M"),
        ChordTypeInfo("maj9", "Maggiore 9", "Maj9", ChordCategory.EXTENDED, listOf(0, 4, 7, 11, 14), "Tonica + 3M + 5G + 7M + 9M"),
        ChordTypeInfo("m9", "Minore 9", "m9", ChordCategory.EXTENDED, listOf(0, 3, 7, 10, 14), "Tonica + 3m + 5G + 7m + 9M"),

        // Powerchords
        ChordTypeInfo("power", "Powerchord", "5", ChordCategory.POWERCHORDS, listOf(0, 7), "Tonica + 5ª Giusta")
    )

    fun getDiagramsForChord(root: Pitch, typeInfo: ChordTypeInfo, notation: NoteNotation, tuning: GuitarTuning = GuitarTuning.STANDARD): List<ChordDiagram> {
        if (typeInfo.id == "power") {
            return getPowerchordDiagrams(root, tuning, notation)
        }

        val preferFlat = CircleOfFifthsRepository.preferFlatForChord(root, typeInfo.intervals)
        val rootName = root.getDisplayName(notation, preferFlat)
        val fullTitle = "$rootName ${typeInfo.symbol}".trim()
        val shift = root.semitone
        val chordId = typeInfo.id
        val isMinor = typeInfo.intervals.getOrNull(1) == 3
        val isStandardTuning = tuning == GuitarTuning.STANDARD

        val diagrams = mutableListOf<ChordDiagram>()

        // Curated open shapes are only valid for the tuning they were written for.
        if (isStandardTuning && shift == 0) { // C (DO)
            val openFrets = when (chordId) {
                "min" -> listOf(-1, 3, 5, 5, 4, 3)
                "dim" -> listOf(-1, 3, 4, 5, 4, -1)
                "aug" -> listOf(-1, 3, 2, 1, 1, 0)
                "sus2" -> listOf(-1, 3, 0, 0, 1, 3)
                "sus4" -> listOf(-1, 3, 3, 0, 1, 1)
                "dom7" -> listOf(-1, 3, 2, 3, 1, 0)
                "maj7" -> listOf(-1, 3, 2, 0, 0, 0)
                "m7" -> listOf(-1, 3, 5, 3, 4, 3)
                "m7b5" -> listOf(-1, 3, 4, 3, 4, -1)
                "dim7" -> listOf(-1, 3, 4, 2, 4, 2)
                "mMaj7" -> listOf(-1, 3, 5, 4, 4, 3)
                "add9" -> listOf(-1, 3, 2, 0, 3, 0)
                "6" -> listOf(-1, 3, 2, 2, 1, 0)
                "m6" -> listOf(-1, 3, 2, 2, 1, 3)
                "9" -> listOf(-1, 3, 2, 3, 3, 3)
                "maj9" -> listOf(-1, 3, 2, 4, 3, 0)
                "m9" -> listOf(-1, 3, 1, 3, 3, 3)
                else -> listOf(-1, 3, 2, 0, 1, 0)
            }
            val posLabel = "Posizione Aperta"
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = 1,
                    stringFrets = openFrets,
                    fingerHints = listOf(0, 3, 2, 0, 1, 0),
                    positionLabel = posLabel
                )
            )
        } else if (isStandardTuning && shift == 9) { // A (LA)
            val openFrets = when (chordId) {
                "min" -> listOf(-1, 0, 2, 2, 1, 0)
                "dim" -> listOf(-1, 0, 1, 2, 1, 0)
                "aug" -> listOf(-1, 0, 3, 2, 2, 1)
                "sus2" -> listOf(-1, 0, 2, 2, 0, 0)
                "sus4" -> listOf(-1, 0, 2, 2, 3, 0)
                "dom7" -> listOf(-1, 0, 2, 0, 2, 0)
                "maj7" -> listOf(-1, 0, 2, 1, 2, 0)
                "m7" -> listOf(-1, 0, 2, 0, 1, 0)
                "m7b5" -> listOf(-1, 0, 1, 0, 1, 0)
                "dim7" -> listOf(-1, 0, 1, 2, 1, 2)
                "mMaj7" -> listOf(-1, 0, 2, 1, 1, 0)
                "add9" -> listOf(-1, 0, 2, 4, 2, 0)
                "6" -> listOf(-1, 0, 2, 2, 2, 2)
                "m6" -> listOf(-1, 0, 2, 2, 1, 2)
                "9" -> listOf(-1, 0, 2, 1, 0, 0)
                "maj9" -> listOf(-1, 0, 2, 1, 0, 2)
                "m9" -> listOf(-1, 0, 2, 0, 0, 0)
                else -> listOf(-1, 0, 2, 2, 2, 0)
            }
            val posLabel = "Posizione Aperta"
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = 1,
                    stringFrets = openFrets,
                    fingerHints = listOf(0, 0, 1, 2, 3, 0),
                    positionLabel = posLabel
                )
            )
        } else if (isStandardTuning && shift == 4) { // E (MI)
            val openFrets = when (chordId) {
                "min" -> listOf(0, 2, 2, 0, 0, 0)
                "dim" -> listOf(0, 1, 2, 3, 2, 0)
                "aug" -> listOf(0, 3, 2, 1, 1, 0)
                "sus2" -> listOf(0, 2, 4, 4, 0, 0)
                "sus4" -> listOf(0, 2, 2, 2, 0, 0)
                "dom7" -> listOf(0, 2, 0, 1, 0, 0)
                "maj7" -> listOf(0, 2, 1, 1, 0, 0)
                "m7" -> listOf(0, 2, 2, 0, 3, 0)
                "m7b5" -> listOf(0, 1, 2, 0, 2, 0)
                "dim7" -> listOf(0, 1, 2, 0, 2, 3)
                "mMaj7" -> listOf(0, 2, 2, 0, 0, 0)
                "add9" -> listOf(0, 2, 4, 1, 0, 0)
                "6" -> listOf(0, 2, 2, 1, 2, 0)
                "m6" -> listOf(0, 2, 2, 0, 2, 0)
                "9" -> listOf(0, 2, 0, 1, 0, 2)
                "maj9" -> listOf(0, 2, 1, 1, 0, 2)
                "m9" -> listOf(0, 2, 0, 0, 0, 2)
                else -> listOf(0, 2, 2, 1, 0, 0)
            }
            val posLabel = "Posizione Aperta"
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = 1,
                    stringFrets = openFrets,
                    fingerHints = listOf(0, 2, 3, 1, 0, 0),
                    positionLabel = posLabel
                )
            )
        } else if (isStandardTuning && shift == 7) { // G (SOL)
            val openFrets = when (chordId) {
                "min" -> listOf(3, 1, 0, 0, 3, 3)
                "dim" -> listOf(3, 4, 5, 6, 5, 3)
                "aug" -> listOf(3, 2, 1, 0, 0, 3)
                "sus2" -> listOf(3, 0, 0, 0, 3, 3)
                "sus4" -> listOf(3, 3, 0, 0, 1, 3)
                "dom7" -> listOf(3, 2, 0, 0, 0, 1)
                "maj7" -> listOf(3, 2, 0, 0, 0, 2)
                "m7" -> listOf(3, 5, 3, 3, 3, 3)
                "m7b5" -> listOf(3, 1, 3, 2, 2, 1)
                "dim7" -> listOf(3, 4, 2, 3, 2, -1)
                "mMaj7" -> listOf(3, 1, 0, 3, 3, 3)
                "add9" -> listOf(3, 2, 0, 2, 0, 3)
                "6" -> listOf(3, 2, 0, 2, 0, 0)
                "m6" -> listOf(3, 1, 2, 2, 3, 3)
                "9" -> listOf(3, 2, 3, 2, 3, 3)
                "maj9" -> listOf(3, 2, 4, 2, 3, 3)
                "m9" -> listOf(3, 1, 3, 3, 3, 3)
                else -> listOf(3, 2, 0, 0, 0, 3)
            }
            val posLabel = "Posizione Aperta"
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = 1,
                    stringFrets = openFrets,
                    fingerHints = listOf(2, 1, 0, 0, 0, 3),
                    positionLabel = posLabel
                )
            )
        } else if (isStandardTuning && shift == 2) { // D (RE)
            val openFrets = when (chordId) {
                "min" -> listOf(-1, -1, 0, 2, 3, 1)
                "dim" -> listOf(-1, -1, 0, 1, 3, 1)
                "aug" -> listOf(-1, -1, 0, 3, 3, 2)
                "sus2" -> listOf(-1, -1, 0, 2, 3, 0)
                "sus4" -> listOf(-1, -1, 0, 2, 3, 3)
                "dom7" -> listOf(-1, -1, 0, 2, 1, 2)
                "maj7" -> listOf(-1, -1, 0, 2, 2, 2)
                "m7" -> listOf(-1, -1, 0, 2, 1, 1)
                "m7b5" -> listOf(-1, -1, 0, 1, 1, 1)
                "dim7" -> listOf(-1, -1, 0, 1, 0, 1)
                "mMaj7" -> listOf(-1, -1, 0, 2, 1, 0)
                "add9" -> listOf(-1, -1, 0, 2, 3, 0)
                "6" -> listOf(-1, -1, 0, 2, 0, 2)
                "m6" -> listOf(-1, -1, 0, 2, 1, 2)
                "9" -> listOf(-1, -1, 0, 2, 1, 3)
                "maj9" -> listOf(-1, -1, 0, 2, 1, 4)
                "m9" -> listOf(-1, -1, 0, 2, 1, 3)
                else -> listOf(-1, -1, 0, 2, 3, 2)
            }
            val posLabel = "Posizione Aperta"
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = 1,
                    stringFrets = openFrets,
                    fingerHints = listOf(0, 0, 0, 1, 3, 2),
                    positionLabel = posLabel
                )
            )
        }

        // Barre shapes for all keys:

        // 1. Barre with the root on the 5th string
        val aFret = (shift - 9 + 12) % 12
        if (isStandardTuning && aFret in 1..12) {
            val aFrets = when (chordId) {
                "min" -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret + 1, aFret)
                "dim" -> listOf(-1, aFret, aFret + 1, aFret + 2, aFret + 1, aFret)
                "aug" -> listOf(-1, aFret, aFret + 3, aFret + 2, aFret + 1, aFret)
                "sus2" -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret, aFret)
                "sus4" -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret + 3, aFret)
                "dom7" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 3, aFret)
                "maj7" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 2, aFret)
                "m7" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 1, aFret)
                "m7b5" -> listOf(-1, aFret, aFret + 1, aFret + 1, aFret + 1, aFret)
                "dim7" -> listOf(-1, aFret, aFret + 1, aFret + 2, aFret + 1, aFret)
                "mMaj7" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 1, aFret)
                "add9" -> listOf(-1, aFret, aFret + 2, aFret + 4, aFret + 2, aFret)
                "6" -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret + 2, aFret + 2)
                "m6" -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret + 1, aFret + 2)
                "9" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 3, aFret + 3)
                "maj9" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 2, aFret + 3)
                "m9" -> listOf(-1, aFret, aFret + 2, aFret + 1, aFret + 1, aFret + 3)
                else -> listOf(-1, aFret, aFret + 2, aFret + 2, aFret + 2, aFret)
            }
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = aFret,
                    stringFrets = aFrets,
                    fingerHints = listOf(0, 1, 2, 3, 4, 1),
                    barreFret = aFret,
                    positionLabel = "Barrè Tasto $aFret · corda 5"
                )
            )
        }

        // 2. Barre with the root on the 6th string
        val eFret = (shift - 4 + 12) % 12
        if (isStandardTuning && eFret in 1..12) {
            val eFrets = when (chordId) {
                "min" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret, eFret)
                "dim" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret - 1, eFret)
                "aug" -> listOf(eFret, eFret + 3, eFret + 2, eFret + 1, eFret + 1, eFret)
                "sus2" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 2, eFret, eFret)
                "sus4" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 2, eFret, eFret)
                "dom7" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret + 3, eFret)
                "maj7" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret + 4, eFret)
                "m7" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret + 3, eFret)
                "m7b5" -> listOf(eFret, eFret + 2, eFret + 1, eFret, eFret + 3, eFret)
                "dim7" -> listOf(eFret, eFret + 2, eFret + 1, eFret, eFret + 2, eFret)
                "mMaj7" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret + 4, eFret)
                "add9" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret + 2, eFret)
                "6" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret, eFret + 2)
                "m6" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret, eFret + 2)
                "9" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret + 3, eFret + 3)
                "maj9" -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret + 4, eFret + 3)
                "m9" -> listOf(eFret, eFret + 2, eFret + 2, eFret, eFret + 3, eFret + 3)
                else -> listOf(eFret, eFret + 2, eFret + 2, eFret + 1, eFret, eFret)
            }
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = eFret,
                    stringFrets = eFrets,
                    fingerHints = listOf(1, 3, 4, 2, 1, 1),
                    barreFret = eFret,
                    positionLabel = "Barrè Tasto $eFret · corda 6"
                )
            )
        }

        // 3. Barre with the root on the 5th string, alternate voicing
        val cFret = (shift - 0 + 12) % 12
        if (isStandardTuning && cFret in 1..12 && chordId == "maj") {
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = cFret,
                    stringFrets = listOf(-1, cFret + 3, cFret + 2, cFret, cFret + 1, cFret),
                    fingerHints = listOf(0, 4, 3, 1, 2, 1),
                    barreFret = cFret,
                    positionLabel = "Barrè Tasto $cFret · corda 5"
                )
            )
        }

        // 4. Barre with the root on the 4th string
        val dFret = (shift - 2 + 12) % 12
        if (isStandardTuning && dFret in 1..12) {
            val dFrets = when (chordId) {
                "min" -> listOf(-1, -1, dFret, dFret + 2, dFret + 3, dFret + 1)
                "dim" -> listOf(-1, -1, dFret, dFret + 1, dFret + 3, dFret + 1)
                "aug" -> listOf(-1, -1, dFret, dFret + 3, dFret + 3, dFret + 2)
                "sus2" -> listOf(-1, -1, dFret, dFret + 2, dFret + 3, dFret)
                "sus4" -> listOf(-1, -1, dFret, dFret + 2, dFret + 3, dFret + 3)
                else -> listOf(-1, -1, dFret, dFret + 2, dFret + 3, dFret + 2)
            }
            diagrams.add(
                ChordDiagram(
                    title = fullTitle,
                    baseFret = dFret,
                    stringFrets = dFrets,
                    fingerHints = listOf(0, 0, 1, 2, 4, if (isMinor) 1 else 3),
                    positionLabel = "Posizione Tasto $dFret · corda 4"
                )
            )
        }

        val requiredPitches = requiredPitches(root, typeInfo)
        val validCurated = diagrams.filter { diagram ->
            val sounded = soundedPitches(diagram.stringFrets, tuning)
            root.semitone in sounded &&
                sounded.containsAll(requiredPitches) &&
                (sounded - requiredPitches).isEmpty() &&
                isRenderable(diagram.stringFrets, diagram.baseFret)
        }
        val generated = generateDiagramsForTuning(root, typeInfo, tuning, notation, requiredPitches)

        return (validCurated + generated).distinctBy { it.positionLabel }
    }

    private fun requiredPitches(root: Pitch, typeInfo: ChordTypeInfo): Set<Int> =
        typeInfo.intervals.map { (root.semitone + it) % 12 }.toSet()

    private fun soundedPitches(frets: List<Int>, tuning: GuitarTuning): Set<Int> {
        val strings = tuning.getStringInfoList()
        return frets.mapIndexedNotNull { index, fret ->
            if (fret < 0) null else {
                val open = strings.first { it.stringNumber == 6 - index }.openPitch.semitone
                (open + fret) % 12
            }
        }.toSet()
    }

    /** ChordDiagramView only draws relative frets 1..5. */
    private fun isRenderable(frets: List<Int>, baseFret: Int): Boolean =
        frets.filter { it > 0 }.all { fret ->
            val relativeFret = if (baseFret > 1) fret - baseFret + 1 else fret
            relativeFret in 1..5
        }

    /**
     * Builds correct, ergonomic diagrams when the curated standard-tuning shapes cannot be
     * reused (alternate tunings, or curated shapes with wrong notes). Each diagram is anchored
     * on a root, limited to a five-fret window and checked against every chord tone.
     */
    private fun generateDiagramsForTuning(
        root: Pitch,
        typeInfo: ChordTypeInfo,
        tuning: GuitarTuning,
        notation: NoteNotation,
        requiredPitches: Set<Int>
    ): List<ChordDiagram> {
        val strings = tuning.getStringInfoList().associateBy { it.stringNumber }
        val maxFret = GuitarConstants.TOTAL_FRETS
        val generated = mutableListOf<ChordDiagram>()
        val title = "${root.getDisplayName(notation, CircleOfFifthsRepository.preferFlatForChord(root, typeInfo.intervals))} ${typeInfo.symbol}".trim()
        val minimumPlayedStrings = minOf(6, maxOf(4, requiredPitches.size))

        for (anchorString in 6 downTo 1) {
            val anchorOpen = strings.getValue(anchorString).openPitch.semitone
            for (anchorFret in 0..12) {
                if ((anchorOpen + anchorFret) % 12 != root.semitone) continue

                val windowStart = maxOf(0, anchorFret - 1)
                val windowEnd = minOf(maxFret, anchorFret + 4)
                val candidates = (6 downTo 1).map { stringNumber ->
                    val open = strings.getValue(stringNumber).openPitch.semitone
                    val matching = (windowStart..windowEnd).filter { fret ->
                        (open + fret) % 12 in requiredPitches
                    }
                    if (stringNumber == anchorString) listOf(anchorFret) else listOf(-1) + matching
                }

                val assignments = mutableListOf<List<Int>>()
                fun collect(index: Int, current: MutableList<Int>, covered: MutableSet<Int>) {
                    if (index == candidates.size) {
                        if (covered.containsAll(requiredPitches)) assignments.add(current.toList())
                        return
                    }
                    for (fret in candidates[index]) {
                        val pitch = if (fret < 0) null else {
                            (strings.getValue(6 - index).openPitch.semitone + fret) % 12
                        }
                        val added = pitch != null && covered.add(pitch)
                        current.add(fret)
                        collect(index + 1, current, covered)
                        current.removeAt(current.lastIndex)
                        if (added) covered.remove(pitch)
                    }
                }
                collect(0, mutableListOf(), mutableSetOf())

                assignments
                    .filter { it.count { fret -> fret >= 0 } >= minimumPlayedStrings }
                    .map { frets ->
                        val played = frets.filter { it >= 0 }
                        val span = (played.maxOrNull() ?: 0) - (played.minOrNull() ?: 0)
                        val score = played.size * 1000 - span * 100 - played.sum()
                        frets to score
                    }
                    .sortedByDescending { it.second }
                    .take(2)
                    .forEach { (frets, _) ->
                        val diagram = buildDiagram(frets, title, anchorString, anchorFret)
                        if (isRenderable(diagram.stringFrets, diagram.baseFret)) {
                            generated.add(diagram)
                        }
                    }
            }
        }
        return generated
    }

    private fun buildDiagram(
        frets: List<Int>,
        title: String,
        anchorString: Int,
        anchorFret: Int
    ): ChordDiagram {
        val played = frets.mapIndexedNotNull { index, fret -> if (fret >= 0) index to fret else null }
        val baseFret = (played.minOf { it.second }).coerceAtLeast(1)
        val barreFret = played.groupingBy { it.second }.eachCount()
            .filter { it.value >= 2 }.keys.minOrNull()
        var nextFinger = 2
        val fingerHints = frets.map { fret ->
            when {
                fret < 0 -> 0
                fret == barreFret -> 1
                else -> minOf(nextFinger++, 4)
            }
        }
        val positionLabel = when {
            anchorFret == 0 -> "Posizione Aperta"
            barreFret != null -> "Barrè Tasto $barreFret · corda $anchorString"
            else -> "Posizione Tasto $baseFret · corda $anchorString"
        }
        return ChordDiagram(
            title = title,
            baseFret = baseFret,
            stringFrets = frets,
            fingerHints = fingerHints,
            barreFret = barreFret,
            positionLabel = positionLabel
        )
    }

    private fun getPowerchordDiagrams(root: Pitch, tuning: GuitarTuning, notation: NoteNotation): List<ChordDiagram> {
        val rootName = root.getDisplayName(notation, CircleOfFifthsRepository.preferFlatForPitch(root))
        val fullTitle = "$rootName 5"
        val rootSemi = root.semitone
        val fifthSemi = (rootSemi + 7) % 12

        val stringInfoList = tuning.getStringInfoList()
        val diagrams = mutableListOf<ChordDiagram>()

        val stringPairs = listOf(
            Pair(6, 5),
            Pair(5, 4),
            Pair(4, 3),
            Pair(3, 2),
            Pair(2, 1)
        )

        for ((lowStrNum, highStrNum) in stringPairs) {
            val lowString = stringInfoList.firstOrNull { it.stringNumber == lowStrNum } ?: continue
            val highString = stringInfoList.firstOrNull { it.stringNumber == highStrNum } ?: continue

            for (fret in 0..15) {
                val lowPitch = (lowString.openPitch.semitone + fret) % 12
                if (lowPitch == rootSemi) {
                    for (highFret in (fret - 1).coerceAtLeast(0)..(fret + 2).coerceAtMost(22)) {
                        val highPitch = (highString.openPitch.semitone + highFret) % 12
                        if (highPitch == fifthSemi) {
                            val frets = mutableListOf(-1, -1, -1, -1, -1, -1)
                            val lowArrIdx = 6 - lowString.stringNumber
                            val highArrIdx = 6 - highString.stringNumber
                            frets[lowArrIdx] = fret
                            frets[highArrIdx] = highFret

                            if (lowStrNum > 2) {
                                val octaveString = stringInfoList.firstOrNull { it.stringNumber == lowStrNum - 1 }
                                if (octaveString != null) {
                                    val octArrIdx = 6 - octaveString.stringNumber
                                    val octFret = highFret + 2
                                    if (octFret <= 22) {
                                        val octPitch = (octaveString.openPitch.semitone + octFret) % 12
                                        if (octPitch == rootSemi) {
                                            frets[octArrIdx] = octFret
                                        }
                                    }
                                }
                            }

                            val baseFret = frets.filter { it >= 0 }.minOrNull() ?: 1
                            val label = "Powerchord (Corde ${lowString.stringNumber}-${highString.stringNumber}, Tasto $baseFret)"

                            diagrams.add(
                                ChordDiagram(
                                    title = fullTitle,
                                    baseFret = baseFret.coerceAtLeast(1),
                                    stringFrets = frets,
                                    fingerHints = frets.map { if (it > 0) 1 else 0 },
                                    positionLabel = label
                                )
                            )
                        }
                    }
                }
            }
        }

        return diagrams.distinctBy { it.stringFrets }
            .sortedWith(compareBy({
                val playedStrings = it.stringFrets.mapIndexed { idx, f -> if (f >= 0) 6 - idx else -1 }.filter { s -> s > 0 }
                -(playedStrings.maxOrNull() ?: 0)
            }, { it.baseFret }))
    }
}
