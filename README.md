# Parallel Me | Life Exploration Lab

*Before you change your life, try another one.*

What could you learn about working as a photographer with four hours a week and a budget of ¥300? **Parallel Me** turns a career you are curious about into a short, editable plan. Try a day in a pixel-art world, change one decision, then see what you would actually do with the time you have.

**Phase 3 · Android preview 1.0.1** · Android 8.0+ · Simplified Chinese interface

[Download the preview APK (11.4 MiB)](downloads/ParallelMe-1.0.1.apk?raw=true) · [Run or build the app](ParallelMe/README.md) · [Verification notes](ParallelMe/Verification.md)

![The home screen, avatar editor and a morning scene in a photographer's day](docs/images/parallel-me.png)

*Android UI renders from the automated walkthrough. The demo account follows Lin Yue as she explores photography in Guangzhou.*

**Update for 1.0.0 users.** Install 1.0.1 over the previous preview to fix first-time demo login on Android. The two distributed APKs use the same signing key. Existing local progress is preserved.

## One decision changes the day

1. **Choose a direction.** Try photography, coffee making or content creation. Set a goal, a weekly time allowance and a budget. Review the draft before adding tasks to the calendar.
2. **Rehearse a day.** Step through the morning, work and reflection scenes. In the demo photography task, choose the rainy-day option. The calendar now asks you to spend 15 minutes observing reflections through a window.
3. **Try something small.** Complete a task, earn gems and change your character's outfit. Explore a host profile or rehearse an observation visit before planning a practice session.
4. **Look back.** Record what you enjoyed, what felt difficult and what you would try next. Keep the reflection private or write a separate entry for the on-device community demo.

The original audience hypothesis focused on adults aged 40 to 55 revisiting ambitions alongside work and family commitments. Whether this approach helps them make better decisions remains a question for user research.

## From concept to Android

| Phase | What changed | Project materials |
| --- | --- | --- |
| 1 · Concept | We started with a question about postponed ambitions and proposed a journey from reflection to a small experiment. | [Business plan](Parallel_Me_Business_Plan.pdf) · [Presentation](Parallel_Me_Presentation.pptx) |
| 2 · Interaction design | A browser prototype let us walk through the proposed experience and discuss how the screens fit together. | [HTML prototype](Parallel_Me_Phase2_Demo.html) · [Presentation](Parallel_Me_Phase2_Presentation.pptx) |
| 3 · Working preview | We built a native Kotlin and Jetpack Compose app. Decisions update saved tasks, outfits persist between sessions and the guide can run offline. | [Android project](ParallelMe/) · [Test coverage](ParallelMe/Verification.md) |

To revisit Phase 2, download the HTML file and open it in a browser.

### Designing a character and a place

The avatar editor pairs **14 hairstyles** with **six face shapes**. Small choices such as a hair clip, glasses or a different expression help distinguish characters at phone size. The rehearsal uses **16 pixel-art settings** with changing light, weather and workspaces.

![Pixel-art settings including a studio, coffee counter, a rainy street and a bedroom at night](docs/images/scenes.png)

[View 15 character combinations](docs/images/characters.png)

## What the preview can do

- **On the device.** A rule-based guide works without a service. Room stores local accounts and progress. DataStore keeps device preferences. The demo account shares progress on the same installation.
- **With a model.** An optional computer-hosted Qwen model selects a practice exercise and a reflection prompt. The app checks time and budget constraints. The source also includes an optional remote model adapter. No model weights or API keys are required for the basic walkthrough.
- **Simulated services.** Community posts, hosts, bookings, membership, payments and signing are local demonstrations. There are no live hosts, transactions, insurance policies or cross-device accounts. Use fictional details for testing.

The current build passed **22 Android-side automated tests** and **five guide tests**. The Android UI was exercised with Robolectric on API 35. Physical devices, compatibility testing and participant feedback are still pending. [Read the test conditions and open questions](ParallelMe/Verification.md).

## Team

Mobile App Development Course · Aberdeen · Group 11

- **Jinpeng He** · Team lead · [r00cKet-05](https://github.com/r00cKet-05)
- **Peixi Wu** · [ixiep0310](https://github.com/ixiep0310)
- **Jun Li** · [LEZHUN01](https://github.com/LEZHUN01)
