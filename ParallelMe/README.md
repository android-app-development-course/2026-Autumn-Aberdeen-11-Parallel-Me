# Running Parallel Me 2.0.1

[Project overview](../README.md) · [Test results](Verification.md) · [1.0.1 archive](../docs/releases/1.0.1.md)

The Android interface is in Simplified Chinese. The demo account and the rule-based guide work offline. No account registration, model download or API key is needed.

## Install on a computer

1. In Android Studio, open **Device Manager** and launch a virtual phone running Android 8.0 or later. Wait for the Android home screen.
2. Choose one APK below. Drag the downloaded file onto the running phone. On a physical device, open the APK through the Android installer.
3. Open **Parallel Me** and choose the demo account link below the sign-in controls. A fresh profile starts as Lin Yue with 200 gems. The home card shows the first unfinished task for today.
4. To replay the first photography task on an older profile, open the calendar and select the first day of its plan. An existing profile may show a different task today.

| Your installation | File to use |
| --- | --- |
| New emulator or phone | [2.0.1 Release used in Huawei Cloud Testing](../downloads/ParallelMe-2.0.1-release.apk?raw=true) |
| The team’s original 2.0.0 or 2.0.1 debug track | [2.0.1 team build](../downloads/ParallelMe-2.0.1-debug.apk?raw=true) |
| The 1.0.0 or 1.0.1 APK from this repository | [2.0.1 upgrade with the original preview certificate](../downloads/ParallelMe-2.0.1-upgrade.apk?raw=true) |
| A locally compiled build with another key | Keep it installed. Use a fresh emulator or build the review variant below. |

All three 2.0.1 APKs use the application ID `life.parallel` and version code 4. The Release and the 1.0.x upgrade build share the original preview certificate. The original team debug APK has a different certificate. If Android reports an incompatible update, keep the existing installation and check the [certificate table](Verification.md). Uninstalling removes local data. The 2.x database uses schema 2. Do not install schema 1 over it.

## Build from source

Open the directory containing [settings.gradle.kts](settings.gradle.kts) in Android Studio. Install Android SDK Platform 37. We used JDK 25, Gradle 9.6.0, Android Gradle Plugin 9.5.0, Compose compiler plugin 2.2.10 and KSP 2.3.6. The Java source and target level is 17. Let Android Studio set the local SDK path, sync and run the **app** module.

On Windows, run these commands from this directory with the SDK and JDK configured. The first run needs network access for dependencies and Robolectric system images.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
python -B guide/test_exercises.py -v
```

On macOS and Linux use `./gradlew` and `python3`. The debug APK is in `app/build/outputs/apk/debug/`. A locally compiled APK may carry a different debug certificate. To try a build alongside an existing profile, use a separate application ID.

```powershell
.\gradlew.bat -PpmReviewBuild=true :app:assembleDebug
```

That build uses `life.parallel.review` and has its own data. For comparable cloud results, download the exact signed Release from this repository. A local build with another key produces a different digest. To reproduce the full integration suite, run the local guide service on the host and set `PM_LIVE_TESTS=1` before testing. The default suite skips the optional service checks.

The cloud package was built with `assembleRelease` and checked with `lintRelease`. The Release variant disables the two local HTTP shortcuts, so use the offline guide or an HTTPS service. This is a classroom build with a preview certificate. Keep signing keys outside the repository.

## Try the fixes

- **Career drafts.** Set photography to two hours per week with a zero budget. Switch to coffee making, enter eight hours, then return to photography. Check the earlier hours, budget and messages. Switch between unsaved goals in the plan editor as well.
- **Follow-up visits.** Finish a simulated observation and write a note. Start planning a practice visit from that note. Check the practice duration and press Back to return to the same observation.
- **Wardrobe.** Preview the striped shirt and blue jeans. Cancel once, then confirm the 110-gem purchase. The demo balance should fall from 200 to 90. Rewearing the items costs nothing.

## Local data and optional services

Room stores profiles and progress. DataStore keeps settings. Use fictional details on shared devices. The reference photo in the avatar editor is temporary. Photos deliberately saved in a journal or post are handled separately. Statistics exports cannot restore an account.

The optional host service in [guide](guide/) needs a separately supplied model and runtime. The debug emulator can reach a service on the host at `http://10.0.2.2:8787/guide`. With USB port forwarding, use `http://127.0.0.1:8787/guide`. Use HTTPS for other endpoints. Keep credentials on the host. The speech features use system services, with manual controls available.

The three lighting images ship with the APK. Their [rendering source](art/LightStudio.java) is included for reference. No rendering step is required to build the app.
