# Menit

An Android app that estimates how much of your phone time goes to AI.

The roadmap is the [Roadmap (not built)](#roadmap-not-built): one line per item, each pointing at its issue.

## Privacy of the main Menit app

For the main Menit APK:

- The only permission is Usage access (PACKAGE_USAGE_STATS), granted by you in system settings.
- No network permission, no upload, export or sharing feature, no content provider or service, and backups are turned off. The app stores nothing on the phone.
- This is not a guarantee against everything: Android itself, screenshots you take, or a modified build could do things this code does not. Check the source.
- No screen contents, notifications or messages are read.

## Separate synthetic diagnostic

The `diagnostic/` directory is a separate Android app (`com.vanipy.menit.diag`), not part of the main Menit APK. It is a source-reviewed, synthetic-only diagnostic candidate. Its source config scopes the optional Accessibility service to the diagnostic app's own synthetic screens; it also has optional Usage access. The diagnostic stores typed labels and times locally, disables backup and has no Internet permission. No real chat/header capture or runtime behavior has been verified on a device or emulator. No signed APK or release is published. See [the diagnostic notes](diagnostic/README.md).

## What it measures

The time each app was the one on screen, from Android's UsageStats events. Screen off, shutdown or another app resuming ends a session. Apps in a built-in list (ChatGPT, Gemini, Claude, Copilot, Perplexity, Grok, DeepSeek, Character.AI, Poe, Mistral) count as AI. Package IDs were checked against their Play Store pages on 2026-11-16.

## Limits

- It is an app-based estimate. Time in an AI app is not always AI use: account pages, settings and built-in browsing in those apps count too.
- Browsers and chat apps (Chrome, WhatsApp, Telegram, the Google app...) can host AI, but Android does not say what you did inside them. Their time is shown separately as "May include AI" and is never added to the AI total.
- Android's event records can have gaps, and how long they are kept depends on the device. Split screen and pop-up windows count only the last app touched. Foreground time is not attention. AI running with the screen off (voice mode, background generation) is not counted. AI features inside other apps (keyboards, photo editors, system assistants) are not detected.

## Roadmap (not built)

- A checking-status pill, so you can see when Menit is checking: a status-bar pill (an Android 16 Live Update, degrading to a normal notification below Android 16) shown while the app reads usage data. From the [Continue Reading pill](https://vanipy.com/kaji/continue-reading-pill/) note. Idea only; nothing built. Tracked as issue #1.
- Automatic updates, so test builds do not need manual installs. Tracked as issue #2.
- User-editable AI app list. Tracked as issue #3.
- Telling AI websites or bots apart inside mixed apps. This remains unbuilt; see [exploratory measurement options and limits](docs/research/measuring-ai-use-inside-mixed-apps.md). Candidates need a clear opt-in, minimal data (never raw screen content) and a check against Android's restricted settings for sideloaded apps. Tracked as issue #4.
- Publishing a signed release without hand-attaching the APK, and an upgrade proof on a real phone. The key exists and both recent releases are signed with it; what is missing is that the signed APK is attached to each release by hand, and that the upgrade proof has only ever run on an emulator. Tracked as issue #5.

## Build and CI

The main app uses `gradle :app:testDebugUnitTest :app:assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34), or `tools/build-local.sh SDK_DIR VERSION` for a Gradle-free build. CI runs tests and builds a debug APK on pushes to `main` and pull requests, and only when the push touches an Android path: a documentation-only commit skips that job, so it cannot fail on a dependency download. Gradle and the Robolectric framework jars both resolve through a Maven Central mirror (`maven-central.storage-download.googleapis.com`) instead of `repo1.maven.org`, so a flaky origin does not turn into red tests; [issue #6](https://github.com/irvan-putra/menit/issues/6) has the history. Those runs do not upload an APK. A manual workflow dispatch can upload a versioned debug APK artifact only when `build_test_artifact` is explicitly enabled. That artifact is a test build, not a release. Releases are cut by hand instead: the manual sign-test workflow builds, tests and signs an APK with the Menit key, and the signed APK is attached to the release here rather than published by a workflow. v0.2.2 and v0.2.3 are both signed with the same certificate, and the emulator upgrade proof passed on 29 November 2026: v0.2.2 was installed and launched, then v0.2.3 was installed over it and its first-launch data survived. That proof has only ever run on an emulator, never on a real phone. Updates are manual installs over the existing app; there is no in-app updater.

The separate diagnostic runs its real-store host scenarios and Gradle tests/build through [a second, artifact-free workflow](.github/workflows/build-diagnostic.yml). It does not change the main app's manifest, application ID or signing identity.

The main Menit app has no third-party runtime libraries. JUnit (EPL-1.0) and Robolectric (MIT) are test-only dependencies; the Android Gradle Plugin (Apache-2.0) is a build tool. They are not bundled in its APK.

## Research notes

- [Android signature permissions, focus time and backup](docs/research/android-signature-permissions-focus-time-and-backup.md) - Android documentation notes with unverified behavior kept explicit.

## License

SPDX-License-Identifier: GPL-3.0-only

The Menit source is licensed under GPL-3.0-only. See [LICENSE](LICENSE) for the full license text.

---

Built with AI assistance (Instinct and others). Not everything has been reviewed by Irvan.
