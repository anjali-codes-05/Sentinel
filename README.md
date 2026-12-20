# Sentinel

**Think before you trust.**

Sentinel is an offline, privacy-focused native Android application for heuristic scam-indicator analysis, passive URL inspection, on-device screenshot text extraction, and cybersecurity awareness.

## Architecture

- **UI**: Kotlin, Jetpack Compose, Material 3 (Dark, Light, and System themes)
- **State & Concurrency**: MVVM, Kotlin Coroutines, `StateFlow`
- **Persistence**: Room (local redacted scan history) + DataStore Preferences (theme and history toggle)
- **OCR**: Bundled Google ML Kit Latin Text Recognition via Android Photo Picker
- **Navigation**: Jetpack Navigation Compose (`Home`, `History`, `Learn`, `Settings`, `Results`)

```
app/src/main/java/com/alexa/sentinel/
├── core/theme/          # Material 3 palette, typography, dark/light/system themes
├── data/
│   ├── local/           # Room database, DAO, entity, JSON codec, DataStore
│   ├── ocr/             # Bundled ML Kit Latin Text Recognition wrapper
│   └── repository/      # Redacting history repository & offline education library
├── domain/
│   ├── engine/          # ScamDetectionEngine, PassiveUrlAnalyzer, SensitiveDataRedactor
│   └── model/           # Analysis, URL, education, and UI domain models
└── ui/
    ├── components/      # Reusable cards, animated risk gauge, highlighting, badges
    ├── screens/         # Home, Results, History, Learn, Settings
    └── viewmodel/       # Main, History, Learn, and Settings ViewModels
```

## Detection Methodology

Sentinel performs **100% on-device heuristic analysis** using:

1. **Text normalisation & tokenisation** (stripping zero-width characters and collapsing whitespace).
2. **Weighted phrase & regex rules** across English and common Hinglish patterns (urgency, OTP/credential requests, UPI/payment fraud, impersonation, account suspension, coercion/threats, rewards, fake jobs, delivery/refund lures, unknown APK/remote-access requests, secrecy cues).
3. **Contextual aggregation** (amplifying risk when multiple distinct indicators align, while dampening single mild keywords and standard bank disclaimer phrasing).
4. **Passive URL inspection** (extracting hostnames locally without network access; checking IP hosts, URL shorteners, insecure HTTP, `@` userinfo tricks, nested subdomains, punycode, lookalike substitutions, percent-encoding, `.apk` references, and risky TLDs).
5. **Sensitive data redaction** before persisting scan history or exporting sanitised summaries.

## Limitations

- Sentinel does **not** use a trained ML classifier, cloud API, or live threat-intelligence feed.
- Scores (`0–100`) are **relative heuristic indicators**, not verified probabilities.
- A low score **never guarantees** a message or link is safe.
- HTTPS encrypts traffic in transit but **does not prove legitimacy**.
- Sentinel never visits, resolves, downloads from, or automatically opens extracted URLs.

## Setup & Build

1. Open this folder directly in Android Studio (no nested project folder).
2. Ensure JDK 17+ and Android SDK 35 are configured.
3. Build or run tests from the terminal:

```bash
./gradlew testDebugUnitTest assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

## Privacy Guarantees

- Zero SMS, contacts, accessibility, storage, or internet permissions declared.
- No background clipboard monitoring (clipboard is read only when tapping **Paste**).
- No original screenshots retained; images are processed locally via Android Photo Picker.
- No analytics, advertising, or external data uploads.
