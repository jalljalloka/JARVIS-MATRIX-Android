# JARVIS MATRIX AI — Android starter

Target device: POCO F7 / Android 16 (API 36)  
Package: `com.jalljalloka.jarvismatrix`

## Included in this starter
- Native Jetpack Compose Matrix rain dashboard
- English (UK) and Kurdish Sorani language selector
- Android SpeechRecognizer tap-to-talk integration
- Android TextToSpeech voice selection, with runtime language availability checks
- Starter command router: time/date, open Android Settings, create alarm
- Permission request for microphone

## Open in Android Studio
1. Install Android Studio with Android SDK Platform 36.
2. Extract this folder.
3. Open the `JARVIS-MATRIX-Android` folder in Android Studio.
4. Allow Gradle sync. Android Studio may offer to install missing SDK/build tools.
5. Connect the POCO F7 with USB debugging enabled, or use an emulator.
6. Run the `app` configuration.

The Gradle wrapper is intentionally not bundled; Android Studio can generate it for your installed Gradle distribution.

## Important language note
The app requests `en-GB` for British English and `ku-IQ` for Kurdish Sorani. Android's speech and TTS engines decide whether those locales are supported. The app checks TTS availability and reports when Sorani voice data is missing; it does not silently substitute another language. Speech recognition support also depends on the installed recognition provider.

For reliable Sorani speech, plug a Sorani-capable speech-to-text and text-to-speech provider into `SpeechProvider` / `SpeechOutputProvider`. Keep provider credentials on a secure backend rather than embedding API secrets in the APK.

## Android 16 and wake word
This starter uses tap-to-talk. A permanent "Hey JARVIS" listener is not enabled yet. Android restricts microphone foreground services and background starts. Implement a visible, user-started microphone foreground service with the required permissions and notification, then test behavior on the POCO F7 / HyperOS. Do not promise always-on listening when the OS has stopped or restricted the service.

## Safety and control boundaries
This starter only runs a small allowlisted set of local commands. It does not send messages, place calls, access private app screens, or perform arbitrary taps. Add integrations one at a time, request the relevant permissions, and confirm sensitive actions before execution.

## Next milestones
1. Add a real AI backend and structured tool calling.
2. Add Sorani STT/TTS provider and validate Sorani dialect/orthography with native speakers.
3. Add a foreground-service wake-word implementation, subject to Android restrictions.
4. Add explicit app-launch and contacts/calling workflows.
5. Add user-approved accessibility workflows only where appropriate and policy-compliant.
