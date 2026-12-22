package com.dedio.fretboardstudio.model

/**
 * Single source of truth for the Free/Pro boundary.
 *
 * The UI never decides whether something is Pro: it asks this gate (through the ViewModel)
 * so the matrix cannot drift between selectors. Free sets are explicit on purpose: adding a
 * new enum value defaults to Pro until it is deliberately added to one of these sets.
 */
object FeatureGate {

    val FREE_SCALES = setOf(
        ScaleType.MAJOR,
        ScaleType.MINOR_NATURAL,
        ScaleType.MAJOR_PENTATONIC,
        ScaleType.MINOR_PENTATONIC,
        ScaleType.BLUES,
    )

    val FREE_TRIADS = setOf(TriadType.MAJOR, TriadType.MINOR)

    val FREE_TUNINGS = setOf(
        GuitarTuning.STANDARD,
        GuitarTuning.DROP_D,
        GuitarTuning.HALF_STEP_DOWN,
    )

    val FREE_CHORD_CATEGORIES = setOf(ChordCategory.TRIADS, ChordCategory.POWERCHORDS)

    val FREE_CHORD_TYPE_IDS = setOf("maj", "min", "dim", "aug", "sus2", "sus4", "power")

    val FREE_THEMES = setOf(VisualTheme.DEFAULT)

    /** Only these three are factory presets; everything else was created by the user. */
    val FACTORY_PRESET_IDS = setOf("preset-1", "preset-2", "preset-3")

    const val FREE_USER_PRESET_LIMIT = 3

    fun isPro(scale: ScaleType): Boolean = scale !in FREE_SCALES

    fun isPro(triad: TriadType): Boolean = triad !in FREE_TRIADS

    fun isPro(tuning: GuitarTuning): Boolean = tuning !in FREE_TUNINGS

    fun isPro(theme: VisualTheme): Boolean = theme !in FREE_THEMES

    fun isPro(category: ChordCategory): Boolean = category !in FREE_CHORD_CATEGORIES

    fun isPro(type: ChordTypeInfo): Boolean = type.id !in FREE_CHORD_TYPE_IDS

    fun countUserPresets(presets: List<ChordPreset>): Int =
        presets.count { it.id !in FACTORY_PRESET_IDS }

    /**
     * Existing presets are never removed: only *creating* a new one past the limit needs Pro.
     * Duplication also counts as creation; moving/renaming/updating does not.
     */
    fun canCreatePreset(userPresetCount: Int, hasPro: Boolean): Boolean =
        hasPro || userPresetCount < FREE_USER_PRESET_LIMIT

    /** Safe display values after a refund/revocation; the saved preference is left untouched. */
    fun effectiveScale(scale: ScaleType, hasPro: Boolean): ScaleType =
        if (hasPro || !isPro(scale)) scale else ScaleType.MAJOR

    fun effectiveTriad(triad: TriadType, hasPro: Boolean): TriadType =
        if (hasPro || !isPro(triad)) triad else TriadType.MAJOR

    fun effectiveTuning(tuning: GuitarTuning, hasPro: Boolean): GuitarTuning =
        if (hasPro || !isPro(tuning)) tuning else GuitarTuning.STANDARD

    fun effectiveTheme(theme: VisualTheme, hasPro: Boolean): VisualTheme =
        if (hasPro || !isPro(theme)) theme else VisualTheme.DEFAULT

    fun effectiveChordType(type: ChordTypeInfo, hasPro: Boolean): ChordTypeInfo =
        if (hasPro || !isPro(type)) type else ChordDictionaryRepository.ALL_TYPES.first { !isPro(it) }
}
