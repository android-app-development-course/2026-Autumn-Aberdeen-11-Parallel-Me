# Parallel Me project discussion and decision record

[Archive](Archive.md) / [Business plan](ParallelMe-Business-Plan.pdf) / [Software design](ParallelMe-Software-Design.pdf)

This retrospective summarises the decisions behind the product. It draws on the original plan, the design prototype, the group’s account of its working process, the presentations and the verification records. It contains no private conversations or reconstructed quotations.

## Choosing the problem

The initial brief asked how people could revisit an ambition they had set aside without first giving up their jobs or other commitments. The three contributors considered that brief together and chose the project by a show of hands. Research into user needs and comparisons with adjacent products informed the [original plan](../Parallel_Me_Business_Plan.pdf).

A job title or a video can make a different life appealing. The product needed to reveal ordinary work as well. Coffee making, photography and content creation offered repeatable activities that a person could try on a small budget. A decision to pause or keep an activity as a hobby remains a useful outcome.

## Making the experience understandable

The contributors agreed on the navigation and visual direction together. Two implemented the interface prototype. The presentation and walkthrough then used the resulting screens to explain the flow. The [design slides](../Parallel_Me_Phase2_Presentation.pptx) and [browser prototype](../Parallel_Me_Phase2_Demo.html) preserve that work.

The Android implementation kept five destinations. It moved the next unfinished task into the home card because the earlier invitation to chat remained prominent even when a plan already existed. The guide, home screen and calendar now read the same task. The [interaction demo](../Parallel_Me_Interactive_Demo.html) illustrates this decision in a browser.

## What changed after the trial

| Question | Decision | How the change was checked |
| --- | --- | --- |
| Can someone try an alternative without losing a plan? | Separate the rainy-day preview from confirmation. Keep undo available until a newer edit changes the task. | Preview leaves 30 minutes, confirmation shows 15 and undo restores 30. A separate test protects a newer 40-minute edit. |
| What happens when a learner revisits an interest? | Keep draft goals and messages separate by career. | Switching back to photography restores two weekly hours and a zero budget. |
| Can a new practice visit displace an earlier observation? | Give the new draft and saved observation separate identities. | Going back restores the original receipt and note. Practice and observation estimates remain distinct from a two-hour booking. |
| Can a shared device expose a private reflection? | Store the reflection privately. Require explicit sharing of a separate post and a separate choice for its photo. | Switching accounts does not transfer guide permission. A block prevents either person from sending further messages. |
| How should a scheduling conflict resolve? | Check the visitor, host and coordinator in the same local transaction. | Only one account can claim a contested slot. A failed change leaves the prior booking intact. |

The [feedback register](ParallelMe-Feedback-2.0.1.pdf) groups 28 suggestions from 15 people. Sixteen priorities and seven extensions were implemented within the prototype. Real-time 3D scenes, reconstructed avatars, hands-free VR, cross-device messaging and real visit fulfilment remain proposals.

## From implementation to verification

The Android developer handed over the working app. The trial coordinator consolidated feedback and revised the experience. The compatibility check then used a signed package, and the presenter used the agreed demonstration sequence. The [final slides](../Parallel_Me_Phase3_Presentation.pptx), especially slides 23 and 24, record the division of work and the shared rain check.

The [host-side log](android-tests-2.0.1.txt) contains 68 passed Android checks. The [cloud report](ParallelMe-Cloud-Compatibility-2.0.1.pdf) records eight pass verdicts and three screen warnings on two phones. Nine captures did not establish a sustained freeze. The [separate emulator check](Android17-run.txt) verified picker cancellation and rotation with the same signed package. Repeating the transitions on the two affected models remains open.

## Reconciling the business plan with the product

The early proposal treated coordinated visits as a future business. The shipped digital activities are free. The Android app models agreements, payments and visits locally. The final plan therefore treats real attendance and payment as unanswered commercial questions.

The first two months of the proposed pilot cover interviews, preparation and digital tasks. With six hosts offering two one-person slots each, only 12 visits could take place in the third month. The revised proposal evaluates 30 completed visits after six months and reports a separate first-week digital target. Actual sales and attendance still need to be measured.
