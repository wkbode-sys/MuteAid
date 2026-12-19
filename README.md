# MuteAid

**MuteAid** is a free, open-source, offline-capable Android Text-to-Speech (AAC) app for anyone who has lost their voice or has difficulty speaking.

No subscriptions, no time limits, no ads, no accounts, and zero data collection.

## Screenshots
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="22%" alt="Tap-to-Talk Speak Screen" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="22%" alt="Saved Phrases" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="22%" alt="Show Large Mode" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="22%" alt="Write and Draw Pad" />
</p>

## Features
- **Tap-to-Talk & Adaptive Word Predictions**: Dynamic scrollable next-word suggestions that learn your phrasing privately on your device, with optional visual cues and word dividers.
- **Situational Contexts**: 1-tap switching between *Everyday*, *Home*, *Medical*, *Food & Drink*, *Shopping*, *Urgent*, *Feelings*, and *Work*.
- **Saved Phrases & Sentence Starters**: Organize everyday phrases into categories — including incomplete starters ending in `...` (like `"I would like..."`) that drop into the composer ready to finish with predictions.
- **Attention Alert**: One-tap chime (*Gentle Chime*, *Double Bell*, or *Clear Alert*) with optional flashlight blink to get someone's attention in noisy places.
- **Show Large Mode**: Full-screen giant high-contrast display with a 180° screen flip for showing someone across a table or counter.
- **Write / Draw Pad**: Full-screen finger canvas for handwritten notes or quick sketches.
- **Recent History**: Tap any recently spoken message to repeat it immediately.
- **Full Android Voice Support & Accessibility**: Uses all voices installed on your Android device (with HD voices prioritized), speed & pitch controls, Large Print, Word Dividers, Dark/Light/System themes, Speak-as-you-type modes, and Custom Vocabulary.

## Privacy
MuteAid collects **zero** personal data. See [PRIVACY.md](PRIVACY.md).

## Building from Source
Requirements: JDK 17, Android SDK (API 35), Gradle 8.10.2.

```bash
gradle assembleDebug
```

For a signed release build, copy `keystore.properties.example` to `keystore.properties`, fill in your keystore path and passwords, and run:

```bash
gradle assembleRelease bundleRelease
```

## License
Released under the [MIT License](LICENSE).
