# Android preview 1.0.1 | Verification

[Project](../README.md) · [Setup](README.md) · [Preview APK](../downloads/ParallelMe-1.0.1.apk?raw=true)

The Android build was built and verified on 17 December 2026. The project is in Phase 3. The figures below count automated tests, not participants or devices.

## Package

- Application ID `life.parallel`, version 1.0.1 (2), minimum API 26, target API 37.
- Debug APK, 11,948,198 bytes. Android SDK apksigner verified the v2 signature.
- SHA-256 `5fe5c4f4d1bac6f2f6a8385ff7e81be5dc7a2a77fbdc50063155f2f5aab448d5`.
- To compare the downloaded file on Windows, run `Get-FileHash .\ParallelMe-1.0.1.apk -Algorithm SHA256` in its folder. A new local build with a different signing key will have a different checksum.

## Results

| Check | Result | Scope |
| --- | --- | --- |
| Android-side JUnit suite | 22 passed, 0 skipped in the full run | Logic, persistence, Compose interaction, drawing and optional integration checks |
| Python guide suite | 5 passed | Exercise selection, recent repeats, an undecided career, invalid outputs and a five-turn local Qwen conversation |
| Android Lint | 0 errors, 23 warnings | Dependency updates, modifier parameters and Kotlin extension suggestions |
| Hardware and participant testing | Pending | Physical devices, a compatibility service and participant feedback |

The Android UI checks used Robolectric with API 35 and native graphics, including 400 dp and 320 dp widths and dark mode. The images on the project page come from test renders. These checks do not establish hardware performance or real-world usability.

The tests include 144 scheduling combinations across occupations, budgets, time limits and exploration depths. Other cases cover account isolation, edited tasks, reward limits, a wardrobe purchase, rehearsal changes, simulated appointments and saved progress. The network checks allow unavailable context sources and exercise the local fallback. They do not establish the availability of external services.

## Demo account regression

On an Android 15 emulator, the 1.0.0 demo login passed an empty password to the Android key derivation provider. The provider raised an exception that appeared as a storage warning. The 1.0.1 build creates the demo profile without deriving credentials. Password verification is unchanged for personal accounts. The signed APK was installed over the previous version without clearing data. First login, sign-out, repeat login and session restoration after restarting the application passed on that emulator.

Three added tests cover first use and progress restoration, rejecting an incorrect personal password, and reporting a full disk only for a storage-full error.

## Reproduce

Open this folder in Android Studio and install the dependencies described in the [setup guide](README.md). From PowerShell, run the following commands. The default run omits three Android integration checks and one Python service check.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
python -B guide/test_exercises.py -v
```

For the full run, start the local Qwen service, allow access to public context providers and run the following in another PowerShell window.

```powershell
$env:PM_LIVE_TESTS = "1"
.\gradlew.bat testDebugUnitTest --rerun-tasks
python -B guide/test_exercises.py -v
Remove-Item Env:PM_LIVE_TESTS
```

The Android report is generated at `app/build/reports/tests/testDebugUnitTest/index.html`. UI tests write images to `app/build/visuals/`. See the [Kotlin tests](app/src/test/java/life/parallel/) and [guide tests](guide/test_exercises.py).

## What to investigate next

- Can someone find the demo entrance, adjust an exploration limit and explain how a rehearsal choice changes the calendar?
- Do permissions, camera preview, speech services and background reminders work on the intended physical devices?
- How does the interface behave with larger text, small screens and interrupted connectivity?

Record the device, Android version, app version, expected result and what happened. Remove identifying details from any shared screenshots. Keep participant feedback separate from automated test results.
