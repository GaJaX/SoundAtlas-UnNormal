<div align="center">
<img src="docs/cover.svg" alt="SoundAtlas UnNormal" width="100%">
<a href="https://github.com/GaJaX/SoundAtlas-UnNormal/releases/latest"><img alt="Download APK" src="https://img.shields.io/badge/Download-Android%20APK-ceff72?style=for-the-badge"></a>
<img alt="Android 10+" src="https://img.shields.io/badge/Android-API%2029%2B-253130?style=for-the-badge">
<img alt="Offline" src="https://img.shields.io/badge/Audio-Offline-253130?style=for-the-badge">
</div>

# SoundAtlas UnNormal · 不正常声境

**An offline anti-ASMR playground for Android.** Move the gulls, conduct a traffic jam, or try bargaining at a busy market.

[Normal](https://github.com/GaJaX/SoundAtlas-Normal) 让你放松。UnNormal 让你听听，刚买的薯条是怎么引来整个港口的海鸥的。

| 海港 · Harbor | 拖动定位 · Move | 纽约 · NYC | 混音 · Mix |
|:--:|:--:|:--:|:--:|
| <img src="docs/Harbor.png" width="205"> | <img src="docs/Drag.png" width="205"> | <img src="docs/TimesSquare.png" width="205"> | <img src="docs/Mix.png" width="205"> |

Android 10 模拟器运行截图。地图仅表示声音的相对位置。

## Five scenes · 每段试听 60 秒

请先调低设备音量。以下片段由应用的 Java 混音引擎离线渲染。

| 场景 | 声音 | MP3 |
|---|---|---|
| 海港 | 一只领叫，几只接话，最后一起掠过窗边 | [Harbor](samples/0-Harbor.mp3) |
| 森林 | 电锯加速、树木倒下，林叶声重新浮现 | [Forest](samples/1-Forest.mp3) |
| 纽约 | 时代广场实录叠加车流与鸣笛。试听含演绎英语粗口，应用默认关闭 | [Times Square · Explicit](samples/2-TimesSquare-Explicit.mp3) |
| 菜场 | 昆明普吉市场实录，摊位声分层重排 | [Kunming](samples/3-Kunming.mp3) |
| 虚构前线 | 风、雨和降调远雷构成的电影声景，无战事录音 | [Fiction](samples/4-Fiction.mp3) |

## Listen · 使用

1. 安装 [Releases](https://github.com/GaJaX/SoundAtlas-UnNormal/releases) 中的通用 APK。Android 10 及以上，支持 arm64-v8a，可与 Normal 并存。
2. 选场景，点「试听 15s」或「开播」。拖动声源固定位置，点选后可移除。调节闹度改变事件频率。
3. 应用启动时静音。主音量默认 29%，单次开播上限 20 分钟。按「立即停止」随时退出播放。数字限幅不能保证实际耳机声压。

## Build & credits

原生 Java / AudioTrack，离线运行。包名为 app.soundatlas.ruckus，minSdk 29，targetSdk 36。已完成模拟器交互验证和离线渲染测试，未验证 ARM64 真机听感。

[构建与测试](docs/BUILD.md) · [测试结果](results.txt) · [逐项录音作者与许可](assets/CREDITS.txt)
