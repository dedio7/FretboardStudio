package com.dedio.fretboardstudio

import com.dedio.fretboardstudio.billing.EntitlementRepository
import com.dedio.fretboardstudio.billing.EntitlementSnapshot
import com.dedio.fretboardstudio.billing.InMemoryEntitlementStorage
import com.dedio.fretboardstudio.billing.LEGACY_PRO_CUTOFF_EPOCH_MILLIS
import com.dedio.fretboardstudio.billing.LegacyInstallProvider
import com.dedio.fretboardstudio.billing.ProAccess
import com.dedio.fretboardstudio.billing.ProServices
import com.dedio.fretboardstudio.model.ChordCategory
import com.dedio.fretboardstudio.model.ChordDictionaryRepository
import com.dedio.fretboardstudio.model.ChordPreset
import com.dedio.fretboardstudio.model.ChordSlot
import com.dedio.fretboardstudio.model.DotLabelMode
import com.dedio.fretboardstudio.model.FeatureGate
import com.dedio.fretboardstudio.model.GuitarTuning
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.PresetRepository
import com.dedio.fretboardstudio.model.ScaleType
import com.dedio.fretboardstudio.model.TriadType
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.VisualTheme
import com.dedio.fretboardstudio.settings.AppSettings
import com.dedio.fretboardstudio.settings.SettingsRepository
import com.dedio.fretboardstudio.ui.TriadViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FeatureGateTest {

    @Test
    fun everyScaleMatchesTheFreeProMatrix() {
        val expectedFree = setOf(
            ScaleType.MAJOR,
            ScaleType.MINOR_NATURAL,
            ScaleType.MAJOR_PENTATONIC,
            ScaleType.MINOR_PENTATONIC,
            ScaleType.BLUES,
        )
        ScaleType.entries.forEach { scale ->
            assertEquals(scale.name, scale !in expectedFree, FeatureGate.isPro(scale))
        }
    }

    @Test
    fun everyTriadTuningThemeAndChordTypeMatchesTheMatrix() {
        val expectedFreeTriads = setOf(TriadType.MAJOR, TriadType.MINOR)
        TriadType.entries.forEach {
            assertEquals(it.name, it !in expectedFreeTriads, FeatureGate.isPro(it))
        }

        val expectedFreeTunings = setOf(
            GuitarTuning.STANDARD,
            GuitarTuning.DROP_D,
            GuitarTuning.HALF_STEP_DOWN,
        )
        GuitarTuning.entries.forEach {
            assertEquals(it.name, it !in expectedFreeTunings, FeatureGate.isPro(it))
        }

        VisualTheme.entries.forEach {
            assertEquals(it.name, it != VisualTheme.DEFAULT, FeatureGate.isPro(it))
        }

        val expectedFreeCategories = setOf(ChordCategory.TRIADS, ChordCategory.POWERCHORDS)
        ChordCategory.entries.forEach {
            assertEquals(it.name, it !in expectedFreeCategories, FeatureGate.isPro(it))
        }

        val expectedFreeChordIds = setOf("maj", "min", "dim", "aug", "sus2", "sus4", "power")
        ChordDictionaryRepository.ALL_TYPES.forEach {
            assertEquals(it.id, it.id !in expectedFreeChordIds, FeatureGate.isPro(it))
        }
    }

    @Test
    fun presetLimitOnlyBlocksCreationAndNeverRemovesExistingPresets() {
        val presets = listOf(
            ChordPreset(id = "preset-1", name = "1", slots = listOf(ChordSlot())),
            ChordPreset(id = "preset-2", name = "2", slots = listOf(ChordSlot())),
            ChordPreset(id = "preset-3", name = "3", slots = listOf(ChordSlot())),
            ChordPreset(id = "user-1", name = "a", slots = listOf(ChordSlot())),
            ChordPreset(id = "user-2", name = "b", slots = listOf(ChordSlot())),
        )
        assertEquals(2, FeatureGate.countUserPresets(presets))
        assertTrue(FeatureGate.canCreatePreset(2, hasPro = false))
        assertFalse(FeatureGate.canCreatePreset(3, hasPro = false))
        assertTrue(FeatureGate.canCreatePreset(5, hasPro = true))
        assertEquals(5, presets.size) // gate is read-only
    }
}

class EntitlementTest {

    private fun repository(
        snapshot: EntitlementSnapshot = EntitlementSnapshot(),
        firstInstallTime: Long? = null,
    ): Pair<EntitlementRepository, InMemoryEntitlementStorage> {
        val storage = InMemoryEntitlementStorage(snapshot)
        return EntitlementRepository(storage, LegacyInstallProvider { firstInstallTime }) to storage
    }

    @Test
    fun statusIsUnknownUntilItIsInitialized() {
        val (repo, _) = repository()
        assertEquals(ProAccess.UNKNOWN, repo.status.value.access)
    }

