package com.dedio.fretboardstudio.settings

import android.content.Context
import androidx.core.content.edit
import com.dedio.fretboardstudio.audio.MetronomeMeter
import com.dedio.fretboardstudio.audio.MetronomeUiState
import com.dedio.fretboardstudio.model.DotLabelMode
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.VisualTheme

/** User preferences that survive an app restart. Transient state stays in the ViewModels. */
data class AppSettings(
    val language: UiLanguage = DEFAULT_LANGUAGE,
    val notation: NoteNotation = NoteNotation.ENGLISH,
    val theme: VisualTheme = VisualTheme.DEFAULT,
    val tuning: GuitarTuning = GuitarTuning.STANDARD,
    val dotLabelMode: DotLabelMode = DotLabelMode.NOTES,
    val showTuningNotes: Boolean = false,
    val highlightTonic: Boolean = false,
    val isLeftHanded: Boolean = false,
    val metronomeBpm: Int = MetronomeUiState.DEFAULT_BPM,
    val metronomeMeter: MetronomeMeter = MetronomeMeter.FOUR_FOUR,
    /** Zero-based accent, or null when the accent is off. */
    val metronomeAccentBeat: Int? = 0,
    val metronomeVisible: Boolean = true,
    val metronomeExpanded: Boolean = false,
) {
    companion object {
        /** Fresh installs start in English; users can switch to Italian in Settings. */
        val DEFAULT_LANGUAGE: UiLanguage = UiLanguage.ENGLISH
    }

    /** Guards against corrupt or outdated stored values before they reach the UI. */
    fun normalized(): AppSettings = copy(
        metronomeBpm = metronomeBpm.coerceIn(MetronomeUiState.MIN_BPM, MetronomeUiState.MAX_BPM),
        metronomeAccentBeat = metronomeAccentBeat?.coerceIn(0, metronomeMeter.beatsPerBar - 1),
    )
}

/** Small abstraction so local unit tests can exercise persistence without an Android context. */
interface SettingsStorage {
    fun read(): AppSettings
    fun write(settings: AppSettings)
}

private class InMemorySettingsStorage : SettingsStorage {
    private var settings = AppSettings()
    override fun read(): AppSettings = settings
    override fun write(settings: AppSettings) {
        this.settings = settings.normalized()
    }
}

private class SharedPreferencesSettingsStorage(context: Context) : SettingsStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): AppSettings = AppSettings(
        language = getEnum(KEY_LANGUAGE, AppSettings.DEFAULT_LANGUAGE),
        notation = getEnum(KEY_NOTATION, NoteNotation.ENGLISH),
        theme = getEnum(KEY_THEME, VisualTheme.DEFAULT),
        tuning = getEnum(KEY_TUNING, GuitarTuning.STANDARD),
        dotLabelMode = getEnum(KEY_DOT_LABEL_MODE, DotLabelMode.NOTES),
        showTuningNotes = prefs.getBoolean(KEY_SHOW_TUNING_NOTES, false),
        highlightTonic = prefs.getBoolean(KEY_HIGHLIGHT_TONIC, false),
        isLeftHanded = prefs.getBoolean(KEY_LEFT_HANDED, false),
        metronomeBpm = prefs.getInt(KEY_METRONOME_BPM, MetronomeUiState.DEFAULT_BPM),
        metronomeMeter = getEnum(KEY_METRONOME_METER, MetronomeMeter.FOUR_FOUR),
        metronomeAccentBeat = prefs.getInt(KEY_METRONOME_ACCENT, 0).let { if (it < 0) null else it },
        metronomeVisible = prefs.getBoolean(KEY_METRONOME_VISIBLE, true),
        metronomeExpanded = prefs.getBoolean(KEY_METRONOME_EXPANDED, false),
    ).normalized()

    override fun write(settings: AppSettings) {
        val value = settings.normalized()
        // commit() guarantees the write reaches disk before the caller can force-stop the app.
        prefs.edit(commit = true) {
            putString(KEY_LANGUAGE, value.language.name)
            putString(KEY_NOTATION, value.notation.name)
            putString(KEY_THEME, value.theme.name)
            putString(KEY_TUNING, value.tuning.name)
            putString(KEY_DOT_LABEL_MODE, value.dotLabelMode.name)
            putBoolean(KEY_SHOW_TUNING_NOTES, value.showTuningNotes)
            putBoolean(KEY_HIGHLIGHT_TONIC, value.highlightTonic)
            putBoolean(KEY_LEFT_HANDED, value.isLeftHanded)
            putInt(KEY_METRONOME_BPM, value.metronomeBpm)
            putString(KEY_METRONOME_METER, value.metronomeMeter.name)
            putInt(KEY_METRONOME_ACCENT, value.metronomeAccentBeat ?: -1)
            putBoolean(KEY_METRONOME_VISIBLE, value.metronomeVisible)
            putBoolean(KEY_METRONOME_EXPANDED, value.metronomeExpanded)
        }
    }

    private inline fun <reified T : Enum<T>> getEnum(key: String, default: T): T =
        prefs.getString(key, default.name)?.let { stored ->
            runCatching { enumValueOf<T>(stored) }.getOrNull()
        } ?: default

    private companion object {
        const val PREFS_NAME = "fretboard_settings_prefs"
        const val KEY_LANGUAGE = "key_language"
        const val KEY_NOTATION = "key_notation"
        const val KEY_THEME = "key_theme"
        const val KEY_TUNING = "key_tuning"
        const val KEY_DOT_LABEL_MODE = "key_dot_label_mode"
        const val KEY_SHOW_TUNING_NOTES = "key_show_tuning_notes"
        const val KEY_HIGHLIGHT_TONIC = "key_highlight_tonic"
        const val KEY_LEFT_HANDED = "key_left_handed"
        const val KEY_METRONOME_BPM = "key_metronome_bpm"
        const val KEY_METRONOME_METER = "key_metronome_meter"
        const val KEY_METRONOME_ACCENT = "key_metronome_accent"
        const val KEY_METRONOME_VISIBLE = "key_metronome_visible"
        const val KEY_METRONOME_EXPANDED = "key_metronome_expanded"
    }
}

object SettingsRepository {
    private var storage: SettingsStorage = InMemorySettingsStorage()

    fun init(context: Context) {
        storage = SharedPreferencesSettingsStorage(context)
    }

    fun current(): AppSettings = storage.read().normalized()

    fun update(transform: (AppSettings) -> AppSettings) {
        storage.write(transform(current()).normalized())
    }

    /** Test-only hook: keeps preferences deterministic without an Android runtime. */
    internal fun setStorageForTests(storage: SettingsStorage) {
        this.storage = storage
    }

    fun resetForTests() {
        storage = InMemorySettingsStorage()
    }
}
