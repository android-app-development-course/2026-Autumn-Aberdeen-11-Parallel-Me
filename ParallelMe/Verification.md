# Verification | Android 2.0.1

[Overview](../README.md) · [Install and build](README.md) · [1.0.1 history](../docs/releases/1.0.1.md) · [Local results by test case](../docs/android-tests-2.0.1.txt)

**18 December 2026** · `life.parallel` · Version code 4 · Minimum API 26 · Target API 37

## Which package was checked?

The original 12,386,561-byte candidate is the reference for cloud testing. Both APKs carry the same code and resources. All 140 candidate entries had matching SHA-256 digests after re-signing. Only three signature files were added. The Android SDK verified both signatures and 16 KB ZIP alignment. All load segments across the eight native libraries have 16 KB alignment. Runtime behavior on a 16 KB device still needs a device check.

| File | APK SHA-256 | Certificate SHA-256 |
| --- | --- | --- |
| [Candidate](../downloads/ParallelMe-2.0.1-debug.apk?raw=true) | `7698174acf152f2b65a60afb22a682d6ceb132b2e03542915aad437583299630` | `16ff9d25c72f2cec6d088c831c9140d63dc4ac2632c357cb086e4fefb220d148` |
| [Upgrade for our 1.0.x downloads](../downloads/ParallelMe-2.0.1-upgrade.apk?raw=true) | `36f0bef7a6a165d21dc394b2d83562554d0ef2352d3705e388d6b1aeaa9e9862` | `d1c2f5602c4257fe214dbbe137ed4a243a83b0e245749737767084c5a1fa075b` |

The upgrade APK matches the certificate of the archived 1.0.1 download. Installation over that exact archived build still needs a device run. The history below concerns a separate set of matching team builds.

## Local rerun

- **Android** · 68 passed, zero failed and zero skipped. The original 62 checks include three optional service cases. Six [additional journeys](app/src/test/java/life/parallel/CompatibilityJourneyTest.kt) exercise photo selection, preview, scene restoration, calendar sync and undo.
- **Guide** · Five Python checks passed, including the optional local Qwen interaction. The public context check permits a fallback. Weather was unavailable in this run.
- **Build** · The project assembled successfully. The 140 uncompressed APK entries in the local rebuild matched the candidate. The build used cached dependencies and a separate debug signing environment.
- **Lint** · Zero errors and 13 warnings with cached metadata. Eleven concern Kotlin extensions, one concerns a Compose modifier and one flags incompatible library lint checks. Some library checks were skipped. Online dependency checks can produce additional warnings.

| Software environment | What ran |
| --- | --- |
| API 26, 30 and 35 · 360 × 740 dp | Demo access, reduced motion, manual navigation and separate weekly and commute values |
| API 26, 30, 35 and 36 · 320 × 640 dp, night configuration | Three lighting choices, backlight selection, rainy-day preview, return to scene three, 30 → 15 → 30 minutes |
| API 35 and 36 · 740 × 360 dp, landscape | The same photo and calendar sequence with limited vertical space |
| API 35 · 320 dp, 1.3× type | Booking slot labels, disabled states and unchanged selection after a tap on a full or conflicting slot |

These are Robolectric configurations. They do not measure physical-device performance. Test encryption uses an in-process key because Robolectric lacks Android hardware key storage.

Earlier Windows runs encountered a dependency download conflict and a 264-character temporary SQLite path. A separate native library extraction directory and a shorter test directory allowed the suite to finish with unchanged app code. The final run used Gradle 9.6.0, JDK 25 and the same production sources and resources as the handover. Only the test harness paths were adjusted locally.

## Team emulator evidence

The supplied Android 17 emulator records show a same-key upgrade from 1.0.1 to 2.0.0, then 2.0.0 to 2.0.1. The latter kept the original install time, Lin Yue and 200 gems. The [home screen](../docs/images/candidate-upgrade.png) shows the next day's 90-minute observation. One recorded cold start took 833 ms at 1080 × 2400 and 420 dpi. A single emulator launch cannot predict performance across devices.

## Open device checks

A third-party device report is pending. Priorities are cold launch, demo access, low-memory photo selection, Chinese speech and screen readers, hardware key storage, notification permissions and the signed upgrade path. Record the package hash and actual screens reached before interpreting automated results. A run that stops at login leaves the rest of the app untested.

[Classmate feedback](../docs/ParallelMe-Feedback-2.0.1.pdf) is tracked separately. The team confirmed that the 15 participant IDs correspond to different classmates. The register contains summarized suggestions and follow-up checks.
