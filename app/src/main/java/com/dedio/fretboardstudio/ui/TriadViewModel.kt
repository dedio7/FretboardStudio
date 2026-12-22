package com.dedio.fretboardstudio.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedio.fretboardstudio.billing.BillingMessage
import com.dedio.fretboardstudio.billing.BillingController
import com.dedio.fretboardstudio.billing.ProProductInfo
import com.dedio.fretboardstudio.billing.ProServices
import com.dedio.fretboardstudio.billing.ProStatus
import com.dedio.fretboardstudio.model.ChordDictionaryRepository
import com.dedio.fretboardstudio.model.ChordPreset
import com.dedio.fretboardstudio.model.ChordSlot
import com.dedio.fretboardstudio.model.PresetRepository
import com.dedio.fretboardstudio.model.ChordTypeInfo
import com.dedio.fretboardstudio.model.DotLabelMode
import com.dedio.fretboardstudio.model.FretNote
import com.dedio.fretboardstudio.model.FeatureGate
import com.dedio.fretboardstudio.model.GuitarConstants
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.ScaleType
import com.dedio.fretboardstudio.model.TriadCalculator
import com.dedio.fretboardstudio.model.TriadInversion
import com.dedio.fretboardstudio.model.TriadSequenceAggregator
import com.dedio.fretboardstudio.model.TriadType
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.VisualTheme
import com.dedio.fretboardstudio.settings.AppSettings
import com.dedio.fretboardstudio.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VisualizerMode { SCALES, TRIADS, DICTIONARY }

private const val DEFAULT_SLOT_ID = "triad-slot-1"

data class TriadUiState(
    val visualizerMode: VisualizerMode = VisualizerMode.SCALES,
    val selectedTriadType: TriadType = TriadType.MAJOR,
    val selectedInversion: TriadInversion = TriadInversion.ALL,
    val selectedDictionaryRoot: Pitch = Pitch(0),
    val selectedDictionaryType: ChordTypeInfo = ChordDictionaryRepository.ALL_TYPES.first(),
    val selectedDictionaryPosition: Int = 0,
    val selectedRoot: Pitch = Pitch(0),
    val selectedScale: ScaleType = ScaleType.MAJOR,
    val selectedPositions: Set<Int> = emptySet(),
    val selectedTargetDegrees: Set<Int> = emptySet(),
    val selectedTuning: GuitarTuning = GuitarTuning.STANDARD,
    val selectedBaseString: Int = 5,
    val notation: NoteNotation = NoteNotation.ENGLISH,
    val language: UiLanguage = UiLanguage.ENGLISH,
    val dotLabelMode: DotLabelMode = DotLabelMode.NOTES,
    val showTuningNotes: Boolean = false,
    val isLeftHanded: Boolean = false,
    val visualTheme: VisualTheme = VisualTheme.DEFAULT,
    val allFretNotes: List<FretNote> = emptyList(),
    val isSettingsDialogOpen: Boolean = false,
    val isCircleOfFifthsOpen: Boolean = false,
    val lastTappedNote: FretNote? = null,
    val triadSequenceSlots: List<ChordSlot> = listOf(
        ChordSlot(
            id = DEFAULT_SLOT_ID,
            slotIndex = 0,
            root = Pitch(0),
            quality = TriadType.MAJOR,
            inversion = TriadInversion.ALL,
            baseString = 5,
        ),
    ),
    /** The chord currently being edited; also the one shown in the header and on the neck. */
    val selectedSlotId: String = DEFAULT_SLOT_ID,
    /** Which slot card is expanded, or null when the triad editor is collapsed. */
    val expandedSlotId: String? = DEFAULT_SLOT_ID,
    /** Show only the selected chord so a voicing can be studied in isolation. */
    val isolateSelectedSlot: Boolean = false,
    /** Draw a dedicated indicator on root/tonic notes. */
    val highlightTonic: Boolean = false,
    val isPresetsExpanded: Boolean = false,
    val editingPresetId: String? = null,
    val renameInputText: String = "",
    val pendingDeletePresetId: String? = null,
    val pendingRestoreDefaults: Boolean = false,
    val savedPresets: List<ChordPreset> = PresetRepository.getPresets(),
    val proStatus: ProStatus = ProStatus(),
    val proProductInfo: ProProductInfo = ProProductInfo(),
    val isPaywallOpen: Boolean = false,
    val billingMessage: BillingMessage? = null,
) {
    companion object {
        /** Builds the workspace from preferences while keeping selections transient. */
        fun fromSettings(settings: AppSettings, hasPro: Boolean = false) = TriadUiState(
            selectedTuning = FeatureGate.effectiveTuning(settings.tuning, hasPro),
            notation = settings.notation,
            language = settings.language,
            dotLabelMode = settings.dotLabelMode,
            showTuningNotes = settings.showTuningNotes,
            highlightTonic = settings.highlightTonic,
            isLeftHanded = settings.isLeftHanded,
            visualTheme = FeatureGate.effectiveTheme(settings.theme, hasPro),
        )
    }
}

