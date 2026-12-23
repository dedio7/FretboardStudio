package com.dedio.fretboardstudio.model

import com.dedio.fretboardstudio.billing.BillingMessage

enum class UiLanguage(val displayName: String) {
    ITALIAN("Italiano"),
    ENGLISH("English")
}

class UiStrings(private val language: UiLanguage) {
    val settings get() = if (language == UiLanguage.ITALIAN) "Impostazioni" else "Settings"
    val guitar get() = if (language == UiLanguage.ITALIAN) "CHITARRA" else "GUITAR"
    val boxes get() = if (language == UiLanguage.ITALIAN) "BOX PENTATONICI" else "PENTATONIC BOXES"
    val scalePosition get() = if (language == UiLanguage.ITALIAN) "POSIZIONE SCALA" else "SCALE POSITION"
    val all get() = if (language == UiLanguage.ITALIAN) "Tutte" else "All"
    val display get() = if (language == UiLanguage.ITALIAN) "VISUALIZZAZIONE" else "DISPLAY"
    val clean get() = if (language == UiLanguage.ITALIAN) "Pulito" else "Clean"
    val notes get() = if (language == UiLanguage.ITALIAN) "Note" else "Notes"
    val intervals get() = if (language == UiLanguage.ITALIAN) "Intervalli" else "Intervals"
    val fretboardNotes get() = if (language == UiLanguage.ITALIAN) "NOTE DEL MANICO" else "FRETBOARD NOTES"
    val showTuningNotes get() = if (language == UiLanguage.ITALIAN) "Mostra tutte le note" else "Show all notes"
    val targetNotes get() = if (language == UiLanguage.ITALIAN) "NOTE TARGET" else "TARGET NOTES"
    val rootNote get() = if (language == UiLanguage.ITALIAN) "TONICA" else "ROOT NOTE"
    val visualTheme get() = if (language == UiLanguage.ITALIAN) "TEMA VISIVO" else "VISUAL THEME"
    val appLanguage get() = if (language == UiLanguage.ITALIAN) "LINGUA DELL’APP" else "APP LANGUAGE"
    val leftHanded get() = if (language == UiLanguage.ITALIAN) "MANCINO" else "LEFT-HANDED"
    val leftHandedDescription get() =
        if (language == UiLanguage.ITALIAN) "Inverti l’ordine delle corde sul manico" else "Reverse the string order on the fretboard"
    val noteNotation get() = if (language == UiLanguage.ITALIAN) "NOMENCLATURA DELLE NOTE" else "NOTE NAMING"
    val italianNotation get() = if (language == UiLanguage.ITALIAN) "Italiana / Latina (DO, RE, MI...)" else "Italian / Latin (DO, RE, MI...)"
    val englishNotation get() = if (language == UiLanguage.ITALIAN) "Anglosassone (C, D, E...)" else "English (C, D, E...)"
    val close get() = if (language == UiLanguage.ITALIAN) "Chiudi" else "Close"
    val circleOfFifths get() = if (language == UiLanguage.ITALIAN) "Circolo delle quinti" else "Circle of fifths"
    val circleOfFifthsDescription get() =
        if (language == UiLanguage.ITALIAN) {
            "Tocca una tonalità: la scelta si applica subito. Chiudi quando hai finito."
        } else {
            "Tap a key: the selection applies immediately. Close when you are done."
        }
    val circleDone get() = if (language == UiLanguage.ITALIAN) "Fatto" else "Done"
    val circleMajor get() = if (language == UiLanguage.ITALIAN) "Maggiore" else "Major"
    val circleMinor get() = if (language == UiLanguage.ITALIAN) "Minore" else "Minor"
    val circleMajorHint get() = if (language == UiLanguage.ITALIAN) "Maggiore (esterno)" else "Major (outer)"
    val circleMinorHint get() = if (language == UiLanguage.ITALIAN) "Minore (interno)" else "Minor (inner)"
    val circleDualSignature get() = if (language == UiLanguage.ITALIAN) "6 diesis / 6 bemolli" else "6 sharps / 6 flats"
    fun circleKeySignature(count: Int, sharp: Boolean): String = if (language == UiLanguage.ITALIAN) {
        if (count == 0) "Senza alterazioni"
        else if (sharp) "$count diesis" else if (count == 1) "1 bemolle" else "$count bemolli"
    } else {
        if (count == 0) "No accidentals"
        else "$count ${if (sharp) "sharp" else "flat"}${if (count == 1) "" else "s"}"
    }
    val tuning get() = if (language == UiLanguage.ITALIAN) "ACCORDATURA" else "TUNING"
    val sequence get() = if (language == UiLanguage.ITALIAN) "SEQUENZA" else "SEQUENCE"
    val category get() = if (language == UiLanguage.ITALIAN) "CATEGORIA" else "CATEGORY"
    val chordType get() = if (language == UiLanguage.ITALIAN) "TIPO" else "TYPE"
    val inversion get() = if (language == UiLanguage.ITALIAN) "RIVOLTO" else "INVERSION"
    val fretboardStrings get() = if (language == UiLanguage.ITALIAN) "CORDE" else "STRINGS"
    val positions get() = if (language == UiLanguage.ITALIAN) "POSIZIONI" else "POSITIONS"
    val triadsTab get() = if (language == UiLanguage.ITALIAN) "TRIADI" else "TRIADS"
    val dictionaryTab get() = if (language == UiLanguage.ITALIAN) "ACCORDI" else "CHORDS"
    val allChords get() = if (language == UiLanguage.ITALIAN) "Tutti" else "All"
    val soloChord = "Solo"
    val highlightTonic get() = if (language == UiLanguage.ITALIAN) "TONICA" else "TONIC"
    val moveUp get() = if (language == UiLanguage.ITALIAN) "SU" else "UP"
    val moveDown get() = if (language == UiLanguage.ITALIAN) "GIÙ" else "DOWN"
    val addChord get() = if (language == UiLanguage.ITALIAN) "Aggiungi accordo" else "Add chord"
    val removeChord get() = if (language == UiLanguage.ITALIAN) "Rimuovi accordo" else "Remove chord"
    val expandChord get() = if (language == UiLanguage.ITALIAN) "Apri dettagli accordo" else "Expand chord details"
    val collapseChord get() = if (language == UiLanguage.ITALIAN) "Chiudi dettagli accordo" else "Collapse chord details"
    val hideChord get() = if (language == UiLanguage.ITALIAN) "Nascondi accordo" else "Hide chord"
    val showChord get() = if (language == UiLanguage.ITALIAN) "Mostra accordo" else "Show chord"
    val closeChordPanel get() = if (language == UiLanguage.ITALIAN) "Chiudi pannello accordi" else "Close chord panel"
    val openChordPanel get() = if (language == UiLanguage.ITALIAN) "Apri pannello accordi" else "Open chord panel"
    val closeScalesPanel get() = if (language == UiLanguage.ITALIAN) "Chiudi pannello scale" else "Close scales panel"
    val openScalesPanel get() = if (language == UiLanguage.ITALIAN) "Apri pannello scale" else "Open scales panel"
    val showTuningNotesDescription get() =
        if (language == UiLanguage.ITALIAN) "Mostra tutte le note dell’accordatura" else "Show all notes of the tuning"
    val metronome get() = if (language == UiLanguage.ITALIAN) "METRONOMO" else "METRONOME"
    val hideMetronome get() = if (language == UiLanguage.ITALIAN) "Nascondi metronomo" else "Hide metronome"
    val showMetronome get() = if (language == UiLanguage.ITALIAN) "Mostra metronomo" else "Show metronome"
    val playMetronome get() = if (language == UiLanguage.ITALIAN) "Avvia metronomo" else "Start metronome"
    val stopMetronome get() = if (language == UiLanguage.ITALIAN) "Ferma metronomo" else "Stop metronome"
    val tapTempo = "TAP TEMPO"
    val tapTempoDescription get() =
        if (language == UiLanguage.ITALIAN) "Batta almeno due volte a tempo per calcolare il BPM" else "Tap at least twice in time to calculate the BPM"
    val accent get() = if (language == UiLanguage.ITALIAN) "ACCENTO" else "ACCENT"
    val accentOff = "OFF"
    val accentOffDescription get() =
        if (language == UiLanguage.ITALIAN) "Disattiva accento" else "Disable accent"
    fun accentBeatDescription(beat: Int) =
        if (language == UiLanguage.ITALIAN) "Accento sul battito $beat" else "Accent on beat $beat"
    val expandMetronome get() = if (language == UiLanguage.ITALIAN) "Apri controlli metronomo" else "Expand metronome controls"
    val collapseMetronome get() = if (language == UiLanguage.ITALIAN) "Chiudi controlli metronomo" else "Collapse metronome controls"
    val decreaseBpm get() = if (language == UiLanguage.ITALIAN) "Diminuisci BPM" else "Decrease BPM"
    val increaseBpm get() = if (language == UiLanguage.ITALIAN) "Aumenta BPM" else "Increase BPM"

