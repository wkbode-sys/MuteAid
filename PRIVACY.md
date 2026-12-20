# MuteAid Privacy Policy

**Effective date:** December 20, 2026

MuteAid ("the app") is a free, open-source Augmentative and Alternative Communication (AAC) text-to-speech app built with a strict **privacy-first, on-device** architecture.

## What Data We Collect
**None.** MuteAid collects, transmits, sells, or shares **zero personal data**.
- No user accounts or sign-ins
- No analytics, telemetry, or crash tracking
- No advertisements or third-party ad SDKs
- No cloud syncing of your typed sentences, phrases, messages, or voice clips

## On-Device Storage
The following data is stored **exclusively on your device** inside Android's private app storage:
- Your saved phrases, contextual profiles, and app preferences
- Your recent spoken history and on-device adaptive word-prediction model
- Optional real-voice clips you explicitly record via **Message Banking**
- Optional offline neural voice/ASR model files you explicitly download

You can clear learned predictions, spoken history, saved phrases, voice clips, or downloaded models at any time inside the app, or remove all data by uninstalling MuteAid.

## Optional Permissions & Why They Exist
- **Network (`INTERNET`)**: Used **only** when you explicitly tap Download inside *Offline Neural Voice Packs* to fetch open-source Sherpa-ONNX (Piper / Kokoro / Whisper / SenseVoice) models from GitHub Releases. MuteAid never uploads any user text, speech, or analytics.
- **Microphone (`RECORD_AUDIO` + foreground service notification)**: Used **only** when you explicitly tap *Start Listening Mode* or tap the mic button to record a *Message Banking* clip. Listening Mode displays a persistent Android notification while active and immediately discards raw audio from memory unless you explicitly enable Message Banking.
- **Local File Picker (`ACTION_OPEN_DOCUMENT`)**: Used **only** when you choose a local chat/email export (`.txt`, `.csv`, `.eml`, `.mbox`) or local `.onnx` voice file. MuteAid **never** uses `NotificationListenerService` or `AccessibilityService` to read other apps.
- **Camera Flash & Vibration**: Used solely for the optional Attention Alert flashlight blink and haptic cue.

## Contact
Questions or suggestions? Open an issue at [https://github.com/wkbode-sys/MuteAid](https://github.com/wkbode-sys/MuteAid).