    @Test
    fun purchasedUnlocksAndPendingNeverUnlocks() {
        val (repo, _) = repository()
        repo.initialize()
        assertEquals(ProAccess.FREE, repo.status.value.access)

        repo.markPending()
        assertEquals(ProAccess.PURCHASE_PENDING, repo.status.value.access)
        assertFalse(repo.status.value.isPro)

        repo.markPurchased("token-1")
        assertEquals(ProAccess.PRO_PURCHASED, repo.status.value.access)
        assertTrue(repo.status.value.isPro)
    }

    @Test
    fun refundOrRevocationTurnsPurchasedProOffButLegacyNeverExpires() {
        val (purchased, _) = repository()
        purchased.initialize()
        purchased.markPurchased("token-1")
        purchased.clearPurchased()
        assertEquals(ProAccess.FREE, purchased.status.value.access)

        val (legacy, _) = repository(EntitlementSnapshot(legacyGranted = true))
        legacy.initialize()
        legacy.markPurchased("token-2")
        legacy.clearPurchased()
        assertEquals(ProAccess.PRO_LEGACY, legacy.status.value.access)
        assertTrue(legacy.status.value.isPro)
    }

    @Test
    fun cachedProIsVisibleBeforePlayIsQueried() {
        val (repo, _) = repository(EntitlementSnapshot(purchased = true))
        assertEquals(ProAccess.PRO_PURCHASED, repo.status.value.access)
        repo.initialize()
        assertTrue(repo.status.value.isPro)
    }

    @Test
    fun acknowledgeIsRecordedOnlyOnce() {
        val (repo, storage) = repository()
        repo.initialize()
        assertTrue(repo.recordAcknowledgement("token-1"))
        val savesAfterFirst = storage.saveCount
        assertFalse(repo.recordAcknowledgement("token-1"))
        assertEquals(savesAfterFirst, storage.saveCount)
        assertTrue(repo.isAcknowledgementRecorded("token-1"))
    }
}

class GrandfatheringTest {

    private fun newRepository(
        storage: InMemoryEntitlementStorage = InMemoryEntitlementStorage(),
        firstInstallTime: Long?,
    ): EntitlementRepository = EntitlementRepository(
        storage,
        LegacyInstallProvider { firstInstallTime },
    )

    @Test
    fun installBeforeCutoffGetsLegacyPro() {
        val repo = newRepository(firstInstallTime = LEGACY_PRO_CUTOFF_EPOCH_MILLIS - 1)
        repo.initialize()
        assertEquals(ProAccess.PRO_LEGACY, repo.status.value.access)
        assertTrue(repo.currentSnapshot.legacyGranted)
    }

    @Test
    fun installAfterCutoffStaysFree() {
        val repo = newRepository(firstInstallTime = LEGACY_PRO_CUTOFF_EPOCH_MILLIS + 1)
        repo.initialize()
        assertEquals(ProAccess.FREE, repo.status.value.access)
        assertFalse(repo.currentSnapshot.legacyGranted)
    }

    @Test
    fun existingFlagSurvivesAnAppUpdateAndLaterCutoffChanges() {
        val storage = InMemoryEntitlementStorage()
        val firstLaunch = newRepository(
            storage = storage,
            firstInstallTime = LEGACY_PRO_CUTOFF_EPOCH_MILLIS - 1,
        )
        firstLaunch.initialize()

        val afterUpdate = newRepository(
            storage = storage,
            firstInstallTime = LEGACY_PRO_CUTOFF_EPOCH_MILLIS + 1,
        )
        afterUpdate.initialize()
        assertEquals(ProAccess.PRO_LEGACY, afterUpdate.status.value.access)
    }

    @Test
    fun flagAlreadyPresentIsNeverRevoked() {
        val repo = newRepository(
            storage = InMemoryEntitlementStorage(
                EntitlementSnapshot(legacyGranted = true),
            ),
            firstInstallTime = LEGACY_PRO_CUTOFF_EPOCH_MILLIS + 1,
        )
        repo.initialize()
        repo.clearPurchased()
        assertEquals(ProAccess.PRO_LEGACY, repo.status.value.access)
    }

    @Test
    fun missingFirstInstallTimeDoesNotGrantAndDoesNotCrash() {
        val repo = newRepository(firstInstallTime = null)
        repo.initialize()
        assertEquals(ProAccess.FREE, repo.status.value.access)
        assertFalse(repo.currentSnapshot.legacyGranted)
    }
}

class ProGateViewModelTest {

    @Before
    fun reset() {
        SettingsRepository.resetForTests()
        PresetRepository.resetForTests()
        resetEntitlement()
    }

    @After
    fun cleanup() {
        SettingsRepository.resetForTests()
        PresetRepository.resetForTests()
        resetEntitlement()
    }

    private fun resetEntitlement() {
        ProServices.resetForTests()
        ProServices.entitlement.initialize()
    }

    private fun grantPurchasedPro() {
        ProServices.resetForTests(
            storage = InMemoryEntitlementStorage(EntitlementSnapshot(purchased = true)),
        )
        ProServices.entitlement.initialize()
    }

