# Fretboard Studio

An Android app for studying music theory on the guitar fretboard — scales, modes, pentatonics, triads and chords, visualised directly on the neck, with a built-in metronome.

Everything runs locally on the device: no account, no internet connection, no Android permissions, and no personal data collected. See [PRIVACY.md](PRIVACY.md).

## Features

- **Fretboard visualiser** — scales, modes, pentatonics, triads and chords shown on the neck, with root highlighting and note labels
- **Chord tools** — chord dictionary and diagrams, with presets you can create, edit and save on the device
- **Metronome** — adjustable BPM, time signature and accent, with synthesised clicks
- **Customisation** — themes, tuning, left-handed orientation, note naming and interface language (English by default)
- **Offline and private** — presets and settings stay in the app's private storage; nothing is sent anywhere

## Tech

- Kotlin and Jetpack Compose (Material 3)
- Single-module Android app (`:app`), `minSdk 24`
- Unit tests cover music theory, the circle of fifths (flat/sharp spelling), the chord dictionary, presets, settings and the metronome

## Building

Requires JDK 17 and the Android SDK.

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleDebug       # debug APK
```

## Privacy

Fretboard Studio collects no personal data and requests no Android permissions. Full details in [PRIVACY.md](PRIVACY.md).
