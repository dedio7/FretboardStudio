package com.dedio.fretboardstudio.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.dedio.fretboardstudio.model.UiLanguage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.fretboardstudio.model.ChordCategory
import com.dedio.fretboardstudio.model.ChordDictionaryRepository
import com.dedio.fretboardstudio.model.CircleOfFifthsRepository
import com.dedio.fretboardstudio.model.DotLabelMode
import com.dedio.fretboardstudio.model.FeatureGate
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.TriadInversion
import com.dedio.fretboardstudio.model.TriadType
import com.dedio.fretboardstudio.model.UiStrings
import com.dedio.fretboardstudio.ui.TriadUiState
import com.dedio.fretboardstudio.ui.TriadViewModel
import com.dedio.fretboardstudio.ui.components.ChordDiagramView
import com.dedio.fretboardstudio.ui.components.TuningSelector

private enum class ChordToolsTab { TRIADS, DICTIONARY }

@Composable
fun ChordToolsPanel(
    state: TriadUiState,
    viewModel: TriadViewModel,
    modifier: Modifier = Modifier,
) {
    val strings = UiStrings(state.language)
    // Derived from the ViewModel so the tab cannot drift out of sync when the panel
    // is closed/reopened or the mode changes from elsewhere.
    val selectedTab = if (state.visualizerMode == com.dedio.fretboardstudio.ui.VisualizerMode.DICTIONARY) {
        ChordToolsTab.DICTIONARY
    } else {
        ChordToolsTab.TRIADS
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PanelChip(strings.triadsTab, selectedTab == ChordToolsTab.TRIADS, Modifier.weight(1f)) {
                viewModel.setVisualizerMode(com.dedio.fretboardstudio.ui.VisualizerMode.TRIADS)
            }
            PanelChip(strings.dictionaryTab, selectedTab == ChordToolsTab.DICTIONARY, Modifier.weight(1f)) {
                viewModel.setVisualizerMode(com.dedio.fretboardstudio.ui.VisualizerMode.DICTIONARY)
            }
        }

        when (selectedTab) {
            ChordToolsTab.TRIADS -> TriadControls(state, viewModel)
            ChordToolsTab.DICTIONARY -> ChordDictionaryControls(state, viewModel)
        }
    }
}