    fun scaleTitle(scale: ScaleType) =
        if (language == UiLanguage.ITALIAN) scale.title else scale.englishTitle

    fun scaleCategory(category: String) =
        if (language == UiLanguage.ITALIAN) {
            when (category) {
                "Major & Minor" -> "Maggiori e minori"
                "Pentatonic & Blues" -> "Pentatoniche e blues"
                "Modes" -> "Modi"
                "Other Scales" -> "Altre scale"
                else -> category
            }
        } else category

    fun triadTypeName(type: TriadType) = if (language == UiLanguage.ITALIAN) type.title else type.englishTitle

    fun triadInversionName(inversion: TriadInversion) =
        if (language == UiLanguage.ITALIAN) inversion.title else inversion.englishTitle

    val savePreset get() = if (language == UiLanguage.ITALIAN) "Salva preset" else "Save Preset"
    val updatePreset get() = if (language == UiLanguage.ITALIAN) "Aggiorna con sequenza corrente" else "Update with current sequence"
    val presets get() = if (language == UiLanguage.ITALIAN) "PRESET" else "Presets"
    val rename get() = if (language == UiLanguage.ITALIAN) "Rinomina" else "Rename"
    val delete get() = if (language == UiLanguage.ITALIAN) "Elimina" else "Delete"
    val loadPreset get() = if (language == UiLanguage.ITALIAN) "Carica preset" else "Load preset"
    val presetActions get() = if (language == UiLanguage.ITALIAN) "Azioni preset" else "Preset actions"
    val cancel get() = if (language == UiLanguage.ITALIAN) "Annulla" else "Cancel"
    val renamePreset get() = if (language == UiLanguage.ITALIAN) "Rinomina preset" else "Rename preset"
    val presetName get() = if (language == UiLanguage.ITALIAN) "Nome del preset" else "Preset name"
    val noPresets get() = if (language == UiLanguage.ITALIAN) "Nessun preset salvato" else "No saved presets"
    val deletePresetTitle get() = if (language == UiLanguage.ITALIAN) "Eliminare il preset?" else "Delete preset?"
    fun deletePresetMessage(name: String) = if (language == UiLanguage.ITALIAN)
        "«$name» verrà rimosso dal dispositivo."
        else
        "“$name” will be removed from this device."
    val movePresetUp get() = if (language == UiLanguage.ITALIAN) "Sposta preset su" else "Move preset up"
    val movePresetDown get() = if (language == UiLanguage.ITALIAN) "Sposta preset giù" else "Move preset down"
    val duplicatePreset get() = if (language == UiLanguage.ITALIAN) "Duplica preset" else "Duplicate preset"
    val restoreDefaultPresets get() = if (language == UiLanguage.ITALIAN) "Ripristina predefiniti" else "Restore defaults"
    val restoreDefaultsTitle get() = if (language == UiLanguage.ITALIAN) "Ripristinare i predefiniti?" else "Restore defaults?"
    val restoreDefaultsMessage get() = if (language == UiLanguage.ITALIAN)
        "I preset creati verranno rimossi da questo dispositivo."
        else
        "User-created presets will be removed from this device."

