<div align="center">
  <img src="docs/cover.webp" alt="不正常声境：海港、森林、菜场" width="100%">
</div>

# 不正常声境 · SoundAtlas UnNormal

[声境](https://github.com/GaJaX/SoundAtlas-Normal)让你放松，这个不。海鸥来抢你的薯条，圣诞树等着被锯，路口绿灯了也没人走得动。

An Android app that does the opposite of relaxing. Gulls after your fries, a jam that ignores the green light, a market haggling over spring onions. Offline.

| 海港 | 森林 | 纽约 | 菜场 | 片场 |
| :--: | :--: | :--: | :--: | :--: |
| <img src="docs/harbor.webp" width="160" alt="谁动了我的薯条"> | <img src="docs/forest.webp" width="160" alt="树的最后一个工作日"> | <img src="docs/newyork.webp" width="160" alt="绿灯也走不了"> | <img src="docs/market.webp" width="160" alt="老板，再送把葱"> | <img src="docs/set.webp" width="160" alt="导演说再来一条"> |

界面图由应用自己的绘制代码在电脑上跑出来，不是真机截图。

## 先听一下

先把音量调低。每段 60 秒，由应用里的混音代码直接渲染。

| 场景 | 声音 | 试听 |
| --- | --- | --- |
| 海港 | 一只领叫，几只接话，最后一起掠过窗边 | [MP3](samples/0-Harbor.mp3) |
| 森林 | 电锯加速，树倒下，林叶声再慢慢回来 | [MP3](samples/1-Forest.mp3) |
| 纽约 | 时代广场实录，叠上车流和喇叭。这段含英语粗口，是单独演的，应用里默认关着 | [MP3](samples/2-TimesSquare-Explicit.mp3) |
| 菜场 | 昆明普吉市场实录，按摊位拆开重排 | [MP3](samples/3-Kunming.mp3) |
| 片场 | 风、雨和放慢的远雷，搭出来的电影声景，没有战事录音 | [MP3](samples/4-Fiction.mp3) |

## 怎么玩

1. 点标题下面那行换场景，点「开播」。只想听听就点「听 15 秒」。
2. 拖一下，声音就从那边来。点开一个，可以钉住，也可以请走。乱了就点「收拾」。
3. 「闹度」往右推，事情越来越多。
4. 从小声开始，20 分钟自己停。拔耳机、切到后台，马上停。

## 安装

Android 10 以上，arm64，能和声境同时装。安装包在 [Releases](https://github.com/GaJaX/SoundAtlas-UnNormal/releases)。

目前放出来的是 2.0，还是旧界面。这里的源码是 3.0，还没在真机上完整试过，也还没发布。

从 2.0 换到 3.0 要先卸载旧版：3.0 起换了新的签名，手机不让直接盖着装。

## 源码和录音

原生 Java，没有 WebView，不联网。[怎么编、怎么测](docs/BUILD.md) · [音频测试结果](results.txt) · [每段录音的作者和许可](assets/CREDITS.txt)

数字和英文用 Geist 字体（SIL OFL 1.1，[许可](assets/OFL-Geist.txt)）。
