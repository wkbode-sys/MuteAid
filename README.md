# MuteAid — Your voice through your device. Be heard.

**MuteAid v2.0.3** is a completely free, offline-capable, open-source Augmentative and Alternative Communication (AAC) & Text-to-Speech app (*Phone to Ear • Connected by Heart*) for **Android, iPhone, iPad, and Web** — built for anyone who has temporarily or permanently lost their voice.

No subscriptions, no time limits, no ads, no accounts, and zero data collection.

## Free on iPhone, iPad & Web (Zero App Store Fees!)
Open **[https://wkbode-sys.github.io/MuteAid/](https://wkbode-sys.github.io/MuteAid/)** directly in **Safari** on your iPhone or iPad, then tap **Share (`□↑`) → Add to Home Screen**.
- Installs with the MuteAid Phone-to-Ear Heart icon, launches full-screen without browser bars, and **works 100% offline** after the first load.
- Uses Apple's built-in high-quality iOS voices across all 12 languages, plus offline **Message Banking** (record your real voice), **Bilingual Bridge Mode**, **Show Large (180° flip)**, **Write/Draw Pad** (finger & Apple Pencil), **Attention Chime**, and local **WhatsApp/Email Phrase Harvesting**.

## Free on Android
Download the latest signed APK from [GitHub Releases](https://github.com/wkbode-sys/MuteAid/releases/latest) (includes Sherpa-ONNX offline neural voices, Opt-In Listening Mode, and flashlight/chime alerts).

## Screenshots
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="18%" alt="MuteAid Icon" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="20%" alt="Tap-to-Talk Speak Screen" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="20%" alt="Saved Phrases & Message Banking" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="20%" alt="12 Languages & Contextual Profiles" />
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

## Multilingual Overview (12 Languages Built In)
MuteAid automatically detects your Android device language on first launch and switches the interface, word predictions, starter phrases, and voice immediately:

| Language | Native Tagline & Store Metadata |
|---|---|
| 🇬🇧 **English** | *Your voice through your device. Be heard.* — [Store Listing](fastlane/metadata/android/en-US/full_description.txt) |
| 🇧🇪 **Nederlands (Dutch)** | *Jouw stem via je toestel. Word gehoord.* — [Store Listing](fastlane/metadata/android/nl-NL/full_description.txt) |
| 🇫🇷 **Français** | *Votre voix à travers votre appareil. Soyez entendu.* — [Store Listing](fastlane/metadata/android/fr-FR/full_description.txt) |
| 🇧🇷 **Português** | *Sua voz através do seu dispositivo. Seja ouvido.* — [Store Listing](fastlane/metadata/android/pt-BR/full_description.txt) |
| 🇮🇹 **Italiano** | *La tua voce attraverso il tuo dispositivo. Fatti ascoltare.* — [Store Listing](fastlane/metadata/android/it-IT/full_description.txt) |
| 🇷🇺 **Русский** | *Ваш голос через ваше устройство. Будьте услышаны.* — [Store Listing](fastlane/metadata/android/ru-RU/full_description.txt) |
| 🇦🇲 **Հայերեն (Armenian)** | *Ձեր ձայնը ձեր սարքի միջոցով։ Լսելի եղեք։* — [Store Listing](fastlane/metadata/android/hy-AM/full_description.txt) |
| 🇪🇹 **አማርኛ (Amharic)** | *ድምፅዎ በመሣሪያዎ በኩል። ይሰሙ።* — [Store Listing](fastlane/metadata/android/am/full_description.txt) |
| 🇨🇳 **中文 (Chinese)** | *通过您的设备发声，让世界听见您。* — [Store Listing](fastlane/metadata/android/zh-CN/full_description.txt) |
| 🇯🇵 **日本語 (Japanese)** | *あなたの声をデバイスから。しっかり届けよう。* — [Store Listing](fastlane/metadata/android/ja-JP/full_description.txt) |
| 🇹🇷 **Türkçe** | *Sesiniz cihazınız aracılığıyla. Duyulun.* — [Store Listing](fastlane/metadata/android/tr-TR/full_description.txt) |
| 🇮🇷 **فارسی (Persian)** | *صدای شما از طریق گوشی شما. شنیده شوید.* — [Store Listing](fastlane/metadata/android/fa-IR/full_description.txt) |

## License
MIT License — see [LICENSE](LICENSE). Privacy Policy — see [PRIVACY.md](PRIVACY.md).
