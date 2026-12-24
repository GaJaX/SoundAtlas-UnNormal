# 编译和测试不正常声境 3.1.1

包名 app.soundatlas.ruckus，最低 API 29，目标 API 36。原生 Java 加 AudioTrack，没有 JNI、WebView 和网络权限。能和声境、旧的不正常声境同时装。

## 编译

要有 JDK 17 以上、zip、Android SDK Platform 36 和 Build Tools 36。不用 Gradle。在仓库根目录运行：

```bash
export PATH="$ANDROID_HOME/build-tools/36.0.0:$PATH"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
export KEYSTORE="$HOME/ruckus.p12"
read -rs -p 'Keystore password ' STOREPASS; export STOREPASS
# 只有第一次、要建自己的签名时才跑下一行
keytool -genkeypair -keystore "$KEYSTORE" -storepass:env STOREPASS -alias ruckus -keyalg RSA -keysize 3072 -validity 10000 -dname CN=SoundAtlas-UnNormal
bash build.sh
unset STOREPASS
```

产物是 `build/UnNormal.apk`。仓库里没有签名密钥；自己签的包和发布版签名不同，得先卸载再装。

## 发布版的签名

3.0 起，声境和不正常声境共用一把新钥匙，跟更早的发布版不是同一把。证书指纹（SHA-256）：

```
a25af85839e2f6c118382b041d7e455e9feaf78f3d551dcec9066530831ef567
```

用 `apksigner verify --print-certs` 看下载来的包，指纹对得上才是这里发布的。

## 源码怎么分

| 文件 | 管什么 |
| --- | --- |
| `src/Stage.java` | 声音引擎，纯 Java，不碰界面，电脑上就能跑 |
| `src/Loud.java` | 每段录音每一刻有多响，画面照着张嘴 |
| `src/Main.java` | 播放会话、音频焦点、存取 |
| `src/Show.java` | 整个屏幕：手势、名字、抽屉、乱飞的海鸥 |
| `src/Act.java` | 五个场景各自的戏 |
| `src/Props.java` `src/Ground.java` | 道具和地面 |
| `kit/` | 跟[声境](https://github.com/GaJaX/SoundAtlas-Normal)共用的控件，两边一模一样，改一边要同步另一边 |

## 声场与验证

- src/Stage.java 为纯 Java 引擎。每 240 帧更新一次角色。五种场景各有五个阶段，带时距抖动。闹度控制推进速度及港口附加应答概率。位置驱动等功率声像、距离衰减和低通，远的那只耳朵最多晚 0.3 毫秒；底声左右各取同一条录音的不同段；末端左右交叉延迟模拟反射。固定 16 个声部。环境交叠换段，角色带淡入淡出，主音量和空间增益平滑。主音量走 0.61 次方曲线，软限幅低于 22000/32768。
- src/Main.java 负责会话与音频焦点。素材只按当前场景加载。独立工作线程串行混音，停止时令旧会话失效并暂停和清空 AudioTrack。
- 运行 bash check.sh，JDK 17 即可。每场景固定随机种子 2026，默认闹度 54%、主音量 29%，纽约开启演绎粗口。每段 60 秒，输出 build/0.raw 至 4.raw，顺序为海港、森林、纽约、菜场、片场。格式为 24 kHz、16 位有符号小端、双声道。试听 MP3 尾部另作 0.5 秒淡出。
- results.txt 记录引擎输出，单位 dBFS。quiet 为双声道 10 ms 帧 RMS 小于 58/32768 的比例，>=3 voices 含底声和交叉淡化，repeats 为相邻事件使用相同片段且起点位于同一秒的次数，不等同于主观重复感。测试另含一分钟满闹度、满主音量、拖动和删除压力测试，最后验证静音归零。离线测试无法检测设备掉帧、实际耳机音量或主观听感。
- 可用 ffplay -f s16le -ar 24000 -ac 2 build/0.raw 试听。请先降低设备音量。

## 录音与许可

逐个 PCM 文件的作者、来源与许可见 assets/CREDITS.txt，应用里从「混音 → 录音署名」进。所有文件是剪辑与调整后的单声道片段。沿用的自然声和鸟叫从公开 Normal 快照的分离字节差分音频还原，并由 48 kHz 重采样至 24 kHz。其余现场和演绎片段来自原型录音包。所有片段经高通和电平调整，运行中会变速、截取、叠加、空间滤波。保留 CC BY 4.0 署名和许可链接。

纽约以 olofgud 和 blaukreuz 的时代广场实录为底，车辆、鸣笛另叠，Kodack 的英语喊话为单独演绎。昆明来自 1980793749 的普吉市场实录，分段模拟摊位，不主张能识别每个摊位或具体对白。片场只用风、雨和降调雷声。无真实战事素材。

## 补充测试

test/Behavior.java 使用另一随机种子 777，关闭粗口，每个场景分别渲染低闹度 12% 和高闹度 96% 各一分钟，检查阶段顺序、坐标范围、纽约禁用演绎声、事件数变化和满载丢声。实际次数在 results.txt 末尾。

3.1 起比 2.0 响约 12 dB，底声分了左右；出场顺序和次数跟 2.0 一样。试听 MP3 按 3.1 重新渲染。

界面另在电脑上查过：五个场景静着和开播时，360×800、390×844、412×915 三种屏幕上名字不叠、不压图、不出屏；小到 320×640，停止键不被压，抽屉都打得开、滑得到底；换场景、拖放、钉住、请走、收拾、抽屉都走过一遍。真机只在一台手机上试过，没查过耗电、发热和读屏。