    fun chordCount(count: Int) =
        if (language == UiLanguage.ITALIAN) " · $count accordi" else " · $count chords"

    fun chordCategory(category: ChordCategory) = when (category) {
        ChordCategory.TRIADS -> if (language == UiLanguage.ITALIAN) "Triadi" else "Triads"
        ChordCategory.SEVENTHS -> if (language == UiLanguage.ITALIAN) "7ª" else "7ths"
        ChordCategory.EXTENDED -> if (language == UiLanguage.ITALIAN) "Estesi" else "Extended"
        ChordCategory.POWERCHORDS -> if (language == UiLanguage.ITALIAN) "Powerchords" else "Powerchords"
    }

    /** Compact, language-neutral chord symbol; the verbose name remains in the content description. */
    fun chordSymbol(type: ChordTypeInfo) = type.symbol.ifEmpty { type.id }

    fun chordTypeName(type: ChordTypeInfo) = if (language == UiLanguage.ITALIAN) type.name else chordSymbol(type)

    fun chordFormula(type: ChordTypeInfo): String {
        if (language == UiLanguage.ITALIAN) return type.description
        return type.description
            .replace("Tonica", "Root")
            .replace("3M", "3")
            .replace("3m", "♭3")
            .replace("5G", "5")
            .replace("5♭", "♭5")
            .replace("5♯", "♯5")
            .replace("7M", "7")
            .replace("7m", "♭7")
            .replace("7dim", "♭♭7")
            .replace("6M", "6")
            .replace("9M", "9")
            .replace("2M", "2")
            .replace("4G", "4")
    }

