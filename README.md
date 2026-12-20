# MuteAid — Speak from the heart. Be heard.

**MuteAid v2.0.0** is a completely free, offline-capable, open-source Augmentative and Alternative Communication (AAC) & Text-to-Speech Android app for anyone who has temporarily or permanently lost their voice.

No subscriptions, no time limits, no ads, no accounts, and zero data collection.

## Screenshots
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="18%" alt="MuteAid Icon" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="20%" alt="Tap-to-Talk Speak Screen" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="20%" alt="Saved Phrases" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="20%" alt="Show Large Mode" />
</p>

## What's New in v2.0.0
- **New Heart-Mouth-Soundwave-Ear Identity**: Continuous-line adaptive app icon and refreshed teal-and-navy accessible UI.
- **Offline Neural TTS (Sherpa-ONNX / Piper / Kokoro)**: Built-in **On-Device Voice Pack Downloader** (download only the offline Piper VITS or Kokoro-82M voice packs you need, or import local `.onnx` / `.tar.bz2` voices) with speed, pitch, and `[whisper]` / `[happy]` style controls, plus full Android System TTS support.
- **12 Languages & Contextual Profiles**: Built-in vocabularies, predictions, and starter phrases for **English, Dutch (Flemish & NL), French, Portuguese, Italian, Russian, Armenian, Amharic, Chinese, Japanese, Turkish, and Persian (Farsi)** — with per-profile language + voice pairing.
- **Bilingual Bridge Mode (Dual-Label Word Tiles)**: Tap confidently with your native home-language label right underneath each spoken word tile.
- **Full RTL, Bundled Noto Fonts & Phonetic Transliteration**: Right-to-left composer & Show Large support for Persian, bundled **Noto Sans Armenian, Ethiopic, and Arabic/Persian** fonts (zero blank boxes), and a live **Phonetic Transliteration Bar** for typing non-Latin scripts on a standard Latin keyboard.
- **Personal Phrase Harvesting (100% On-Device)**: Safely import local WhatsApp (`Export chat → Without media` `.txt`), email (`.eml` / `.mbox`), or `.csv` exports — or use **Share to MuteAid** — with sender filtering, privacy stripping, multilingual tokenization (including CJK & Ethiopic), and a **Review & Approve** checklist. Strictly zero `NotificationListenerService` or `AccessibilityService`.
- **Opt-In Listening Mode & Message Banking**: Prepare while you still have your voice. Capture everyday phrases locally via Sherpa-ONNX Whisper/SenseVoice (or offline Android Speech fallback) with a clear persistent notification — raw audio is discarded immediately unless you opt into **Message Banking** to save and replay clips of your **actual recorded voice** on any Saved Phrase.
- **In-App Plain-Language Glossary**: Clear, jargon-free guide to every feature inside Settings → Help.

## License
MIT License — see [LICENSE](LICENSE). Privacy Policy — see [PRIVACY.md](PRIVACY.md).
