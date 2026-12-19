# Publishing Guide for MuteAid

Your **MuteAid** project (`app.muteaid.aac`, version `1.0.0`) is pre-configured for **GitHub Releases**, **F-Droid**, and the **Google Play Store**.

---

## ⚠️ Step 0: Back Up Your Release Signing Key (Important!)
Inside this project folder are two **private** files (already ignored by `.gitignore` so they will never be pushed to GitHub):
- `muteaid-release.jks` — your private release signing key
- `keystore.properties` — the passwords for that key

**Copy both files to a safe backup** (like an encrypted drive or password manager). Google Play requires every future update of MuteAid to be signed with this exact same key (or enrolled in Play App Signing).

---

## 1. Publish on GitHub (Free, Today)
1. Create a new public repository on GitHub named **`MuteAid`** (leave it empty — no README/license, since this folder already has them).
2. Push this project folder to GitHub:
   ```bash
   git init
   git add .
   git commit -m "Initial release of MuteAid v1.0.0"
   git branch -M main
   git remote add origin https://github.com/<YOUR-USERNAME>/MuteAid.git
   git push -u origin main
   ```
   *(Double-check `git status` before pushing: `muteaid-release.jks` and `keystore.properties` must NOT appear!)*
3. Create a Release:
   - Go to **Releases → Draft a new release** → tag `v1.0.0`, title `MuteAid v1.0.0`.
   - Drag and drop **`MuteAid-v1.0.0.apk`** onto the release assets and click **Publish release**.
4. Enable **GitHub Pages** for your free Privacy Policy URL (needed for Google Play):
   - In GitHub repo **Settings → Pages → Source**: select `Deploy from a branch`, branch `main`, folder `/docs` → **Save**.
   - Your Privacy Policy URL will be live at:
     `https://<YOUR-USERNAME>.github.io/MuteAid/privacy-policy.html`

---

## 2. Submit to F-Droid (Free Open-Source Store)
MuteAid is already F-Droid ready:
- Open-source **MIT License** (`LICENSE`)
- Zero proprietary SDKs or trackers
- Google Play's proprietary `DEPENDENCY_INFO_BLOCK` is disabled in `app/build.gradle.kts`
- Store title, descriptions, and changelog are already placed in `fastlane/metadata/android/en-US/`

To submit:
1. Make sure you have published at least one git tag (`v1.0.0`) on GitHub.
2. Open a Request for Packaging issue at:
   https://gitlab.com/fdroid/rfp/-/issues/new
3. Link your GitHub repository (`https://github.com/<YOUR-USERNAME>/MuteAid`), mention `app.muteaid.aac`, license `MIT`, and note that Fastlane metadata is included.

---

## 3. Publish on Google Play Store ($25 One-Time Fee)
1. Sign up at https://play.google.com/console ($25 one-time registration fee).
2. Click **Create app**:
   - **App name:** `MuteAid`
   - **Default language:** English (United States)
   - **App or game:** App
   - **Free or paid:** Free
3. Complete the **App content** checklist:
   - **Privacy Policy URL:** Paste your GitHub Pages URL (`https://<YOUR-USERNAME>.github.io/MuteAid/privacy-policy.html`).
   - **Ads:** No, my app does not contain ads.
   - **Data Safety:** Select **No** ("Does your app collect or share any of the required user data types?").
   - **App access:** All functionality is available without special access.
   - **Target audience:** Teens & Adults (e.g., 13+ or 18+; selecting 13+ avoids extra children's-family policy reviews while staying accessible to teens and adults).
4. Copy your store listing text from:
   - `fastlane/metadata/android/en-US/short_description.txt`
   - `fastlane/metadata/android/en-US/full_description.txt`
   - Take 2–4 screenshots directly from your Pixel 8 Pro (Tap-to-Talk screen, Saved Phrases, Show Large, Draw Pad) and upload them along with a 512×512 PNG app icon and 1024×500 feature graphic.
5. Upload **`MuteAid-v1.0.0.aab`** under **Testing → Closed testing** (Google Play requires new personal accounts to run a 14-day closed test with at least 12 opted-in testers before promoting to **Production**).
