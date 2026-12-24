# Parallel Me project archive

[English overview](../README.md) / [中文项目说明](../README.zh-CN.md) / [File checksums](SHA256SUMS.txt)

Parallel Me helps people explore an interest without giving up existing responsibilities. The Android app is the implemented product. The HTML files illustrate different stages of the interface.

## Software

| Deliverable | Location | Use |
| --- | --- | --- |
| Source | [Browse the Android Studio project](../ParallelMe/) or [download the source ZIP](../downloads/ParallelMe-Android-Source.zip) | Extract first, then open the folder containing `settings.gradle.kts`. The ZIP includes the Gradle wrapper, app, tests, schemas, optional guide and rendering tool. |
| Installer | [Signed Android APK used in cloud testing](../downloads/ParallelMe-2.0.1-release.apk?raw=true) | Use a clean emulator for a new demonstration. For existing profiles, read the [installation guide](../ParallelMe/README.md) before choosing a package. |
| Verification | [Build and verification record](../ParallelMe/Verification.md) | Covers signing, limits of the test runs and outstanding checks. |

## Final English documents

| Document | Read | Editable copy |
| --- | --- | --- |
| Parallel Me Application Business Plan | [PDF, 15 pages](ParallelMe-Business-Plan.pdf) | [Word](ParallelMe-Business-Plan.docx) |
| Parallel Me Software Design Document | [PDF, 20 pages](ParallelMe-Software-Design.pdf) | [Word](ParallelMe-Software-Design.docx) |

The final business plan supersedes the assumptions in the original proposal for current planning. The historical plan below stays available to show how decisions changed.

## Development record

| Stage | Presentation | Video and other work |
| --- | --- | --- |
| Concept | [22 slides](../Parallel_Me_Presentation.pptx) | [Original business plan, 34 pages](../Parallel_Me_Business_Plan.pdf). The concept stage used slides and a plan. No separate recording is included. |
| Interface design | [21 slides](../Parallel_Me_Phase2_Presentation.pptx) | [Design walkthrough, 02:52](../Parallel_Me_Phase2_Demo.mp4) and [original HTML prototype](../Parallel_Me_Phase2_Demo.html). The MP4 is the media embedded in slide 19. |
| Android application | [28 slides](../Parallel_Me_Phase3_Presentation.pptx) | [Full walkthrough, 34:18](../Parallel_Me_Phase3_Video.mp4), [updated interactive HTML](../Parallel_Me_Interactive_Demo.html) and [project discussion](Project-Discussion.md). |

Download the HTML file and open it locally in a browser. The updated demo has no network dependency. Reloading clears its temporary state. The Android app has its own account storage and device integrations.

## Testing and feedback

- [Participant feedback and decisions](ParallelMe-Feedback-2.0.1.pdf) cover 15 participants and 28 suggestions.
- [Android case log](android-tests-2.0.1.txt) records 68 checks across 16 test classes.
- [Huawei compatibility report](ParallelMe-Cloud-Compatibility-2.0.1.pdf) lists eight device verdicts and the three screen warnings.
- [Android emulator log](Android17-run.txt) records installation, picker cancellation and rotation using the tested APK.

The checksum list uses repository-root paths. It covers the application files and primary submission artifacts. The reports distinguish automated checks, participant feedback and device testing.
