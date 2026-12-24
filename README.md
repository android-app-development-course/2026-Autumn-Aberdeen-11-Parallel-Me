# Parallel Me | Life Exploration Lab

**English** · [简体中文](README.zh-CN.md)

*Before you change your life, try another one.*

Parallel Me helps you try a life you once imagined without giving up your current commitments. Pick photography, coffee making or content creation. Rehearse an ordinary day, try a small task and decide what to keep, change or leave behind.

**Android 2.0.1** · Android 8.0+ · Simplified Chinese · Offline demo

[Download the tested APK · 2.0.1](downloads/ParallelMe-2.0.1-release.apk?raw=true) · [Install or upgrade](ParallelMe/README.md#install-on-a-computer) · [Build from source](ParallelMe/README.md#build-from-source) · [Documents](#documents) · [Testing](#testing-and-feedback) · [Slides and video](#project-archive)

[Try the offline HTML demo](Parallel_Me_Interactive_Demo.html?raw=true) · [Download source ZIP](downloads/ParallelMe-Android-Source.zip) · [Full archive](docs/Archive.md)

<p align="center">
  <img src="docs/images/candidate-upgrade.png" width="27%" alt="Home screen showing Lin Yue’s next photography task">
  &nbsp;
  <img src="docs/images/candidate-face.png" width="27%" alt="Avatar editor with face and hair controls">
  &nbsp;
  <img src="docs/images/candidate-booking.png" width="27%" alt="Visit planner showing available and unavailable time slots">
</p>

*Version 2.0.1 on an Android 17 emulator. The home screen shows day two of Lin Yue’s plan.*

## Try the photography demo

1. **Start with 30 minutes.** Install the APK on a phone or drag it onto a running Android Studio emulator. Choose the demo account below the sign-in form. A fresh profile opens Lin Yue’s first photography task.
2. **Photograph the same cup three ways.** In scene three, compare front, side and back lighting. Choose a shot to keep in your reflection. The viewfinder uses three built-in images and works offline.
3. **Change the weather.** Preview the rainy-day exercise. The calendar still says 30 minutes. Confirm the change and the home screen, guide and calendar all switch to 15 minutes. Undo restores the original plan.

> **Upgrading?** Check the signing key in the installation guide before replacing an existing build. Uninstalling clears local profiles.

## Wardrobe and gems

Combine 14 hairstyles and six face shapes. Fine-tune the face, then preview clothes and accessories together before spending gems.

![Sixteen avatar combinations rendered by the Android app, with different hairstyles, outfits and accessories](docs/images/wardrobe-16.png)

*16 looks rendered with the app’s character editor.*

Daily tasks earn 50 gems each. A striped shirt (70) and jeans (40) cost 110 together. Preview them for free, then confirm once to take a fresh demo balance from 200 to 90. Owned items stay in the wardrobe.

## How the app changed

- **[1.0.0 · Android preview](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/tree/8a3cf5b47f87577faa466cc3b9e4e08d8c993560)** connected the guide, calendar, character editor and pixel-art scenes.
- **1.0.1** fixed demo sign-in after an Android 15 test exposed a password check on first use. [Read the 1.0.1 release notes](docs/releases/1.0.1.md).
- **2.0.0** put today’s task first on the home screen after the classmate trial. Users can preview a rainy-day alternative, try on a complete outfit and see why a booking slot is unavailable.
- **2.0.1** restores separate drafts when users switch careers, including plans with a zero budget. Returning from a practice booking restores the original observation and notes.

<p align="center">
  <img src="docs/images/baseline-home.png" width="25%" alt="Version 1.0.1 home screen emphasizing a conversation with the guide">
  &nbsp;
  <img src="docs/images/emulator-compare.png" width="25%" alt="Version 2.0.0 viewfinder comparing three lighting directions">
  &nbsp;
  <img src="docs/images/emulator-difference.png" width="25%" alt="Version 2.0.0 rainy-day preview comparing the original and shorter tasks">
</p>

*Left to right · Home in 1.0.1, lighting comparison in 2.0.0, and the 2.0.0 rainy-day preview.*

## Documents

| Document | Read | Download | Contents |
| --- | --- | --- | --- |
| **Final application business plan** | [PDF](docs/ParallelMe-Business-Plan.pdf) | [Word](docs/ParallelMe-Business-Plan.docx) | 15 pages covering the product, evidence, proposed pilot, host capacity and financial scenarios. |
| **Software design document** | [PDF](docs/ParallelMe-Software-Design.pdf) | [Word](docs/ParallelMe-Software-Design.docx) | 20 pages covering requirements, architecture, interface, engineering, tests and user experience. |
| **Original concept plan** | [Read online](docs/read/business-plan.md) | [Download PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/Parallel_Me_Business_Plan.pdf) | Historical proposal, 34 pages. See the final business plan above for current assumptions. |
| **Classmate feedback** | [Read online](docs/read/feedback.md) | [Download PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/docs/ParallelMe-Feedback-2.0.1.pdf) | 15 classmates, 28 suggestions and the decisions behind each change. |
| **Huawei cloud compatibility** | [Read online](docs/read/compatibility.md) | [Download PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/docs/ParallelMe-Cloud-Compatibility-2.0.1.pdf) | All eight devices passed on 18 December 2026. Pages 2–4 show the Huawei console and pages 7–8 show the warnings. |

## Testing and feedback

We implemented 16 priority changes and seven extensions from the classmate trial. Five ideas remain for later. All 68 local Android checks passed. [See the test results and remaining device checks](ParallelMe/Verification.md).

Huawei flagged three possible blank screens on two phones. One black frame appeared between launcher screens on Honor Play4T. The two white frames on Honor 30 Pro+ showed the system image search controls. We kept 2.0.1 because the captures did not establish a persistent failure inside the app.

The classmate trial helped us refine the interface. We still need to test with our intended audience of adults aged 40 to 55.

## Project archive

[Archive and checksums](docs/Archive.md) · [Project discussion and decisions](docs/Project-Discussion.md)

| Phase | Presentation | Project materials |
| --- | --- | --- |
| 1 · Concept | [Phase 1 slides (PPTX)](Parallel_Me_Presentation.pptx?raw=true) | [Original business plan](docs/read/business-plan.md) |
| 2 · Interaction design | [Phase 2 slides (PPTX)](Parallel_Me_Phase2_Presentation.pptx?raw=true) | [Download the browser prototype (HTML)](Parallel_Me_Phase2_Demo.html?raw=true) · [Design video (MP4, 02:52)](Parallel_Me_Phase2_Demo.mp4?raw=true) |
| 3 · Android | [Phase 3 presentation (PPTX, 28 slides)](Parallel_Me_Phase3_Presentation.pptx?raw=true) | [Download the demo video (MP4, 34:18)](Parallel_Me_Phase3_Video.mp4?raw=true) · [Kotlin source and setup](ParallelMe/) · [16 pixel-art settings](docs/images/scenes.png) · [Updated interactive HTML](Parallel_Me_Interactive_Demo.html?raw=true) |

Download and open the updated HTML in a browser. Reloading resets the demo. Use the Android app for persistent accounts and device services.

The Android app uses Jetpack Compose, Room and DataStore. The guide works offline with optional model support. Community interactions stay on one installation. Visits, agreements, payments and insurance are classroom simulations.

## Team

Mobile App Development Course · Aberdeen · Group 11

[Jinpeng He](https://github.com/r00cKet-05) (team lead) · [Peixi Wu](https://github.com/ixiep0310) · [Jun Li](https://github.com/LEZHUN01)
