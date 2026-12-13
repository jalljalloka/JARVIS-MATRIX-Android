# Build JARVIS APK using only your phone

1. Sign in to GitHub in Chrome.
2. Create a new repository named `JARVIS-MATRIX-Android`. For the easiest setup, choose **Public** temporarily (you can change it later), and do not initialize it with a README.
3. Open the new repository, choose **Add file → Upload files**.
4. Extract this ZIP on your phone first. Upload the *contents* of the `JARVIS-MATRIX-Android` folder, including the hidden `.github` folder and its `workflows/build-apk.yml` file. If GitHub's mobile page hides the hidden folder or cannot upload folders, use Chrome's **Desktop site** option. Do not upload the outer folder as a nested folder.
5. Commit the files to the `main` branch.
6. Open the repository's **Actions** tab. If prompted, enable workflows. Select **Build JARVIS APK** and tap **Run workflow** if it has not started automatically.
7. Wait for the run to finish with a green check. Open that run, scroll to **Artifacts**, and download `JARVIS-debug-apk`.
8. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Tap it to install. If Android asks, allow Chrome or Files to **Install unknown apps** for this installation, then install JARVIS.

Notes:
- The GitHub Actions workflow builds a debug APK; it is suitable for installing/testing, not Play Store publishing.
- The APK is unsigned for Play Store release but Android debug builds are signed with the debug key automatically.
- The app is still a starter: it does not yet provide a full AI brain, always-on wake word, or WhatsApp/Viber automation.
