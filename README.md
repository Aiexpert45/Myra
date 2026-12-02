# MYRA AI (Android)

MYRA AI is a native Android assistant (Kotlin, Jetpack Compose, Material 3) with a futuristic dark UI,
an animated AI orb, chat, voice conversation, tasks & reminders, user-controlled memory and chat history.

* Package: `com.myra.ai` · minSdk 26 (Android 8.0) · targetSdk 34
* No Android Studio, PC or paid software needed. GitHub Actions builds the APK for free.

## What works

| Feature | How it works |
|---|---|
| AI chat | Google Gemini (free tier where eligible) or any OpenAI-format API. Configure inside the app. |
| Voice | Android `SpeechRecognizer` (speech-to-text) and `TextToSpeech`. Hands-free voice conversation mode, stop-speaking button, language choice. |
| Female voice | MYRA picks a voice labelled "female" if your phone offers one; otherwise the default voice is used. |
| Languages | English, Roman Urdu (AI replies), Urdu script (AI replies; speech depends on voices installed on your phone). |
| Date & time | Answered on the phone, no AI needed. |
| Open websites | Say "open YouTube", "open github.com", "youtube kholo". |
| Tasks & reminders | Screen for tasks; chat commands `add task buy milk` and `remind me to call mom in 10 minutes`. Reminders are notifications. |
| Memory | Off by default. When on, saved notes are sent to your AI provider with your messages. `remember that I like tea`. |
| History | All chats are stored on your phone (Room database). Delete one, or all. |
| Security | API keys are typed in the app and stored with AndroidX Security (`EncryptedSharedPreferences`). They are never in the source code. |

## Honest limits

* **Free tiers are not unlimited.** Gemini's free tier has per-minute and per-day limits, can differ by country/account, and Google may change models and limits at any time. Free-tier prompts may be used by Google to improve its products. MYRA shows a friendly message if you hit a limit or the key is rejected.
* The default Gemini model name is `gemini-3.8-flash`. If that name is unavailable for your key, open **Settings → AI provider → Fetch models** and tap one that is listed.
* Speech recognition may need internet depending on the language and phone. Urdu / Hindi voices must be installed in Android's Text-to-speech settings.
* Reminders use a normal Android alarm and may not fire after a phone restart or if you deny notification permission.
* Only HTTPS AI endpoints are allowed.
* The project was written without being compiled on the author's side. **The first real compile happens on GitHub Actions.** If the build fails, copy the red error lines and have them fixed.

## Build the APK on GitHub (phone-only)

### Easiest method (works from Android Chrome)
1. Create a new GitHub repository (public or private).
2. Tap **Add file → Upload files** and upload `MYRA-AI-ANDROID.zip` itself (do not extract it for this step).
3. Tap **Add file → Create new file**. In the name box type `.github/workflows/build.yml` and paste the contents of the `build.yml` from this project. Commit.
4. Open the **Actions** tab. The workflow "Build MYRA AI APK" starts, unpacks the ZIP into the repository and builds.
5. When finished, open the run and download **MYRA-AI-debug-apk** from **Artifacts** (GitHub gives you a ZIP; extract it to get `app-debug.apk`).

### Normal method (if you can upload folders, e.g. desktop mode)
Upload every file and folder (including `.github`) to the repository root. The workflow runs on push, or run it manually under **Actions → Build MYRA AI APK → Run workflow**.

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Optional release build
`.github/workflows/release.yml` (manual) builds a signed release APK. Add repository secrets
`MYRA_KEYSTORE_BASE64`, `MYRA_KEYSTORE_PASSWORD`, `MYRA_KEY_ALIAS`, `MYRA_KEY_PASSWORD` to use your own key;
without them a temporary key is generated, so future builds will not install as updates over older ones.

## First run
Install the APK (allow "install unknown apps" for your browser/file manager) → open MYRA → **Settings → AI provider** →
choose Google Gemini → tap **Get a Gemini API key**, create a key at Google AI Studio, paste it, **Save**, **Test connection**.