    fun themeDescription(theme: VisualTheme) =
        if (language == UiLanguage.ITALIAN) theme.description else when (theme) {
            VisualTheme.DEFAULT -> "A dark studio with cyan, warm gold, and magenta"
            VisualTheme.NEON -> "Cyberpunk contrast with violet, lime, and electric pink"
            VisualTheme.PLAYFUL -> "Cream, berry, mango, and mint with a cherrywood fretboard"
            VisualTheme.VIBRANT -> "Coral, turquoise, and yellow over midnight blue"
        }

    val proBadge get() = "PRO"
    val proSection get() = if (language == UiLanguage.ITALIAN) "Fretboard Studio Pro" else "Fretboard Studio Pro"
    val proBuy get() = if (language == UiLanguage.ITALIAN) "Acquista Pro" else "Buy Pro"
    val proRestore get() = if (language == UiLanguage.ITALIAN) "Ripristina acquisti" else "Restore purchases"
    val proBenefits get() = if (language == UiLanguage.ITALIAN) {
        "Tutte le scale e i modi · Accordi di 7ª ed estesi · Tutte le accordature · Preset illimitati · Temi aggiuntivi"
    } else {
        "All scales and modes · 7th and extended chords · All tunings · Unlimited presets · Extra themes"
    }
    val proOneTime get() = if (language == UiLanguage.ITALIAN) {
        "Pagamento unico, nessun abbonamento. Sblocco permanente su questo account Google."
    } else {
        "One-time payment, no subscription. Permanent unlock on this Google account."
    }
    val proPriceUnavailable get() = if (language == UiLanguage.ITALIAN) {
        "Prezzo non disponibile. Riprova tra poco: l’acquisto resta disabilitato finché Play non risponde."
    } else {
        "Price unavailable. Please try again shortly; buying stays disabled until Play responds."
    }
    val proPending get() = if (language == UiLanguage.ITALIAN) {
        "Pagamento in attesa: completa l’approvazione su Google Play. Il Pro si attiverà quando il pagamento sarà confermato."
    } else {
        "Payment pending: finish the approval in Google Play. Pro will unlock once the payment is confirmed."
    }
    val proStatusFree get() = if (language == UiLanguage.ITALIAN) {
        "Versione gratuita: alcune funzioni avanzate richiedono Pro."
    } else {
        "Free version: some advanced features require Pro."
    }
    val proStatusPurchased get() = if (language == UiLanguage.ITALIAN) {
        "Pro attivo. Grazie!"
    } else {
        "Pro is active. Thank you!"
    }
    val proStatusLegacy get() = if (language == UiLanguage.ITALIAN) {
        "Pro attivo: grazie per aver installato Fretboard Studio fin dall’inizio."
    } else {
        "Pro is active: thank you for installing Fretboard Studio from the beginning."
    }
    val proStatusPending get() = if (language == UiLanguage.ITALIAN) {
        "Pagamento Pro in attesa di conferma."
    } else {
        "Pro payment awaiting confirmation."
    }
    val proStatusUnknown get() = if (language == UiLanguage.ITALIAN) {
        "Verifica dello stato Pro in corso..."
    } else {
        "Checking Pro status..."
    }
    val proPresetLimit get() = if (language == UiLanguage.ITALIAN) {
        "Nella versione gratuita puoi creare fino a 3 preset personali. Quelli già salvati restano tutti disponibili."
    } else {
        "The free version lets you create up to 3 custom presets. Presets you already saved stay available."
    }
    val proLockedFeature get() = if (language == UiLanguage.ITALIAN) {
        "Questa funzione è Pro. Tocca per sbloccarla."
    } else {
        "This is a Pro feature. Tap to unlock."
    }

