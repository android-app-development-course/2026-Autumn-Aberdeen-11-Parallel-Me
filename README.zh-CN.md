# Parallel Me · 平行人生实验室

[English](README.md) · **简体中文**

*先试试另一种生活，再决定要不要改变。*

平行人生实验室让你在照顾好当下生活的同时，试一试曾经向往的另一种可能。从摄影、咖啡制作或内容创作开始，推演平常的一天，亲手完成一件小事，再决定哪些体验值得带回自己的日常。

**Android 2.0.1** · 支持 Android 8.0 及以上版本 · 简体中文界面 · 支持离线演示

[下载云测版 APK · 2.0.1](downloads/ParallelMe-2.0.1-release.apk?raw=true) · [安装与升级](ParallelMe/README.md#install-on-a-computer) · [从源码构建](ParallelMe/README.md#build-from-source) · [项目文档](#项目文档) · [测试与反馈](#测试与反馈) · [演示文稿与视频](#项目归档)

[下载新版离线 HTML](Parallel_Me_Interactive_Demo.html?raw=true) · [源码 ZIP](downloads/ParallelMe-Android-Source.zip) · [完整归档目录](docs/Archive.md)

<p align="center">
  <img src="docs/images/candidate-upgrade.png" width="27%" alt="首页显示林悦接下来的摄影观察任务">
  &nbsp;
  <img src="docs/images/candidate-face.png" width="27%" alt="调整角色脸型和发型的编辑界面">
  &nbsp;
  <img src="docs/images/candidate-booking.png" width="27%" alt="预约页面标明可选时段及不可选的原因">
</p>

*以上为 2.0.1 在 Android 17 模拟器上的截图。左图展示林悦第二天的计划，新演示账号会从第一天的摄影练习开始。*

## 体验一次摄影任务

1. **给自己留出 30 分钟。** 在手机上安装 APK，或将它拖入已启动的 Android Studio 模拟器。打开应用，点击登录框下方的「使用演示账号」，首页会显示林悦的第一项任务「找出三种摄影用光」。
2. **给同一只杯子拍三张照片。** 点击「开始推演」，进入第三幕的取景框，比较顺光、侧光和逆光下杯沿的亮边与桌面的阴影。选一张带入复盘。取景框使用三张内置图片，离线也能体验。
3. **看看下雨会改变什么。** 选择雨天方案，先点「仅预演」，日历仍保留原来的 30 分钟。点击「同步到计划」后，首页、向导和日历会一起改为 15 分钟的窗边练习。撤销即可恢复原计划。

> **升级前请注意**　先按[安装指南](ParallelMe/README.md#install-on-a-computer)核对安装包签名。卸载应用会清除本机的账号和进度。

## 衣橱与宝石

从 14 款发型和 6 种脸型中选出喜欢的组合，再微调脸部比例。上衣、下装和配饰可以搭配试穿，确认整套造型后才会扣除宝石。

![用应用的角色绘制功能生成的 16 套造型，展示不同的发型、服装与配饰](docs/images/wardrobe-16.png)

*用角色编辑器搭配出的 16 套造型。*

每完成一项每日任务可获得 50 颗宝石。试穿「海盐条纹」上衣和「浅蓝牛仔」长裤，整套共需 110 颗宝石。新演示账号有 200 颗宝石，取消试穿余额不变，确认兑换后还剩 90 颗。已经拥有的衣物可以反复穿搭。

## 版本演进

- **[1.0.0 · Android 初版](https://github.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/tree/8a3cf5b47f87577faa466cc3b9e4e08d8c993560)**　将探索向导、日历、角色编辑器和像素场景串联起来。
- **1.0.1**　修复 Android 15 测试中发现的首次演示登录失败问题，演示账号不再触发个人密码校验。[查看 1.0.1 版本说明](docs/releases/1.0.1.md)
- **2.0.0**　根据同学试用反馈，把今日任务放到首页最醒目的位置，增加雨天预演、整套试穿及不可预约原因提示。
- **2.0.1**　切换职业时分别保留草稿，预算设为零也能正确恢复。从实践预约页返回后，仍能看到原来的观察记录和心得。

<p align="center">
  <img src="docs/images/baseline-home.png" width="25%" alt="1.0.1 首页主要引导用户与探索向导对话">
  &nbsp;
  <img src="docs/images/emulator-compare.png" width="25%" alt="2.0.0 取景框对比同一只杯子的三种用光">
  &nbsp;
  <img src="docs/images/emulator-difference.png" width="25%" alt="2.0.0 雨天预演对比原任务与替代方案">
</p>

*从左至右依次为 1.0.1 的首页、2.0.0 新增的用光对比和雨天预演。*

## 项目文档

| 文档 | 阅读 | 下载 | 内容 |
| --- | --- | --- | --- |
| **应用商业计划（英文）** | [PDF](docs/ParallelMe-Business-Plan.pdf) | [Word](docs/ParallelMe-Business-Plan.docx) | 15 页，结合实际产品与测试结果重估广州试点、接待容量与财务情景。 |
| **软件设计文档（英文）** | [PDF](docs/ParallelMe-Software-Design.pdf) | [Word](docs/ParallelMe-Software-Design.docx) | 20 页，涵盖需求、架构、界面、技术、测试和用户体验。 |
| **第一阶段商业计划原稿** | [在线阅读](docs/read/business-plan.md) | [下载 PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/Parallel_Me_Business_Plan.pdf) | 原始构想，共 34 页。现行试点与财务假设见上方应用商业计划。 |
| **同学试用反馈** | [在线阅读](docs/read/feedback.md) | [下载 PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/docs/ParallelMe-Feedback-2.0.1.pdf) | 汇总 15 名同学的 28 条建议，记录每项改动的依据。 |
| **华为云兼容性测试报告** | [在线阅读](docs/read/compatibility.md) | [下载 PDF](https://raw.githubusercontent.com/android-app-development-course/2026-Autumn-Aberdeen-11-Parallel-Me/main/docs/ParallelMe-Cloud-Compatibility-2.0.1.pdf) | 2026 年 12 月 18 日，8 台设备全部通过。第 2–4 页为平台截图，第 7–8 页为告警复核。 |

## 测试与反馈

团队已落实 16 项优先改进和 7 项扩展功能，另有 5 项建议留待后续评估。68 项本地 Android 检查全部通过。[查看测试结果与待验证项目](ParallelMe/Verification.md)

华为云测试在两台设备上共标记了 3 次疑似黑白屏。荣耀 Play4T 的黑帧前后均为系统桌面，荣耀 30 Pro+ 的两张白色画面都能看到系统选图器的搜索栏和返回键。现有截图未能确认应用内出现持续空白，因此团队保留了 2.0.1 版本。

同学试用帮助我们改进了操作流程。产品最初面向 40 至 55 岁的成年人，仍需邀请这个年龄段的用户验证实际需求。

## 项目归档

[归档目录与校验信息](docs/Archive.md) · [项目讨论与决策记录](docs/Project-Discussion.md)

| 阶段 | 演示文稿 | 项目材料 |
| --- | --- | --- |
| 第一阶段 · 产品构想 | [第一阶段 PPTX](Parallel_Me_Presentation.pptx?raw=true) | [初始商业计划书](docs/read/business-plan.md) |
| 第二阶段 · 交互设计 | [第二阶段 PPTX](Parallel_Me_Phase2_Presentation.pptx?raw=true) | [下载浏览器原型（HTML）](Parallel_Me_Phase2_Demo.html?raw=true) · [界面演示视频（MP4，02:52）](Parallel_Me_Phase2_Demo.mp4?raw=true) |
| 第三阶段 · Android 实现 | [第三阶段 PPTX（28 页）](Parallel_Me_Phase3_Presentation.pptx?raw=true) | [下载演示视频（MP4，34 分 18 秒）](Parallel_Me_Phase3_Video.mp4?raw=true) · [Kotlin 源码与配置](ParallelMe/) · [16 个像素场景](docs/images/scenes.png) · [新版 HTML 交互演示](Parallel_Me_Interactive_Demo.html?raw=true) |

下载新版 HTML 后用浏览器打开。页面状态只在本次演示中保留，刷新后重置。持久化账号与设备服务请在 Android 应用中体验。

应用采用 Jetpack Compose、Room 和 DataStore。探索向导可离线运行，也可选接模型服务。社区互动仅限同一安装中的本地账号。职业体验预约、协议、支付和保险均为课程模拟。

## 团队

移动应用开发课程 · Aberdeen · 第 11 组

[Jinpeng He](https://github.com/r00cKet-05)（组长） · [Peixi Wu](https://github.com/ixiep0310) · [Jun Li](https://github.com/LEZHUN01)
