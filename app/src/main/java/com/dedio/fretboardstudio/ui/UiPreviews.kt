package com.dedio.fretboardstudio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.dedio.fretboardstudio.audio.MetronomeViewModel
import com.dedio.fretboardstudio.model.NoteNotation
import com.dedio.fretboardstudio.model.Pitch
import com.dedio.fretboardstudio.model.ScaleType
import com.dedio.fretboardstudio.model.UiLanguage
import com.dedio.fretboardstudio.model.VisualTheme
import com.dedio.fretboardstudio.theme.TriadGuitarTheme
import com.dedio.fretboardstudio.ui.components.CircleOfFifthsDialog
import com.dedio.fretboardstudio.ui.components.SettingsDialog
import com.dedio.fretboardstudio.ui.main.ChordToolsPanel
import com.dedio.fretboardstudio.ui.main.MetronomeBar

@Preview(name = "Pannello accordi", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ChordToolsPanelPreview() {
    val viewModel = remember { TriadViewModel() }
    val state by viewModel.uiState.collectAsState()
    TriadGuitarTheme {
        Surface {
            ChordToolsPanel(state = state, viewModel = viewModel)
        }
    }
}

@Preview(name = "Metronomo", showBackground = true, widthDp = 360, heightDp = 200)
@Composable
private fun MetronomeBarPreview() {
    val metronomeViewModel = remember { MetronomeViewModel() }
    TriadGuitarTheme {
        Surface {
            MetronomeBar(viewModel = metronomeViewModel, language = UiLanguage.ITALIAN, modifier = Modifier)
        }
    }
}

@Preview(name = "Impostazioni", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun SettingsDialogPreview() {
    TriadGuitarTheme {
        SettingsDialog(
            currentNotation = NoteNotation.ITALIAN,
            currentLanguage = UiLanguage.ITALIAN,
            currentTheme = VisualTheme.DEFAULT,
            currentLeftHanded = false,
            onNotationChange = {},
            onLanguageChange = {},
            onThemeChange = {},
            onLeftHandedChange = {},
            onSupportClick = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Circolo - maggiore", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CircleOfFifthsMajorPreview() {
    TriadGuitarTheme {
        CircleOfFifthsDialog(
            notation = NoteNotation.ENGLISH,
            language = UiLanguage.ENGLISH,
            selectedRoot = Pitch(7),
            selectedScale = ScaleType.MAJOR,
            onKeySelected = { _, _ -> },
            onDismiss = {},
        )
    }
}

@Preview(name = "Circolo - minore", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CircleOfFifthsMinorPreview() {
    TriadGuitarTheme {
        CircleOfFifthsDialog(
            notation = NoteNotation.ITALIAN,
            language = UiLanguage.ITALIAN,
            selectedRoot = Pitch(4),
            selectedScale = ScaleType.MINOR_NATURAL,
            onKeySelected = { _, _ -> },
            onDismiss = {},
        )
    }
}