val TriadUiState.isPro: Boolean get() = proStatus.isPro

/** Chords that actually contribute markers to the fretboard. */
val TriadUiState.visibleChordSlots: List<ChordSlot>
    get() = triadSequenceSlots.filter { it.isVisible }

/** The chord the header should describe: the selected visible one, or the first visible one. */
val TriadUiState.selectedChordSlot: ChordSlot?
    get() = triadSequenceSlots.firstOrNull { slot -> (slot.id == selectedSlotId) && slot.isVisible }
        ?: visibleChordSlots.firstOrNull()
        ?: triadSequenceSlots.firstOrNull { it.id == selectedSlotId }

class TriadViewModel(
    private val settingsRepository: SettingsRepository = SettingsRepository,
) : ViewModel() {
    private val billing: BillingController get() = ProServices.billing
    private val _uiState = MutableStateFlow(
        TriadUiState.fromSettings(
            settingsRepository.current(),
            hasPro = ProServices.entitlement.status.value.isPro,
        ).copy(
            // Same values the collectors below will emit: no post-construction state jump.
            proStatus = ProServices.entitlement.status.value,
            proProductInfo = billing.productInfo.value,
        )
    )
    val uiState: StateFlow<TriadUiState> = _uiState.asStateFlow()

    init {
        setProStatus(ProServices.entitlement.status.value)
        viewModelScope.launch {
            ProServices.entitlement.status.collect { status -> setProStatus(status) }
        }
        viewModelScope.launch {
            billing.productInfo.collect { info ->
                _uiState.update { it.copy(proProductInfo = info) }
            }
        }
        viewModelScope.launch {
            billing.messages.collect { message ->
                _uiState.update { it.copy(billingMessage = message) }
            }
        }
        recalculate()
    }

    /** Applies a refund/restore without deleting the saved Pro tuning/theme preference. */
    fun setProStatus(status: ProStatus) {
        val hadPro = _uiState.value.isPro
        val hasPro = status.isPro
        _uiState.update { current ->
            val saved = settingsRepository.current()
            var tuning = current.selectedTuning
            var theme = current.visualTheme
            var scale = current.selectedScale
            var triadType = current.selectedTriadType
            var dictionaryType = current.selectedDictionaryType
            var dictionaryPosition = current.selectedDictionaryPosition
            var slots = current.triadSequenceSlots

            if (!hasPro) {
                tuning = FeatureGate.effectiveTuning(tuning, false)
                theme = FeatureGate.effectiveTheme(theme, false)
                scale = FeatureGate.effectiveScale(scale, false)
                triadType = FeatureGate.effectiveTriad(triadType, false)
                dictionaryType = FeatureGate.effectiveChordType(dictionaryType, false)
                dictionaryPosition = 0
                slots = slots.map { slot ->
                    slot.copy(quality = FeatureGate.effectiveTriad(slot.quality, false))
                }
            } else if (!hadPro) {
                // Restored/refunded-then-repurchased users get their saved Pro choices back.
                tuning = FeatureGate.effectiveTuning(saved.tuning, true)
                theme = FeatureGate.effectiveTheme(saved.theme, true)
            }

            current.copy(
                proStatus = status,
                selectedTuning = tuning,
                visualTheme = theme,
                selectedScale = scale,
                selectedTargetDegrees = current.selectedTargetDegrees
                    .intersect((1..scale.degreeLabels.size).toSet()),
                selectedTriadType = triadType,
                selectedDictionaryType = dictionaryType,
                selectedDictionaryPosition = dictionaryPosition,
                triadSequenceSlots = slots,
            )
        }
        recalculate()
    }

    /** Keeps the root grid, type/inversion selectors and header in step with a slot. */
    private fun TriadUiState.syncedTo(slot: ChordSlot?) = copy(
        selectedRoot = slot?.root ?: selectedRoot,
        selectedTriadType = slot?.quality ?: selectedTriadType,
        selectedInversion = slot?.inversion ?: selectedInversion,
        selectedBaseString = slot?.baseString ?: selectedBaseString
    )

    private fun recalculate() {
        _uiState.update { current ->
            val notes = if (current.visualizerMode == VisualizerMode.TRIADS) {
                TriadSequenceAggregator.aggregate(
                    slots = current.triadSequenceSlots,
                    tuning = current.selectedTuning,
                    maxFret = GuitarConstants.TOTAL_FRETS,
                    notation = current.notation,
                    language = current.language,
                    isolatedSlotId = if (current.isolateSelectedSlot) current.selectedSlotId else null,
                    selectedSlotId = current.selectedSlotId
                )
            } else {
                TriadCalculator.calculateAllFretNotes(
                    rootPitch = current.selectedRoot,
                    triadType = current.selectedTriadType,
                    scaleType = current.selectedScale,
                    tuning = current.selectedTuning,
                    selectedBaseString = current.selectedBaseString,
                    maxFret = GuitarConstants.TOTAL_FRETS
                )
            }
            current.copy(allFretNotes = notes)
        }
    }

    fun setVisualizerMode(mode: VisualizerMode) {
        _uiState.update { current ->
            if (mode == VisualizerMode.TRIADS) {
                current.syncedTo(current.selectedChordSlot).copy(
                    visualizerMode = mode,
                    lastTappedNote = null
                )
            } else {
                current.copy(visualizerMode = mode, lastTappedNote = null)
            }
        }
        recalculate()
    }

    /** Applies a change to the chord the user is currently editing, not always slot 0. */
    private fun TriadUiState.updateSelectedSlot(transform: (ChordSlot) -> ChordSlot): List<ChordSlot> =
        triadSequenceSlots.map { if (it.id == selectedSlotId) transform(it) else it }

    fun selectDictionaryRoot(pitch: Pitch) {
        _uiState.update {
            it.copy(
                visualizerMode = VisualizerMode.DICTIONARY,
                selectedDictionaryRoot = pitch,
                selectedDictionaryPosition = 0
            )
        }
    }

    fun selectDictionaryType(type: ChordTypeInfo) {
        if (!_uiState.value.isPro && FeatureGate.isPro(type)) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update {
            it.copy(
                visualizerMode = VisualizerMode.DICTIONARY,
                selectedDictionaryType = type,
                selectedDictionaryPosition = 0
            )
        }
    }

    fun selectDictionaryPosition(position: Int) {
        if (position < 0) return
        _uiState.update { it.copy(visualizerMode = VisualizerMode.DICTIONARY, selectedDictionaryPosition = position) }
    }

    fun selectRoot(pitch: Pitch) {
        _uiState.update { current ->
            val slots = if (current.visualizerMode == VisualizerMode.TRIADS) {
                current.updateSelectedSlot { it.copy(root = pitch) }
            } else {
                current.triadSequenceSlots
            }
            current.copy(selectedRoot = pitch, triadSequenceSlots = slots)
        }
        recalculate()
    }

    fun selectScale(scale: ScaleType) {
        if (!_uiState.value.isPro && FeatureGate.isPro(scale)) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update { current ->
            current.copy(
                selectedScale = scale,
                selectedTargetDegrees = current.selectedTargetDegrees.intersect(
                    (1..scale.degreeLabels.size).toSet()
                )
            )
        }
        recalculate()
    }

    /** Applies a circle-of-fifths key to whichever music view is currently active. */
    fun selectCircleKey(pitch: Pitch, scale: ScaleType) {
        if (!_uiState.value.isPro && FeatureGate.isPro(scale)) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update { current ->
            val slots = if (current.visualizerMode == VisualizerMode.TRIADS) {
                current.updateSelectedSlot { it.copy(root = pitch) }
            } else {
                current.triadSequenceSlots
            }
            val isDictionary = current.visualizerMode == VisualizerMode.DICTIONARY
            current.copy(
                selectedRoot = pitch,
                selectedScale = scale,
                selectedTargetDegrees = current.selectedTargetDegrees.intersect(
                    (1..scale.degreeLabels.size).toSet()
                ),
                selectedDictionaryRoot = if (isDictionary) pitch else current.selectedDictionaryRoot,
                selectedDictionaryPosition = if (isDictionary) 0 else current.selectedDictionaryPosition,
                triadSequenceSlots = slots,
            )
        }
        recalculate()
    }

    fun togglePosition(position: Int) {
        if (position !in 1..5) return
        _uiState.update { current ->
            val nextPositions = if (position in current.selectedPositions) {
                current.selectedPositions - position
            } else {
                current.selectedPositions + position
            }
            current.copy(selectedPositions = nextPositions)
        }
    }

    fun clearPositionSelection() {
        _uiState.update { it.copy(selectedPositions = emptySet()) }
    }

    fun toggleTargetDegree(degree: Int) {
        if (degree !in 1.._uiState.value.selectedScale.degreeLabels.size) return
        _uiState.update { current ->
            val next = if (degree in current.selectedTargetDegrees) {
                current.selectedTargetDegrees - degree
            } else {
                current.selectedTargetDegrees + degree
            }
            current.copy(selectedTargetDegrees = next)
        }
    }

    private fun savePreference(transform: (AppSettings) -> AppSettings) =
        settingsRepository.update(transform)

    fun selectTuning(tuning: GuitarTuning) {
        if (!_uiState.value.isPro && FeatureGate.isPro(tuning)) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update { it.copy(selectedTuning = tuning) }
        savePreference { it.copy(tuning = tuning) }
        recalculate()
    }

    fun setDotLabelMode(mode: DotLabelMode) {
        _uiState.update { it.copy(dotLabelMode = mode) }
        savePreference { it.copy(dotLabelMode = mode) }
    }

    fun setShowTuningNotes(show: Boolean) {
        _uiState.update { it.copy(showTuningNotes = show) }
        savePreference { it.copy(showTuningNotes = show) }
    }

    fun setNotation(notation: NoteNotation) {
        _uiState.update { it.copy(notation = notation) }
        savePreference { it.copy(notation = notation) }
        recalculate()
    }

    fun setLanguage(language: UiLanguage) {
        _uiState.update { it.copy(language = language) }
        savePreference { it.copy(language = language) }
        recalculate()
    }

    fun setVisualTheme(theme: VisualTheme) {
        if (!_uiState.value.isPro && FeatureGate.isPro(theme)) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update { it.copy(visualTheme = theme) }
        savePreference { it.copy(theme = theme) }
    }

    fun setLeftHanded(leftHanded: Boolean) {
        _uiState.update { it.copy(isLeftHanded = leftHanded) }
        savePreference { it.copy(isLeftHanded = leftHanded) }
    }

    fun onFretNoteTapped(note: FretNote) {
        _uiState.update { it.copy(lastTappedNote = note) }
    }

    fun openSettingsDialog(open: Boolean) {
        _uiState.update { it.copy(isSettingsDialogOpen = open) }
    }

    fun openCircleOfFifthsDialog(open: Boolean) {
        _uiState.update { it.copy(isCircleOfFifthsOpen = open) }
    }

    fun openPaywallDialog(open: Boolean) {
        _uiState.update { it.copy(isPaywallOpen = open) }
        if (open) billing.refreshPurchases()
    }

    fun purchasePro(activity: Activity) {
        billing.purchase(activity)
    }

    fun restorePurchases() {
        billing.restorePurchases()
    }

    fun dismissBillingMessage() {
        _uiState.update { it.copy(billingMessage = null) }
    }

    // Triad Sequence Management Methods (max 5 slots)
    /** Makes a slot the active chord and instantly syncs the header, root grid and fretboard to it. */
    fun selectSlot(id: String) {
        _uiState.update { current ->
            val slot = current.triadSequenceSlots.firstOrNull { it.id == id } ?: return@update current
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                selectedSlotId = id,
                expandedSlotId = id,
                lastTappedNote = null
            ).syncedTo(slot)
        }
        recalculate()
    }

    /** Collapses the open triad card without losing the current chord selection. */
    fun toggleSlotExpanded(id: String) {
        if (_uiState.value.expandedSlotId == id) {
            _uiState.update { it.copy(expandedSlotId = null) }
        } else {
            selectSlot(id)
        }
    }

    fun setSlotIsolation(isolated: Boolean) {
        _uiState.update { current ->
            if (!isolated) {
                current.copy(isolateSelectedSlot = false, lastTappedNote = null)
            } else {
                // Solo on a hidden chord would draw an empty neck. Move to a visible chord first.
                val selected = current.triadSequenceSlots.firstOrNull { it.id == current.selectedSlotId }
                if (selected != null && !selected.isVisible) {
                    val replacement = current.visibleChordSlots.firstOrNull()
                    if (replacement == null) {
                        current.copy(isolateSelectedSlot = false, lastTappedNote = null)
                    } else {
                        current.copy(
                            isolateSelectedSlot = true,
                            selectedSlotId = replacement.id,
                            expandedSlotId = replacement.id,
                            lastTappedNote = null
                        ).syncedTo(replacement)
                    }
                } else {
                    current.copy(isolateSelectedSlot = true, lastTappedNote = null)
                }
            }
        }
        recalculate()
    }

    fun setHighlightTonic(highlight: Boolean) {
        _uiState.update { it.copy(highlightTonic = highlight) }
        savePreference { it.copy(highlightTonic = highlight) }
    }

    fun addChordSlot() {
        _uiState.update { current ->
            if (current.triadSequenceSlots.size >= 5) return@update current
            val source = current.selectedChordSlot
            val newSlot = ChordSlot(
                slotIndex = current.triadSequenceSlots.size,
                root = source?.root ?: current.selectedRoot,
                quality = source?.quality ?: current.selectedTriadType,
                inversion = source?.inversion ?: current.selectedInversion,
                baseString = source?.baseString ?: current.selectedBaseString,
                isVisible = true
            )
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                triadSequenceSlots = current.triadSequenceSlots + newSlot,
                selectedSlotId = newSlot.id,
                expandedSlotId = newSlot.id,
                lastTappedNote = null
            ).syncedTo(newSlot)
        }
        recalculate()
    }

    fun removeChordSlot(id: String) {
        _uiState.update { current ->
            if (current.triadSequenceSlots.size <= 1) return@update current
            val removedIndex = current.triadSequenceSlots.indexOfFirst { it.id == id }
            val updated = current.triadSequenceSlots.filter { it.id != id }.mapIndexed { idx, slot ->
                slot.copy(slotIndex = idx)
            }
            val neighbour = updated.getOrNull(removedIndex.coerceIn(0, updated.lastIndex)) ?: updated.first()
            val nextSelected = when {
                current.selectedSlotId != id -> updated.firstOrNull { it.id == current.selectedSlotId }
                current.isolateSelectedSlot && !neighbour.isVisible -> current.visibleChordSlots.firstOrNull()
                    ?: updated.firstOrNull { it.isVisible }
                else -> neighbour
            } ?: updated.first()
            val nextExpandedId = if (current.expandedSlotId == id) nextSelected.id else current.expandedSlotId
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                triadSequenceSlots = updated,
                selectedSlotId = nextSelected.id,
                expandedSlotId = nextExpandedId,
                lastTappedNote = null
            ).syncedTo(nextSelected)
        }
        recalculate()
    }

    fun updateChordSlot(id: String, updateFn: (ChordSlot) -> ChordSlot) {
        val before = _uiState.value.triadSequenceSlots.firstOrNull { it.id == id }
        val proposed = before?.let(updateFn)
        if (!_uiState.value.isPro && before != null && proposed != null &&
            proposed.quality != before.quality && FeatureGate.isPro(proposed.quality)
        ) {
            openPaywallDialog(open = true)
            return
        }
        _uiState.update { current ->
            val updated = current.triadSequenceSlots.map { slot ->
                if (slot.id == id) updateFn(slot) else slot
            }
            val selected = updated.firstOrNull { it.id == id }
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                triadSequenceSlots = updated,
                selectedSlotId = id,
                expandedSlotId = id,
                lastTappedNote = null
            ).syncedTo(selected)
        }
        recalculate()
    }

    /** Visibility change: keeps the current mode and selection whenever that selection is still drawable. */
    fun toggleSlotVisibility(id: String) {
        _uiState.update { current ->
            val updated = current.triadSequenceSlots.map { slot ->
                if (slot.id == id) slot.copy(isVisible = !slot.isVisible) else slot
            }
            val selectedIsHidden = updated.firstOrNull { it.id == current.selectedSlotId }?.isVisible == false
            // Only a selected chord in Solo mode needs a visible replacement to avoid an empty neck.
            val replacement = if (selectedIsHidden && current.isolateSelectedSlot) {
                updated.firstOrNull { it.isVisible }
            } else {
                null
            }
            current.copy(
                triadSequenceSlots = updated,
                selectedSlotId = replacement?.id ?: current.selectedSlotId,
                expandedSlotId = if (current.expandedSlotId == current.selectedSlotId) {
                    replacement?.id ?: current.expandedSlotId
                } else {
                    current.expandedSlotId
                },
                isolateSelectedSlot = if (selectedIsHidden) replacement != null else current.isolateSelectedSlot,
                lastTappedNote = null
            ).syncedTo(replacement)
        }
        recalculate()
    }

    fun moveSlot(index: Int, direction: Int) {
        _uiState.update { current ->
            val list = current.triadSequenceSlots.toMutableList()
            val targetIndex = index + direction
            if (index !in list.indices || targetIndex !in list.indices) {
                return@update current
            }
            val item = list.removeAt(index)
            list.add(targetIndex, item)
            val reindexed = list.mapIndexed { idx, slot -> slot.copy(slotIndex = idx) }
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                triadSequenceSlots = reindexed,
                lastTappedNote = null
            )
        }
        recalculate()
    }

    private fun canCreatePreset(): Boolean {
        val userCount = FeatureGate.countUserPresets(_uiState.value.savedPresets)
        val allowed = FeatureGate.canCreatePreset(userCount, _uiState.value.isPro)
        if (!allowed) openPaywallDialog(open = true)
        return allowed
    }

    fun saveCurrentPreset(name: String = "Progressione ${_uiState.value.savedPresets.size + 1}") {
        if (!canCreatePreset()) return
        val newPreset = ChordPreset(
            name = name,
            slots = _uiState.value.triadSequenceSlots.mapIndexed { idx, slot ->
                slot.copy(id = java.util.UUID.randomUUID().toString(), slotIndex = idx)
            }
        )
        PresetRepository.savePreset(newPreset)
        _uiState.update { current ->
            current.copy(savedPresets = PresetRepository.getPresets())
        }
        recalculate()
    }

    fun loadPreset(preset: ChordPreset) {
        _uiState.update { current ->
            val loadedSlots = preset.slots.mapIndexed { idx, slot ->
                slot.copy(id = java.util.UUID.randomUUID().toString(), slotIndex = idx)
            }
            current.copy(
                visualizerMode = VisualizerMode.TRIADS,
                triadSequenceSlots = loadedSlots,
                selectedSlotId = loadedSlots.firstOrNull()?.id ?: DEFAULT_SLOT_ID,
                expandedSlotId = loadedSlots.firstOrNull()?.id,
                lastTappedNote = null
            ).syncedTo(loadedSlots.firstOrNull())
        }
        recalculate()
    }

    fun startRenamingPreset(presetId: String, currentName: String) {
        _uiState.update { it.copy(editingPresetId = presetId, renameInputText = currentName) }
    }

    fun updateRenameInput(text: String) {
        _uiState.update { it.copy(renameInputText = text) }
    }

    fun finishRenamingPreset() {
        val editingId = _uiState.value.editingPresetId ?: return
        val newName = _uiState.value.renameInputText.trim()
        if (newName.isNotEmpty()) {
            PresetRepository.renamePreset(editingId, newName)
            _uiState.update { current ->
                current.copy(
                    savedPresets = PresetRepository.getPresets(),
                    editingPresetId = null,
                    renameInputText = ""
                )
            }
        } else {
            cancelRenamingPreset()
        }
    }

    fun cancelRenamingPreset() {
        _uiState.update { it.copy(editingPresetId = null, renameInputText = "") }
    }

    fun togglePresetsExpanded() {
        _uiState.update { it.copy(isPresetsExpanded = !it.isPresetsExpanded) }
    }

    fun updatePresetWithCurrentSequence(presetId: String) {
        val currentSlots = _uiState.value.triadSequenceSlots.mapIndexed { idx, slot ->
            slot.copy(id = java.util.UUID.randomUUID().toString(), slotIndex = idx)
        }
        PresetRepository.updatePreset(presetId, currentSlots)
        _uiState.update { current ->
            current.copy(savedPresets = PresetRepository.getPresets())
        }
    }

    fun requestDeletePreset(presetId: String) {
        _uiState.update { it.copy(pendingDeletePresetId = presetId) }
    }

    fun cancelDeletePreset() {
        _uiState.update { it.copy(pendingDeletePresetId = null) }
    }

    fun confirmDeletePreset() {
        val presetId = _uiState.value.pendingDeletePresetId ?: return
        PresetRepository.deletePreset(presetId)
        _uiState.update { current ->
            current.copy(savedPresets = PresetRepository.getPresets(), pendingDeletePresetId = null)
        }
    }

    fun movePreset(presetId: String, offset: Int) {
        if (PresetRepository.movePreset(presetId, offset)) {
            _uiState.update { it.copy(savedPresets = PresetRepository.getPresets()) }
        }
    }

    fun duplicatePreset(presetId: String) {
        if (!canCreatePreset()) return
        val source = _uiState.value.savedPresets.firstOrNull { it.id == presetId } ?: return
        val suffix = if (_uiState.value.language == UiLanguage.ITALIAN) " (copia)" else " (copy)"
        PresetRepository.duplicatePreset(presetId, source.name + suffix)
        _uiState.update { it.copy(savedPresets = PresetRepository.getPresets()) }
    }

    fun requestRestoreDefaults() {
        _uiState.update { it.copy(pendingRestoreDefaults = true) }
    }

    fun cancelRestoreDefaults() {
        _uiState.update { it.copy(pendingRestoreDefaults = false) }
    }

    fun confirmRestoreDefaults() {
        restoreDefaultPresets()
        _uiState.update { it.copy(pendingRestoreDefaults = false) }
    }

    fun restoreDefaultPresets() {
        PresetRepository.restoreDefaults()
        _uiState.update { it.copy(savedPresets = PresetRepository.getPresets()) }
    }
}