    @Test
    fun freeUserSelectionsAreBlockedAndOpenThePaywall() = runTest {
        val viewModel = TriadViewModel()
        val slotId = viewModel.uiState.first().triadSequenceSlots.first().id

        viewModel.selectScale(ScaleType.DORIAN)
        viewModel.selectCircleKey(Pitch(2), ScaleType.LYDIAN)
        viewModel.selectTuning(GuitarTuning.DADGAD)
        viewModel.setVisualTheme(VisualTheme.NEON)
        viewModel.selectDictionaryType(
            ChordDictionaryRepository.ALL_TYPES.first { it.id == "maj9" },
        )
        viewModel.updateChordSlot(slotId) { it.copy(quality = TriadType.DIMINISHED) }

        val state = viewModel.uiState.first()
        assertTrue(state.isPaywallOpen)
        assertEquals(ScaleType.MAJOR, state.selectedScale)
        assertEquals(GuitarTuning.STANDARD, state.selectedTuning)
        assertEquals(VisualTheme.DEFAULT, state.visualTheme)
        assertEquals("maj", state.selectedDictionaryType.id)
        assertEquals(TriadType.MAJOR, state.selectedTriadType)
        assertEquals(
            TriadType.MAJOR,
            state.triadSequenceSlots.first { it.id == slotId }.quality,
        )
    }

    @Test
    fun proUserCanSelectEveryAdvancedOption() = runTest {
        grantPurchasedPro()
        val viewModel = TriadViewModel()
        val slotId = viewModel.uiState.first().triadSequenceSlots.first().id

        viewModel.selectScale(ScaleType.DORIAN)
        viewModel.selectTuning(GuitarTuning.DADGAD)
        viewModel.setVisualTheme(VisualTheme.NEON)
        viewModel.updateChordSlot(slotId) { it.copy(quality = TriadType.DIMINISHED) }

        val state = viewModel.uiState.first()
        assertFalse(state.isPaywallOpen)
        assertEquals(ScaleType.DORIAN, state.selectedScale)
        assertEquals(GuitarTuning.DADGAD, state.selectedTuning)
        assertEquals(VisualTheme.NEON, state.visualTheme)
        assertEquals(TriadType.DIMINISHED, state.selectedTriadType)
    }

    @Test
    fun savedProTuningAndThemeFallBackWithoutBeingDeleted() = runTest {
        val storage = TestSettingsStorage(
            AppSettings(
                language = UiLanguage.ITALIAN,
                notation = NoteNotation.ITALIAN,
                theme = VisualTheme.VIBRANT,
                tuning = GuitarTuning.OPEN_D,
                dotLabelMode = DotLabelMode.NOTES,
            ),
        )
        SettingsRepository.setStorageForTests(storage)

        val state = TriadViewModel().uiState.first()
        assertEquals(GuitarTuning.STANDARD, state.selectedTuning)
        assertEquals(VisualTheme.DEFAULT, state.visualTheme)
        assertEquals(GuitarTuning.OPEN_D, SettingsRepository.current().tuning)
        assertEquals(VisualTheme.VIBRANT, SettingsRepository.current().theme)
    }

    @Test
    fun fourthUserPresetOpensPaywallAndKeepsAllExistingPresets() = runTest {
        repeat(3) { index ->
            PresetRepository.savePreset(
                ChordPreset(
                    id = "user-$index",
                    name = "custom-$index",
                    slots = listOf(ChordSlot()),
                ),
            )
        }
        val viewModel = TriadViewModel()
        val before = viewModel.uiState.first().savedPresets

        viewModel.saveCurrentPreset()

        val after = viewModel.uiState.first()
        assertTrue(after.isPaywallOpen)
        assertEquals(before, after.savedPresets)
        assertNull(after.savedPresets.firstOrNull { it.name == "Progressione ${before.size + 1}" })
    }

    @Test
    fun refundFallsBackToFreeSelectionsAndRepurchaseRestoresSavedProChoices() = runTest {
        grantPurchasedPro()
        val storage = TestSettingsStorage(
            AppSettings(theme = VisualTheme.NEON, tuning = GuitarTuning.DADGAD),
        )
        SettingsRepository.setStorageForTests(storage)
        val viewModel = TriadViewModel()
        viewModel.setVisualTheme(VisualTheme.NEON)
        viewModel.selectTuning(GuitarTuning.DADGAD)
        assertTrue(viewModel.uiState.first().proStatus.isPro)

        ProServices.resetForTests()
        ProServices.entitlement.initialize()
        viewModel.setProStatus(ProServices.entitlement.status.value)
        var state = viewModel.uiState.first()
        assertEquals(VisualTheme.DEFAULT, state.visualTheme)
        assertEquals(GuitarTuning.STANDARD, state.selectedTuning)
        assertEquals(VisualTheme.NEON, SettingsRepository.current().theme)
        assertEquals(GuitarTuning.DADGAD, SettingsRepository.current().tuning)

        grantPurchasedPro()
        viewModel.setProStatus(ProServices.entitlement.status.value)
        state = viewModel.uiState.first()
        assertEquals(VisualTheme.NEON, state.visualTheme)
        assertEquals(GuitarTuning.DADGAD, state.selectedTuning)
    }
}
