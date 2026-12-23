# Fretboard Studio

An Android app for studying music theory on the guitar fretboard — scales, modes, pentatonics, triads and chords, visualised directly on the neck, with a built-in metronome.

Everything runs locally on the device: no account, no personal data collected, and no dangerous Android permissions. Study features work offline; the optional Pro purchase is handled by Google Play. See [PRIVACY.md](PRIVACY.md).

## Features

- **Fretboard visualiser** — scales, modes, pentatonics, triads and chords shown on the neck, with root highlighting and note labels
- **Chord tools** — chord dictionary and diagrams, with presets you can create, edit and save on the device
- **Metronome** — adjustable BPM, time signature and accent, with synthesised clicks
- **Customisation** — themes, tuning, left-handed orientation, note naming and interface language (English by default)
- **Offline and private** — study data stays in the app's private storage; nothing is sent anywhere (the optional Pro purchase is handled by Google Play)

## Free and Pro

One app, one **one-time non-consumable** in-app purchase (`pro_unlock`), no subscription and no second paid download. The price is always read from Play Billing (`ProductDetails`); at launch the Play Console product must be configured at **3,99 €** (plus local prices). The price is never hardcoded in the app.

| Area | Free | Pro |
| --- | --- | --- |
| Scales | Major, natural minor, major/minor pentatonic, blues | All other scales and modes |
| Triad qualities | Major, minor (with inversions) | Diminished, augmented, sus4, sus2 |
| Chord dictionary | Triads and powerchords: `maj`, `min`, `dim`, `aug`, `sus2`, `sus4`, `power` | Seventh and extended chord types |
| Tunings | Standard, Drop D, half-step down | The remaining 11 tunings |
| Themes | Default | Neon, Playful, Vibrant |
| User presets | Up to 3; existing ones stay visible and usable | Unlimited |

Circle of fifths, metronome, language, notation and left-handed mode always stay free. Pro items remain visible with a `PRO` badge; tapping a locked item opens a single paywall and does not change the selection. A saved Pro tuning/theme falls back to Standard/Default without deleting the saved preference, and returns when Pro is restored.

Users who installed before the release cutoff receive Pro automatically. The cutoff constant `LEGACY_PRO_CUTOFF_EPOCH_MILLIS` is deliberately provisional (`0`) and **must be set before publishing**; the flag is stored once and never revoked.

## Tech

- Kotlin and Jetpack Compose (Material 3)
- Single-module Android app (`:app`), `minSdk 24`
- Google Play Billing 9.2.1 (no KTX, no analytics, no ads, no backend)
- Unit tests cover music theory, the circle of fifths (flat/sharp spelling), the chord dictionary, presets, settings, the metronome and the full Free/Pro gate

## Building

Requires JDK 17 and the Android SDK.

```bash
./gradlew :app:testDebugUnitTest              # unit tests
./gradlew :app:compileDebugAndroidTestKotlin  # instrumented-test compilation
./gradlew :app:assembleDebug                  # debug APK
./gradlew :app:assembleRelease                # minified release APK (local signing only)
```

Before release: set the grandfathering cutoff, create/activate `pro_unlock` in Play Console at 3,99 €, add license testers, and verify purchase/pending/refund/restore on real devices. See the final report for the full manual checklist.

## Privacy

Fretboard Studio collects no personal data and requests no dangerous Android permissions; the only normal permission is the one required by Google Play Billing. Full details in [PRIVACY.md](PRIVACY.md).