    fun billingMessage(message: BillingMessage): String = when (message) {
        BillingMessage.PURCHASED -> if (language == UiLanguage.ITALIAN) {
            "Acquisto completato: Pro è attivo."
        } else {
            "Purchase complete: Pro is active."
        }
        BillingMessage.PURCHASE_PENDING -> proPending
        BillingMessage.PURCHASE_CANCELLED -> if (language == UiLanguage.ITALIAN) {
            "Acquisto annullato."
        } else {
            "Purchase cancelled."
        }
        BillingMessage.ALREADY_OWNED -> if (language == UiLanguage.ITALIAN) {
            "Hai già Pro su questo account Google."
        } else {
            "You already own Pro on this Google account."
        }
        BillingMessage.RESTORE_FOUND -> if (language == UiLanguage.ITALIAN) {
            "Acquisto Pro ritrovato e ripristinato."
        } else {
            "Pro purchase found and restored."
        }
        BillingMessage.RESTORE_NOTHING -> if (language == UiLanguage.ITALIAN) {
            "Nessun acquisto Pro trovato su questo account Google."
        } else {
            "No Pro purchase found on this Google account."
        }
        BillingMessage.PRODUCT_UNAVAILABLE -> proPriceUnavailable
        BillingMessage.BILLING_UNAVAILABLE -> if (language == UiLanguage.ITALIAN) {
            "Google Play non è disponibile su questo dispositivo. Riprova più tardi."
        } else {
            "Google Play is unavailable on this device. Please try again later."
        }
        BillingMessage.NETWORK_UNAVAILABLE -> if (language == UiLanguage.ITALIAN) {
            "Rete non disponibile. Riprova quando sei online."
        } else {
            "Network unavailable. Please try again when online."
        }
        BillingMessage.PURCHASE_FAILED -> if (language == UiLanguage.ITALIAN) {
            "Acquisto non completato. Riprova tra poco."
        } else {
            "Purchase did not complete. Please try again shortly."
        }
    }
}
