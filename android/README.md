# QuickSave — Lightweight Android Video Downloader

## Build an APK online with GitHub Actions (no Android Studio required)

1. Create a GitHub repository and upload the contents of this project ZIP. Keep the `android/` and `.github/` folders at the repository root.
2. On GitHub, open the repository's **Actions** tab.
3. Select **Build QuickSave Android APK**.
4. Click **Run workflow** and confirm.
5. Wait for the workflow to finish. A green check means the build and unit tests passed.
6. Open the completed workflow run, scroll to **Artifacts**, and download **QuickSave-debug-apk**.
7. Extract the downloaded artifact ZIP; it contains the APK. Transfer the APK to your Android phone and install it. You may need to allow installation from that file manager/browser.

The first workflow creates a **debug APK** for testing. It does not require a keystore. Do not publish this debug APK as a production release. A signed release APK should be created later using a keystore stored securely in GitHub Actions Secrets. Never commit a `.jks`, `.keystore`, or `keystore.properties` file to GitHub.

## Local build (optional)

Requires JDK 17, Android SDK 35, and Gradle 8.9. From this `android/` directory run:

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Important functionality note

The app only downloads media when an authorized integration provides a permitted direct media stream. It does not bypass DRM, login requirements, or platform restrictions. Availability depends on each platform's supported APIs and permissions.