@Composable
private fun TriadControls(state: TriadUiState, viewModel: TriadViewModel) {
    val strings = UiStrings(state.language)
    val expandedSlotId = state.expandedSlotId
    val openPresetMenuId = remember { mutableStateOf<String?>(null) }
    val presetLimitReached = !state.proStatus.isPro &&
        FeatureGate.countUserPresets(state.savedPresets) >= FeatureGate.FREE_USER_PRESET_LIMIT

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PanelSection(strings.tuning)
        TuningSelector(
            selectedTuning = state.selectedTuning,
            onTuningSelected = viewModel::selectTuning,
            modifier = Modifier.fillMaxWidth(),
            isProTuning = { FeatureGate.isPro(it) },
            proBadge = strings.proBadge,
        )

        PanelSection(strings.display)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                DotLabelMode.CLEAN to strings.clean,
                DotLabelMode.NOTES to strings.notes,
                DotLabelMode.INTERVALS to strings.intervals
            ).forEach { (mode, label) ->
                PanelChip(
                    text = label,
                    selected = state.dotLabelMode == mode,
                    modifier = Modifier.weight(1f)
                ) { viewModel.setDotLabelMode(mode) }
            }
            PanelChip(
                text = strings.highlightTonic,
                selected = state.highlightTonic,
                modifier = Modifier.weight(1f)
            ) { viewModel.setHighlightTonic(!state.highlightTonic) }
        }

        // Collapsible Presets Section (placed below Display and above Sequence)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { viewModel.togglePresetsExpanded() }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelSection(strings.presets)
            Text(
                text = if (state.isPresetsExpanded) "▴" else "▾",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 4.dp)
            )
        }

        AnimatedVisibility(visible = state.isPresetsExpanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (state.savedPresets.isEmpty()) {
                    Text(
                        text = strings.noPresets,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                state.savedPresets.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.loadPreset(preset) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = preset.name,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        PanelChip(
                            text = "▶",
                            selected = false,
                            modifier = Modifier.size(36.dp).semantics {
                                contentDescription = strings.loadPreset + " " + preset.name
                            }
                        ) {
                            viewModel.loadPreset(preset)
                        }
                        Box {
                            PanelChip(
                                text = "⋮",
                                selected = openPresetMenuId.value == preset.id,
                                modifier = Modifier.size(36.dp).semantics {
                                    contentDescription = strings.presetActions + " " + preset.name
                                }
                            ) {
                                openPresetMenuId.value = preset.id
                            }
                            DropdownMenu(
                                expanded = openPresetMenuId.value == preset.id,
                                onDismissRequest = { openPresetMenuId.value = null }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.movePresetUp) },
                                    onClick = {
                                        viewModel.movePreset(preset.id, -1)
                                        openPresetMenuId.value = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.movePresetDown) },
                                    onClick = {
                                        viewModel.movePreset(preset.id, 1)
                                        openPresetMenuId.value = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (presetLimitReached) {
                                                "${strings.duplicatePreset} · ${strings.proBadge}"
                                            } else {
                                                strings.duplicatePreset
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.duplicatePreset(preset.id)
                                        openPresetMenuId.value = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.updatePreset) },
                                    onClick = {
                                        viewModel.updatePresetWithCurrentSequence(preset.id)
                                        openPresetMenuId.value = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.rename) },
                                    onClick = {
                                        viewModel.startRenamingPreset(preset.id, preset.name)
                                        openPresetMenuId.value = null
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.delete) },
                                    onClick = {
                                        viewModel.requestDeletePreset(preset.id)
                                        openPresetMenuId.value = null
                                    }
                                )
                            }
                        }
                    }
                }
                if (presetLimitReached) {
                    Text(
                        text = strings.proPresetLimit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    )
                }
                PanelChip(
                    text = "+ " + strings.savePreset,
                    selected = false,
                    modifier = Modifier.fillMaxWidth(),
                    isPro = presetLimitReached,
                    proBadge = strings.proBadge,
                ) {
                    viewModel.saveCurrentPreset()
                }
                PanelChip(
                    text = strings.restoreDefaultPresets,
                    selected = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    viewModel.requestRestoreDefaults()
                }
            }
        }

        PanelSection(strings.sequence)

        // Color legend & Add button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                state.triadSequenceSlots.forEach { slot ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(slot.color.copy(alpha = if (slot.isVisible) 1f else 0.3f))
                    )
                }
            }
            val canAdd = state.triadSequenceSlots.size < 5
            PanelChip(
                text = "+ (${state.triadSequenceSlots.size}/5)",
                selected = false,
                modifier = Modifier.semantics { contentDescription = strings.addChord }
            ) {
                if (canAdd) viewModel.addChordSlot()
            }
        }

        // Tonic now lives under "VISUALIZZAZIONE"; this row keeps only isolation.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelChip(
                text = strings.allChords,
                selected = !state.isolateSelectedSlot,
                modifier = Modifier.weight(1f)
            ) { viewModel.setSlotIsolation(false) }
            PanelChip(
                text = strings.soloChord,
                selected = state.isolateSelectedSlot,
                modifier = Modifier.weight(1f)
            ) { viewModel.setSlotIsolation(true) }
        }

        if (state.editingPresetId != null) {
            AlertDialog(
                onDismissRequest = { viewModel.cancelRenamingPreset() },
                title = { Text(strings.renamePreset) },
                text = {
                    OutlinedTextField(
                        value = state.renameInputText,
                        onValueChange = { viewModel.updateRenameInput(it) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(strings.presetName) }
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.finishRenamingPreset() }) {
                        Text(if (state.language == UiLanguage.ITALIAN) "Salva" else "Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelRenamingPreset() }) {
                        Text(strings.close)
                    }
                }
            )
        }

        state.pendingDeletePresetId?.let { pendingId ->
            val presetName = state.savedPresets.firstOrNull { it.id == pendingId }?.name.orEmpty()
            AlertDialog(
                onDismissRequest = { viewModel.cancelDeletePreset() },
                title = { Text(strings.deletePresetTitle) },
                text = { Text(strings.deletePresetMessage(presetName)) },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmDeletePreset() }) {
                        Text(strings.delete)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDeletePreset() }) {
                        Text(strings.cancel)
                    }
                }
            )
        }

        if (state.pendingRestoreDefaults) {
            AlertDialog(
                onDismissRequest = { viewModel.cancelRestoreDefaults() },
                title = { Text(strings.restoreDefaultsTitle) },
                text = { Text(strings.restoreDefaultsMessage) },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmRestoreDefaults() }) {
                        Text(strings.restoreDefaultPresets)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelRestoreDefaults() }) {
                        Text(strings.cancel)
                    }
                }
            )
        }

        // Slots list
        state.triadSequenceSlots.forEachIndexed { index, slot ->
            val isExpanded = expandedSlotId == slot.id
            val slotPreferFlat = CircleOfFifthsRepository.preferFlatForTriad(slot.root, slot.quality)
            val chordTitle = slot.displayTitle(state.notation, state.language, slotPreferFlat)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isExpanded) slot.color.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.background
                    )
                    .border(
                        width = if (isExpanded) 1.5.dp else 1.dp,
                        color = slot.color.copy(alpha = if (slot.isVisible) 0.9f else 0.3f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(slot.color.copy(alpha = if (slot.isVisible) 1f else 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text((index + 1).toString(), color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = chordTitle,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.toggleSlotExpanded(slot.id) },
                        color = if (slot.isVisible) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (index > 0) {
                        PanelChip(
                            text = "▲",
                            selected = false,
                            modifier = Modifier
                                .height(28.dp)
                                .widthIn(min = 28.dp)
                                .semantics { contentDescription = strings.moveUp }
                        ) { viewModel.moveSlot(index, -1) }
                    }
                    if (index < state.triadSequenceSlots.size - 1) {
                        PanelChip(
                            text = "▼",
                            selected = false,
                            modifier = Modifier
                                .height(28.dp)
                                .widthIn(min = 28.dp)
                                .semantics { contentDescription = strings.moveDown }
                        ) { viewModel.moveSlot(index, 1) }
                    }
                    PanelChip(
                        text = if (slot.isVisible) "ON" else "OFF",
                        selected = slot.isVisible,
                        modifier = Modifier
                            .height(28.dp)
                            .widthIn(min = 36.dp)
                            .semantics { contentDescription = if (slot.isVisible) strings.hideChord else strings.showChord }
                    ) { viewModel.toggleSlotVisibility(slot.id) }
                    if (state.triadSequenceSlots.size > 1) {
                        PanelChip(
                            text = "X",
                            selected = false,
                            modifier = Modifier
                                .height(28.dp)
                                .widthIn(min = 28.dp)
                                .semantics { contentDescription = strings.removeChord }
                        ) {
                            viewModel.removeChordSlot(slot.id)
                        }
                    }
                    Text(
                        text = if (isExpanded) "▴" else "▾",
                        color = slot.color.copy(alpha = if (slot.isVisible) 1f else 0.4f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { viewModel.toggleSlotExpanded(slot.id) }
                            .padding(horizontal = 2.dp)
                            .semantics {
                                contentDescription = if (isExpanded) strings.collapseChord else strings.expandChord
                            }
                    )
                }

                if (isExpanded) {
                    Spacer(Modifier.height(2.dp))
                    Text(strings.rootNote, color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Pitch.ALL.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { pitch ->
                                PanelChip(
                                    text = pitch.getDisplayName(state.notation, slotPreferFlat),
                                    selected = slot.root == pitch,
                                    modifier = Modifier.weight(1f)
                                ) { viewModel.updateChordSlot(slot.id) { it.copy(root = pitch) } }
                            }
                        }
                    }

                    Text(strings.chordType, color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    TriadType.entries.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { type ->
                                PanelChip(
                                    text = strings.triadTypeName(type),
                                    selected = slot.quality == type,
                                    modifier = Modifier.weight(1f),
                                    isPro = FeatureGate.isPro(type),
                                    proBadge = strings.proBadge,
                                ) { viewModel.updateChordSlot(slot.id) { it.copy(quality = type) } }
                            }
                            if (row.size < 3) repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }

                    Text(strings.inversion, color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    TriadInversion.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { inv ->
                                PanelChip(
                                    text = strings.triadInversionName(inv),
                                    selected = slot.inversion == inv,
                                    modifier = Modifier.weight(1f)
                                ) { viewModel.updateChordSlot(slot.id) { it.copy(inversion = inv) } }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    Text(strings.fretboardStrings, color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(6, 5, 4, 3).forEachIndexed { idx, baseString ->
                            PanelChip(
                                text = listOf("6–4", "5–3", "4–2", "3–1")[idx],
                                selected = slot.baseString == baseString,
                                modifier = Modifier.weight(1f)
                            ) { viewModel.updateChordSlot(slot.id) { it.copy(baseString = baseString) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChordDictionaryControls(state: TriadUiState, viewModel: TriadViewModel) {
    val root = state.selectedDictionaryRoot
    val selectedType = state.selectedDictionaryType
    val category = selectedType.category
    val types = ChordDictionaryRepository.ALL_TYPES.filter { it.category == category }
    val diagrams = remember(root, selectedType, state.notation, state.selectedTuning) {
        ChordDictionaryRepository.getDiagramsForChord(root, selectedType, state.notation, state.selectedTuning)
    }
    val strings = UiStrings(state.language)
    val preferFlat = CircleOfFifthsRepository.preferFlatForChord(root, selectedType.intervals)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        PanelSection(strings.rootNote)
        Pitch.ALL.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { pitch ->
                    PanelChip(pitch.getDisplayName(state.notation, preferFlat), root == pitch, Modifier.weight(1f)) { viewModel.selectDictionaryRoot(pitch) }
                }
            }
        }
        PanelSection(strings.tuning)
        TuningSelector(
            selectedTuning = state.selectedTuning,
            onTuningSelected = viewModel::selectTuning,
            modifier = Modifier.fillMaxWidth(),
            isProTuning = { FeatureGate.isPro(it) },
            proBadge = strings.proBadge,
        )
        PanelSection(strings.display)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                DotLabelMode.CLEAN to strings.clean,
                DotLabelMode.NOTES to strings.notes,
                DotLabelMode.INTERVALS to strings.intervals
            ).forEach { (mode, label) ->
                PanelChip(
                    text = label,
                    selected = state.dotLabelMode == mode,
                    modifier = Modifier.weight(1f)
                ) { viewModel.setDotLabelMode(mode) }
            }
        }
        PanelSection(strings.category)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            ChordCategory.entries.forEach { item ->
                PanelChip(
                    text = strings.chordCategory(item),
                    selected = category == item,
                    modifier = Modifier.weight(1f),
                    isPro = FeatureGate.isPro(item),
                    proBadge = strings.proBadge,
                ) {
                    viewModel.selectDictionaryType(ChordDictionaryRepository.ALL_TYPES.first { it.category == item })
                }
            }
        }
        PanelSection(strings.chordType)
        types.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { type ->
                    PanelChip(
                        text = strings.chordTypeName(type),
                        selected = selectedType.id == type.id,
                        modifier = Modifier.weight(1f).semantics { contentDescription = strings.chordTypeName(type) },
                        isPro = FeatureGate.isPro(type),
                        proBadge = strings.proBadge,
                    ) {
                        viewModel.selectDictionaryType(type)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        val formula = strings.chordFormula(selectedType)
        Text(
            text = "${root.getDisplayName(state.notation, preferFlat)} ${selectedType.symbol} · $formula".trim(),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.background).padding(9.dp)
        )
        PanelSection(strings.positions)
        diagrams.chunked(2).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEachIndexed { columnIndex, diagram ->
                    val positionIndex = rowIndex * 2 + columnIndex
                    PanelChip(
                        text = "${positionIndex + 1}",
                        selected = state.selectedDictionaryPosition == positionIndex,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = diagram.positionLabel }
                    ) { viewModel.selectDictionaryPosition(positionIndex) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        diagrams.getOrNull(state.selectedDictionaryPosition)?.let { selectedDiagram ->
            ChordDiagramView(diagram = selectedDiagram, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun PanelSection(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.tertiary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun PanelChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    isPro: Boolean = false,
    proBadge: String = "PRO",
    onClick: () -> Unit,
) {
    Text(
        text = if (isPro) "$text · $proBadge" else text,
        modifier = modifier.clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .2f) else MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = .72f),
        fontSize = 10.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        lineHeight = 12.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

