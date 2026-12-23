# SoundAtlas · UnNormal 2.0

独立原生 Android 应用，包名 app.soundatlas.ruckus，API 29–36（最低 29，目标 36）。平台 Java 与 AudioTrack，不含 JNI 或 WebView，无网络权限。通用 APK 支持 arm64-v8a。与 Normal 和旧 UnNormal 并存。安装后点选场景，再点「试听 15s」或「开播」。切台沿用剩余时间，切到后台结束。试听转开播会开启一次完整会话。

地图是声场示意，中心小点为听者。白点是待命角色，深色点正在发声，点选后可移除，拖动固定位置，复位恢复全组。混音可调总音量、环境和两组角色，纽约另有默认关闭的英语粗口。低音量开始，数字限幅不能控制耳机的实际声压。单次开播最多 20 分钟，立即停止可清空输出缓冲。

## 构建

Linux、JDK 17、zip、Android SDK Platform 36 和 Build Tools 36.0.0。使用独立签名，源码不带密钥。将 Android SDK 目录设为 ANDROID_HOME，在仓库根目录 下运行。

```bash
export PATH="$ANDROID_HOME/build-tools/36.0.0:$PATH"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
export KEYSTORE="$HOME/ruckus.p12"
read -rs -p 'Keystore password ' STOREPASS
export STOREPASS
# 仅首次创建自己的签名时运行下一行
keytool -genkeypair -keystore "$KEYSTORE" -storepass:env STOREPASS -alias ruckus -keyalg RSA -keysize 3072 -validity 10000 -dname CN=SoundAtlas-UnNormal
bash build.sh
unset STOREPASS
```

产物为 build/UnNormal.apk。自签版本与交付 APK 的签名不同，无法直接覆盖安装。这里只用 Android SDK 命令行工具，无 Gradle 依赖。

## 声场与验证

- src/Stage.java 为纯 Java 引擎。每 240 帧更新一次角色。五种场景各有五个阶段，带时距抖动。闹度控制推进速度及港口附加应答概率。位置驱动等功率声像、距离衰减和低通，末端左右交叉延迟模拟反射。固定 16 个声部。环境交叠换段，角色带淡入淡出，主音量和空间增益平滑。软限幅低于 9000/32768。
- src/Main.java 负责原生视图、触控、会话与音频焦点。素材只按当前场景加载。独立工作线程串行混音，停止时令旧会话失效并暂停和清空 AudioTrack。
- 运行 bash check.sh，JDK 17 即可。每场景固定随机种子 2026，默认闹度 54%、主音量 29%，纽约开启演绎粗口。每段 60 秒，输出 build/0.raw 至 4.raw，顺序为海港、森林、纽约、菜场、前线。格式为 24 kHz、16 位有符号小端、双声道。试听 MP3 尾部另作 0.5 秒淡出。
- results.txt 记录引擎输出，单位 dBFS。quiet 为双声道 10 ms 帧 RMS 小于 58/32768 的比例，>=3 voices 含底声和交叉淡化，repeats 为相邻事件使用相同片段且起点位于同一秒的次数，不等同于主观重复感。测试另含一分钟满闹度、满主音量、拖动和删除压力测试，最后验证静音归零。离线测试无法检测设备掉帧、实际耳机音量或主观听感。
- 可用 ffplay -f s16le -ar 24000 -ac 2 build/0.raw 试听。请先降低设备音量。

## 录音与许可

逐个 PCM 文件的作者、来源与许可见 assets/CREDITS.txt，应用内从混音进入。所有文件是剪辑与调整后的单声道片段。沿用的自然声和鸟叫从公开 Normal 快照的分离字节差分音频还原，并由 48 kHz 重采样至 24 kHz。其余现场和演绎片段来自原型录音包。所有片段经高通和电平调整，运行中会变速、截取、叠加、空间滤波。保留 CC BY 4.0 署名和许可链接。

纽约以 olofgud 和 blaukreuz 的时代广场实录为底，车辆、鸣笛另叠，Kodack 的英语喊话为单独演绎。昆明来自 1980793749 的普吉市场实录，分段模拟摊位，不主张能识别每个摊位或具体对白。虚构前线只用风、雨和降调雷声。无真实战事素材。

## 补充测试

test/Behavior.java 使用另一随机种子 777，关闭粗口，每个场景分别渲染低闹度 12% 和高闹度 96% 各一分钟，检查阶段顺序、坐标范围、纽约禁用演绎声、事件数变化和满载丢声。实际次数在 results.txt 末尾。

APK SHA-256 为 706ba0b72436d7a891a007eec42c5cfd94eba58ee7a128a65b13922c2d62318d，签名方案 v3。该摘要用于核对本次发布文件，自签重建会产生不同摘要。
