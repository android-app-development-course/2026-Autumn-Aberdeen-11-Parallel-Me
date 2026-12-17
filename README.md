# Parallel Me | Life Exploration Lab

*Before you change your life, try another one.*

What could you learn about photography with four hours a week and ¥300? In **Parallel Me**, Lin Yue starts with a cup and half an hour. She can compare three kinds of light, see what rain would change, then decide which activity deserves a spot on her calendar.

**Android 2.0.1** · Android 8.0 or later · Simplified Chinese · Offline demo available

[Download the cloud-tested 2.0.1 APK](downloads/ParallelMe-2.0.1-release.apk?raw=true) · [Choose an upgrade](ParallelMe/README.md#install-on-a-computer) · [Installation and source](ParallelMe/README.md)

[1.0.1 version page](docs/releases/1.0.1.md) · [Classmate feedback and design decisions (PDF)](docs/ParallelMe-Feedback-2.0.1.pdf) · [Cloud compatibility (PDF)](docs/ParallelMe-Cloud-Compatibility-2.0.1.pdf) · [Test details](ParallelMe/Verification.md)

<p align="center">
  <img src="docs/images/candidate-upgrade.png" width="28%" alt="Lin Yue's home page after an upgrade, with today's observation task">
  &nbsp;
  <img src="docs/images/candidate-face.png" width="28%" alt="Adjusting the avatar's face and hair">
  &nbsp;
  <img src="docs/images/candidate-booking.png" width="28%" alt="Selecting a visit with unavailable times labelled">
</p>

*Android 17 emulator, version 2.0.1. This profile has reached its second day. A new demo starts with the photography exercise.*

## Try one decision

1. **Open the demo.** Install on an Android device or drag the APK onto an Android Studio emulator. Choose the demo link under the login form. The first task asks you to compare light for 30 minutes.
2. **Look at the same cup three ways.** Start the rehearsal and advance to scene three. Compare front, side and back lighting in the simulated viewfinder. Choose a shot to carry into your reflection.
3. **Make it rain.** Preview the rainy-day option and return home. The task still takes 30 minutes. Confirm the change and the guide, home screen and calendar switch together to a 15-minute window exercise. You can undo it.
4. **Plan tomorrow.** Save a next step in your reflection. Edit it later and update the existing task without losing a time or date you set by hand.

The photography exercise uses three pre-rendered images. It requires neither a camera nor a model service. You can also explore coffee making and content creation, keep separate drafts and spend earned gems on clothes for your character.

> **Keep your progress.** The cloud-tested build matches our archived 1.0.x signing certificate. A separate team build uses a different key. For a build from another computer, use a separate emulator if the signature differs. Uninstalling erases local profiles.

## How the app changed

### 1.0.0 → 1.0.1 · Getting through the door

The [first Android preview](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/tree/8a3cf5b47f87577faa466cc3b9e4e08d8c993560) connected the guide, a calendar, pixel-art scenes and an avatar editor. Then an Android 15 emulator exposed a first-use bug. A password check rejected the demo account before anyone could try the app. [Version 1.0.1](docs/releases/1.0.1.md) separated demo access from personal account passwords. We checked first use, repeat login and a cold restart.

### 2.0.0 · Putting today's task first

The team collected feedback from **15 classmates** and grouped it into **28 suggestions**. The [feedback register (PDF)](docs/ParallelMe-Feedback-2.0.1.pdf) links each anonymous participant to the original issue, the team’s decision and a way to check the change. It records 16 priority changes, seven extensions and five ideas for later. The entries are team summaries in Chinese, with an English index.

<p align="center">
  <img src="docs/images/baseline-home.png" width="26%" alt="1.0.1 home page offering a conversation with the guide">
  &nbsp;
  <img src="docs/images/emulator-compare.png" width="26%" alt="2.0.0 comparison of three lighting directions">
  &nbsp;
  <img src="docs/images/emulator-difference.png" width="26%" alt="2.0.0 preview of a shorter rainy-day exercise">
</p>

*From left to right, the 1.0.1 home screen and two 2.0.0 rehearsal decisions. All three are emulator captures.*

- **P01 and P04** helped connect the first task to the guide and calendar. Trying an alternative now leaves the original plan intact until the user confirms it.
- **P05 and P06** led to finer face and hair controls, a temporary reference photo and one total for an outfit before spending gems.
- **P08 and P09** raised scheduling and consent questions. Simulated visits now check host and staff availability and preserve previous agreement records.
- **P11 and P12** prompted limits on first messages between local profiles and a way to turn a reflection into tomorrow’s task.

### 2.0.1 · Keeping context when switching screens

Changing careers now restores each draft, including a zero budget, earlier messages and unsaved goals. From a completed observation, the next practice uses its own task duration. Going back returns to the observation and its notes. [See the checks and remaining device coverage](ParallelMe/Verification.md).

## Cloud compatibility

On 18 December 2026, **all eight devices passed** Huawei Cloud Testing with the signed 2.0.1 Release. The run took 14 minutes and 9 seconds. The console flagged three possible blank screens on two devices. One black frame came between two launcher images on Honor Play4T. The two white frames on Honor 30 Pro+ showed the image picker’s search field and Back button. We kept 2.0.1 because the captures did not establish a persistent failure inside the app. [Read the device results (PDF)](docs/ParallelMe-Cloud-Compatibility-2.0.1.pdf).

## Project archive

| Phase | Focus | Materials |
| --- | --- | --- |
| 1 · Concept | Exploring postponed ambitions alongside work and family | [Business plan](Parallel_Me_Business_Plan.pdf) · [Presentation](Parallel_Me_Presentation.pptx) |
| 2 · Interaction design | Walking through the proposed flow in a browser | [HTML prototype](Parallel_Me_Phase2_Demo.html) · [Presentation](Parallel_Me_Phase2_Presentation.pptx) |
| 3 · Android | Kotlin, Jetpack Compose, Room and DataStore | [Source](ParallelMe/) · [Character studies](docs/images/characters.png) · [Pixel-art settings](docs/images/scenes.png) |

Download the Phase 2 HTML file and open it in a browser to revisit the prototype. Our original audience hypothesis concerned adults aged 40 to 55. The classmate feedback helps us improve the interface. We have yet to test the concept with that intended audience.

## What stays on the device

The local guide works offline. An optional computer-hosted model can suggest exercises. Community features run between profiles on the same installation. Visits, agreements, payments and insurance are classroom simulations. Use fictional details. The project includes no production accounts, real bookings or model weights.

## Team

Mobile App Development Course · Aberdeen · Group 11

- **Jinpeng He** · Team lead · [r00cKet-05](https://github.com/r00cKet-05)
- **Peixi Wu** · [ixiep0310](https://github.com/ixiep0310)
- **Jun Li** · [LEZHUN01](https://github.com/LEZHUN01)
