import { CheckCircle2, FolderTree, Lock, Smartphone } from 'lucide-react';

const PHASE_1_AND_2_FILES = [
  { path: 'android/gradle/libs.versions.toml', role: 'Stable AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01 & Lifecycle dependencies' },
  { path: 'android/settings.gradle.kts', role: 'Root Gradle project configuration (:app module)' },
  { path: 'android/build.gradle.kts', role: 'Top-level Gradle plugin declarations' },
  { path: 'android/gradle.properties', role: 'AndroidX, official Kotlin code style & non-transitive R classes' },
  { path: 'android/app/build.gradle.kts', role: 'SDK 35 / minSdk 26, Compose enabled, R8 shrinking & resource shrinking' },
  { path: 'android/app/proguard-rules.pro', role: 'Minimal release ProGuard configuration' },
  { path: 'android/app/src/main/AndroidManifest.xml', role: 'Minimal permissions, allowBackup=false, and ACTION_SEND text/plain Share Intent filter' },
  { path: 'android/app/src/main/res/values/strings.xml', role: 'App name, tagline, Home Screen & Share Intent UI strings' },
  { path: 'android/app/src/main/res/values/themes.xml', role: 'Base host window theme for Jetpack Compose' },
  { path: 'android/app/src/main/res/drawable/ic_*.xml', role: 'Lightweight vector drawables (paste, clear, download, folder)' },
  { path: 'android/app/src/main/java/com/cow/downloader/CowApplication.kt', role: 'Zero-telemetry Application entry point' },
  { path: 'android/app/src/main/java/com/cow/downloader/intent/ShareIntentParser.kt', role: 'Extracts shared URLs cleanly from EXTRA_TEXT / ClipData in memory' },
  { path: 'android/app/src/main/java/com/cow/downloader/MainActivity.kt', role: 'Edge-to-edge Material 3 host handling cold & warm ACTION_SEND Share Intents' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/theme/Color.kt', role: 'Light & Dark Material 3 color tokens' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/theme/Type.kt', role: 'Material 3 typography scale' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/theme/Theme.kt', role: 'CowTheme with dynamic color support on Android 12+' },
  { path: 'android/app/src/main/java/com/cow/downloader/domain/model/MediaModels.kt', role: 'Immutable domain models for platforms, qualities, metadata & download state' },
  { path: 'android/app/src/main/java/com/cow/downloader/domain/validation/UrlValidator.kt', role: 'Pure Kotlin URL validator & YouTube/Facebook/Instagram classifier' },
  { path: 'android/app/src/main/java/com/cow/downloader/domain/source/MediaSourceContracts.kt', role: 'PlatformMediaSource interface & MediaInspectionResult sealed outcomes' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/network/NetworkMonitor.kt', role: 'ConnectivityManager online check (ACCESS_NETWORK_STATE)' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/network/HttpJsonClient.kt', role: 'Lightweight HTTPS-only HttpURLConnection client with disk caching disabled' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/source/AuthorizedMediaParser.kt', role: 'Strict authorized JSON parser verifying download_permitted & HTTPS streams' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/source/PlatformMediaSources.kt', role: 'YouTube oEmbed & Meta/partner authorized integration sources' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/source/AuthorizedMediaRepository.kt', role: 'Coordinates offline guard and platform routing' },
  { path: 'android/app/src/main/res/xml/file_paths.xml', role: 'FileProvider paths for safely opening Downloads/Cow files on Android 8–9' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/download/FilenameSanitizer.kt', role: 'Produces safe filesystem filenames with quality suffix' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/download/VideoDownloadManager.kt', role: 'Android DownloadManager flow emitting progress, speed & size into Downloads/Cow/' },
  { path: 'android/app/src/main/java/com/cow/downloader/data/download/LocalDownloadsRepository.kt', role: 'MediaStore & FileProvider storage reader for opening/deleting local files' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/state/CowUiState.kt', role: 'Ephemeral in-memory UI state data class' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/util/Formatters.kt', role: 'Human-readable file size and download speed formatters' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/components/QualitySelectorCard.kt', role: 'Material 3 selectable quality card (720p HD, 480p SD, 360p) with file sizes' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/components/DownloadProgressCard.kt', role: 'Material 3 progress, speed, file size & cancel/dismiss card' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/components/DownloadsSheet.kt', role: 'Material 3 bottom sheet to open or delete saved files in Downloads/Cow/' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/viewmodel/CowViewModel.kt', role: 'MVVM StateFlow ViewModel with download lifecycle & local storage queries' },
  { path: 'android/app/src/main/java/com/cow/downloader/ui/screen/HomeScreen.kt', role: 'Minimalist one-handed Material 3 Home Screen with live download progress' },
  { path: 'android/app/src/test/java/com/cow/downloader/**/*Test.kt', role: 'JVM unit tests (UrlValidator, AuthorizedMediaParser, FilenameSanitizer, Formatters, ShareIntentParser)' },
  { path: 'android/app/src/androidTest/java/com/cow/downloader/ui/screen/HomeScreenTest.kt', role: 'Jetpack Compose UI test verifying HomeScreen controls & platform badge' },
  { path: 'android/app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml', role: 'Adaptive vector launcher icons for release APK packaging' },
  { path: 'android/keystore.properties.example', role: 'Release signing template (supports keystore.properties or env vars)' },
  { path: 'android/gradle/wrapper/gradle-wrapper.properties', role: 'Gradle 8.9 wrapper specification for AGP 8.7.3' },
  { path: 'android/README.md', role: 'Step-by-step release APK signing and assembleRelease guide' },
];

export default function App() {
  return (
    <div className="min-h-screen bg-[#FBFDF9] text-[#191C1A] antialiased">
      <div className="mx-auto max-w-4xl px-6 py-12">
        <header className="mb-10 border-b border-[#DDE5DD] pb-6">
          <div className="mb-2 flex items-center gap-2 text-sm font-semibold tracking-wide text-[#1B5E3A] uppercase">
            <Smartphone className="h-4 w-4" />
            <span>Android · Kotlin · Jetpack Compose</span>
          </div>
          <h1 className="text-3xl font-semibold tracking-tight text-[#191C1A]">
            Cow — Phase 10: Release APK Configuration Complete
          </h1>
          <p className="mt-2 text-base text-[#414942]">
            Lightweight, privacy-first Material Design 3 Android application under{' '}
            <code className="rounded bg-[#DDE5DD]/60 px-1.5 py-0.5 text-sm">/android</code>.
          </p>
        </header>

        <section className="mb-8 grid gap-4 sm:grid-cols-2">
          <div className="rounded-2xl border border-[#DDE5DD] bg-white p-5">
            <div className="mb-2 flex items-center gap-2 font-medium text-[#1B5E3A]">
              <Lock className="h-4 w-4" />
              <span>Privacy &amp; Compliance Guardrails</span>
            </div>
            <ul className="space-y-1.5 text-sm text-[#414942]">
              <li>• Queries <code>Downloads/Cow/</code> live—zero history database</li>
              <li>• Purges pasted URL &amp; file listing from memory on close</li>
              <li>• Never bypasses DRM, authentication, or access controls</li>
              <li>• Release signing via gitignored <code>keystore.properties</code> or env vars</li>
            </ul>
          </div>

          <div className="rounded-2xl border border-[#DDE5DD] bg-white p-5">
            <div className="mb-2 flex items-center gap-2 font-medium text-[#1B5E3A]">
              <CheckCircle2 className="h-4 w-4" />
              <span>Phase 10 Highlights</span>
            </div>
            <ul className="space-y-1.5 text-sm text-[#414942]">
              <li>• Adaptive vector launcher icons configured</li>
              <li>• R8 code shrinking, resource shrinking &amp; <code>localeFilters</code></li>
              <li>• Release signing config ready in <code>app/build.gradle.kts</code></li>
              <li>• Build locally with <code>gradle assembleRelease</code> (JDK 17 + SDK 35)</li>
            </ul>
          </div>
        </section>

        <section className="rounded-2xl border border-[#DDE5DD] bg-white p-6">
          <div className="mb-4 flex items-center gap-2 font-medium text-[#191C1A]">
            <FolderTree className="h-4 w-4 text-[#1B5E3A]" />
            <span>Complete Project Files (Phases 1–10)</span>
          </div>
          <div className="divide-y divide-[#DDE5DD]/70">
            {PHASE_1_AND_2_FILES.map((file) => (
              <div key={file.path} className="flex flex-col gap-1 py-2.5 sm:flex-row sm:items-center sm:justify-between">
                <code className="text-xs font-medium text-[#1B5E3A]">{file.path}</code>
                <span className="text-xs text-[#414942]">{file.role}</span>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
