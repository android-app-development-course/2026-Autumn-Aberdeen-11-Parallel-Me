# Run Parallel Me

[Project and screenshots](../README.md) · [Download the preview APK](../downloads/ParallelMe-1.0.1.apk?raw=true) · [Verification](Verification.md)

Version 1.0.1 is a debug-signed Android course preview. It supports Android 8.0 (API 26) and newer. Screens are in Simplified Chinese. The labels below describe the controls in English.

## Updating from 1.0.0

Install the new preview over the original APK. The demo now opens without generating a password verifier. Personal accounts still require a password. If your own profile opens first, use the last tab, scroll down and sign out to reach the demo button.

## Try the app without building

1. Download the APK from this repository. For a checksum, see [Verification](Verification.md).
2. On a computer, open Android Studio. Choose **More Actions > Virtual Device Manager** on the welcome screen, or **View > Tool Windows > Device Manager** with a project open. Start an Android virtual device. For a new device, a phone with an API 35 system image is a suitable choice.
3. Wait for the Android home screen. Drag the APK onto the emulator display and wait for installation. Open **Parallel Me** from the app drawer.
4. Select the **bottom-right text button below the large sign-in button** to use the demo account. The account fields can stay blank. You should see Lin Yue's photography plan.
5. On the bottom bar, the tabs from left to right are **World**, **Plan**, **Community**, **Journey** and **Profile**.

If virtualization is unavailable, connect a trusted [physical Android device](https://developer.android.com/studio/run/device) with USB debugging enabled. Accept the computer prompt on the phone. With Android SDK Platform Tools on your PATH and only that device connected, run the following from the repository root.

```sh
adb devices
adb install -r downloads/ParallelMe-1.0.1.apk
```

Open the app on the phone. To control it from the computer, select the device in Android Studio's **Running Devices** window and start mirroring. Disable USB debugging when finished if you no longer need it.

If an existing installation uses a different signing key, Android may reject an update. Keep the original installation if its data matters. Use a different device or a fresh emulator for the other build. Uninstalling clears local data.

## Walk through the demo

- **Profile**. Open the avatar editor and save a new hairstyle. Open the wardrobe and exchange 70 gems for the striped shirt. A fresh demo account starts with 200 gems. Check that the balance becomes 130 and the shirt stays available.
- **Plan**. Select a day with an unfinished task. The orange button in the plan summary opens the rehearsal. Advance to the task, open the choice menu and select the second option for a rainy-day activity. Back in the calendar, look for a 15-minute indoor exercise.
- **World**. Open the guide from the first card. Set the weekly limit to two hours using the suggestion chips or the chat. Review and edit the draft before applying it.
- **Journey**. Try a simulated observation booking, record an observation and unlock a practice session for the same occupation. Use fictional information throughout.
- **Profile**. Sign out, then use the same account to check local progress. The reset option in preferences clears the shared demo progress on this installation.

## Build from source

Clone the branch containing this preview, or use **Code > Download ZIP** on that branch and extract the archive. Open the **ParallelMe** subfolder in Android Studio, the directory with `settings.gradle.kts`, `gradlew` and `app/`. Leave the earlier phase materials at repository level.

The build was verified with JDK 21, Android SDK Platform 37.0, Build Tools 36.0.0, Gradle 9.6.0, Android Gradle Plugin 9.4.1 and Kotlin 2.2.10. Use the included Gradle wrapper. The first sync needs access to the Gradle distribution, Google Maven, Maven Central and the plugin repository. Install the SDK components in SDK Manager and select a compatible Gradle JDK. Choose the **app** configuration and an Android target, then click **Run**.

From this directory, use PowerShell on Windows.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`. The APK built locally uses your own debug signing key.

## Optional model service

The device-only guide parses preferences in Chinese and uses local task templates. No account, key, model download or Python installation is needed for the demo route above.

For a computer-hosted model, use Python 3.10 or newer. The app sends up to ten recent messages and exploration settings to the selected service. Use test details and a trusted endpoint. Service preferences are shared across accounts on the device.

### Local Qwen on Windows x64

The repository contains the service code. Obtain the following runtime files separately, keeping the providers' license notices.

- Place [Qwen2.5-0.5B-Instruct, Q4_K_M](https://www.modelscope.cn/models/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/master/qwen2.5-0.5b-instruct-q4_k_m.gguf) at `guide/qwen.gguf`.
- Extract the [llama.cpp b13370 CPU build](https://github.com/ggml-org/llama.cpp/releases/download/b13370/llama-b13370-bin-win-cpu-x64.zip) into `guide/runtime/`. The executable should be at `guide/runtime/llama-server.exe` beside its DLLs.
- Run `python -B guide/local.py`. Wait for **Ready** and keep the terminal open. The guide uses local ports 8787 and 18790. Press Ctrl+C to stop.

The small model chooses an exercise and a reflection angle from authored options covering three occupations and an introductory path. The phone validates numeric constraints, schedules tasks and handles rewards. Suggestions can be imperfect. Review the editable draft.

### Connecting the app

In the fifth tab, open the preferences row with the gear icon and scroll to the AI section. Choose the appropriate address shortcut and save.

| Target | Guide URL | Required setup |
| --- | --- | --- |
| Android Studio emulator | `http://10.0.2.2:8787/guide` | Start the service on the same computer. |
| USB-connected phone | `http://127.0.0.1:8787/guide` | Run `adb reverse tcp:8787 tcp:8787` on the computer. |

Send a new message in the World tab. An online AI label indicates a successful response. A connection failure switches to local guidance. To finish, turn off the online service in preferences and run `adb reverse --remove tcp:8787` if USB forwarding was used.

### Optional hosted adapter

`guide/server.py` can also use a compatible Chat Completions provider via HTTPS. Configure `MODEL_URL`, `MODEL_NAME` and `MODEL_KEY` on the computer, or use the default provider with `DASHSCOPE_API_KEY`. Run `python guide/server.py` in place of the local launcher. Hosted requests may incur fees. This route has not been validated with a paid account. Never put a key in the app, a screenshot or the repository.

## Project guide

Kotlin files are under [app/src/main/java/life/parallel](app/src/main/java/life/parallel/). Start with `MainActivity.kt` for navigation, `Store.kt` for state and persistence, `Journey.kt` and `Plans.kt` for task scheduling, `Portrait.kt` and `Studio.kt` for customization, and `Pixel.kt` and `Story.kt` for the rehearsal. `Travel.kt` and `Community.kt` cover the local demonstrations.

Optional context requests use [Open-Meteo](https://open-meteo.com/), [OSRM](https://project-osrm.org/), [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) and [Stack Exchange](https://stackexchange.com/). Route estimates use sample locations. Provider availability varies. The app does not require live location for the walkthrough.

[Android emulator setup](https://developer.android.com/studio/run/managing-avds) · [APK installation](https://developer.android.com/studio/run/emulator-install-add-files) · [Acceleration on Windows](https://developer.android.com/studio/run/emulator-acceleration)
