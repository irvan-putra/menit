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
- The page's script measured in a real browser: `tools/coverage.mjs` fills the demo set, adds an entry, removes a row and clears the list, and prints the ranges the page actually runs (44 of 54 today). The export and import paths and the validation messages are still unmeasured. Tracked as issue #11.
- [Mutation testing: PIT on the JVM unit tests, the gate and the first measurement](https://github.com/irvan-putra/menit/issues/13)
- **The three questions, about the time Menit measures (idea).** Menit measures the third of [Yoga's three questions](https://vanipy.com/kaji/ai-subset-software-engineering/) without judging it; the other two are whether the work those apps do should be automated at all, and whether it runs reliably and controllably for the person spending the time. Tracked as issue #15.

## Build and CI

The main app uses `gradle :app:testDebugUnitTest :app:assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34), or `tools/build-local.sh SDK_DIR VERSION` for a Gradle-free build. CI runs tests and builds a debug APK on pushes to `main` and pull requests, and only when the push touches an Android path: a documentation-only commit skips that job, so it cannot fail on a dependency download. Gradle and the Robolectric framework jars both resolve through a Maven Central mirror (`maven-central.storage-download.googleapis.com`) instead of `repo1.maven.org`, so a flaky origin does not turn into red tests; [issue #6](https://github.com/irvan-putra/menit/issues/6) has the history. Those runs do not upload an APK.

sign-test-apk.yml is a manual workflow. It builds, signs and verifies a test APK and uploads it as a workflow artifact. It never creates a release, tag or commit; a person attaches the APK to a release by hand. It signs with the repository secrets MENIT_SIGNING_KEYSTORE_BASE64, MENIT_SIGNING_STORE_PASSWORD, MENIT_SIGNING_KEY_PASSWORD and MENIT_SIGNING_KEY_ALIAS.

Releases are published by hand and marked prerelease while the app is in progress. Two exist, v0.2.2 and v0.2.3, and both APKs are signed with the same certificate, SHA-256 482e19a17c728edbdf41479131a58722e0f0e80903f83e204ae402df6b25dafa. That shared certificate is what lets a new build install over an earlier one.

upgrade-proof.yml checks that the install-over path works. It installs the previous APK, snapshots the app's private files, installs the new APK over it, then verifies those files survive and the new app launches. It passed on 29 November 2026 from v0.2.2 to v0.2.3. It has only ever run on an emulator, never on a real phone.

Updates are manual: install the latest APK over the existing app. There is no in-app updater.

The separate diagnostic runs its real-store host scenarios and Gradle tests/build through [a second, artifact-free workflow](.github/workflows/build-diagnostic.yml). It does not change the main app's manifest, application ID or signing identity.

The main Menit app has no third-party runtime libraries. JUnit (EPL-1.0) and Robolectric (MIT) are test-only dependencies; the Android Gradle Plugin (Apache-2.0) is a build tool. They are not bundled in its APK.

## Research notes

- [Android signature permissions, focus time and backup](docs/research/android-signature-permissions-focus-time-and-backup.md) - Android documentation notes with unverified behavior kept explicit.

## License

SPDX-License-Identifier: AGPL-3.0-only

The Menit source is licensed under AGPL-3.0-only. See [LICENSE](LICENSE) for the full license text.

---

Built with AI assistance (Instinct and others). Not everything has been reviewed by Irvan.
