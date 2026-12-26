# 赛博 EDC

[English](README.en.md) · [在线试玩 Demo](https://cyber-edc.xiaosang.cc/) · [下载 Android APK](https://github.com/holynova/cyber-edc/releases/tag/v0.6.3) · [GitHub](https://github.com/holynova/cyber-edc)

在屏幕上推一块磁吸滑块，经过每个档位时，手机会振动一下，扬声器同时发出一声轻响。赛博 EDC 把 17 款机械玩具装进 Android 手机，支持调节振动、切换单手布局、关闭音效和隐藏控件。网页能试玩其中 5 款，完整触感需要安装应用。

<img src="assets/screenshot.png" width="270" alt="Android 版磁吸推牌，停在第三档">

正式版 v0.6.3 支持 Android 8.0 及以上系统。下载后打开 APK，按系统提示安装。包名为 cc.xiaosang.edc.app，可以与旧测试版 cc.xiaosang.edc 并存。两者的参数分开保存。应用只申请振动权限，玩具和音效都可以离线使用。

[双手](docs/screens/v9/dual.png) · [单手](docs/screens/v9/one.png) · [专注](docs/screens/v9/focus.png) · [玩具箱](docs/screens/v9/gallery.png) · [手感](docs/screens/v9/tuning.png) · [界面评审](docs/ui-review.md)

[局域网测试包服务](scripts/lan/README.md) · [机械原理](docs/mechanisms.md) · [旋钮实验](docs/smart-dial.md)


手机扫码试玩或下载 APK

<img src="assets/qr.png" alt="Cyber EDC QR" width="150">

## 打开就玩

默认使用双手模式，首次启动显示磁吸推牌。左上角切换双手和单手，应用会记住握持模式和上次使用的玩具。双手时玩具居中，单手时玩具靠下，切换栏移到玩具上方。右上角四角图标可隐藏或恢复控制栏。

- 点方格或玩具名打开玩具箱。在玩具外的空白处横滑也能切换。空间充足时可点名称两侧的箭头。前五款依次是推牌、按键、陀螺、双簧和回拨转盘。
- 点玩具名右侧的橙色调节图标打开「手感」。首行显示当前玩具的选项与取值，点开纵向列表即可切换。推牌有 3、5、7、9 档，棘轮可以换向，滚轮可调齿距。
- 主振默认 40 ms，力度请求 100%。拖动可选 30–60 ms 的任意整数，也可以用加减键逐毫秒试。每款单独记忆。「恢复默认」重置当前玩具的脉宽和机构选项，推牌还会重置尾击。
- 三种旋钮分别占玩具箱的第 8、9、10 格。分档旋钮调整齿数，回弹旋钮调整回中时间，飞轮旋钮调整滑行秒数。升级时沿用对应的旧参数，原先停在跷板开关或已移除模式时回到分档旋钮。
- 双簧压机向下压，竖向弹簧滑块在上下两段弹簧间移动，也兼容左右拖动。扭簧拨杆可往两边拨。按住约 0.72 秒自动蓄满，也可手动拖动控制位移。松手后按所选次数往复衰减，途中能再次抓住。振动来自通过平衡点的时机，幅度随速度下降，接近静止时静音。触摸屏按位移和时长计算蓄力。
- 推牌可关尾击，按键可改变松手力度。双联齿轮的两个轮子都可以转。回拨转盘需顺时针拨再松开。栓笔下拉到槽底再右拨，向左解锁。
- 从「手感」进入「马达设置」可切换触感与媒体用途。Android 16 及以上设备开放可用频率范围和共振包络时可试用共振。显示值是发给系统的请求，系统会根据设备和设置调整实际输出。
- 「手感」中的「调试台」保留独立的波形编辑、试振和配方功能，左上角箭头回玩具。场景含 12 种自然声景、4 种驾驶情景和 20 个基础测试。原来的「雨点」也围绕 40 ms 变化。改变播放速度会改变脉宽。重新选择预设可加载新值。
- 两页共用音效开关，默认开启。声音遵循媒体音量及系统音频输出，静音和振动模式下不触发新音效。重新开启音效后重播即可听到完整场景。

[智能旋钮视频调研](docs/smart-dial.md) · [机构与声音调研](docs/mechanisms.md) · [原始调研](docs/research.md) · [验证记录](docs/verification.md)

## 在 vivo 上找力度

1. 先点「直接强振」。默认请求 350 ms、振幅 255、媒体用途。波形图显示请求值，系统仍会根据设备设置调整输出。
2. 进入「电机」，在同一种用途下依次试默认幅度 500 ms、满幅 500 ms、系统重击。再换另一种用途试一遍。普通振动使用系统默认幅度，调幅波形可以改变每段的力度。只有 Android 列出多个独立振动器时，才有不同硬件可选。
3. 从「场景」选择节奏。每次点击预设会替换当前编辑内容，请先保存想保留的版本。点「参数」切换段落，点数值精确输入。可复制和删除段落，最多 64 段。振幅 0–255、振动 1–5000 ms、停顿 0–5000 ms、总力度 0–100%、播放速度 25–400%、重复 1–100 轮。单次最多 30 秒。切到后台或点停止会取消。
4. 「设定频率」会把整组换成单段连振，保持本段振幅和总力度，速度重置为 100%。输入 0.2–50 Hz 和 5–95% 占比。时间按毫秒取整，屏幕显示实际编排的轮速。高频时短停顿可能无法辨认。
5. 在「配方」存到六个位置之一。点配方名称可以重新编辑。点「复制完整参数」只会复制文字到剪贴板，之后可粘贴到对话中。

Android 16 及以上需要设备提供可用的频率包络与频率范围才显示独立试频面板。起止频率、峰值、起振、扫频时长和衰减时间单独保存。起止值相同即定频。参考 [Android 振动器 API](https://developer.android.com/reference/android/os/Vibrator) 和 [VibratorManager](https://developer.android.com/reference/android/os/VibratorManager)。

## 构建与检查

使用 JDK 17、Android SDK 36 和 Gradle Wrapper。安装相应 SDK 后设置 JAVA_HOME 和 ANDROID_HOME。

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/.candidate.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose dist/.candidate.apk && mv dist/.candidate.apk dist/CyberEDC-0.6.3.apk
```

已授权 ADB 的测试机可用下面的命令。将 SERIAL 换成 adb devices 列出的目标设备序列号。

```sh
"$ANDROID_HOME/platform-tools/adb" -s SERIAL install -r dist/CyberEDC-0.6.3.apk
"$ANDROID_HOME/platform-tools/adb" -s SERIAL shell am start -n cc.xiaosang.edc/.ToyActivity
```

在前台试玩后运行 `scripts/device-check.sh SERIAL`。脚本只读取系统和本应用的触觉记录。部分系统隐藏记录或用不同的输出格式。历史记录只能证明系统接收了请求。

## Blender 工程和资产重建

APK 直接读取已经随源码保存的 WebP，不依赖 Blender。需要调外观时，打开本地 `dist/CyberEDC-Studio.blend`。场景列表前 18 个是 17 款玩具和外置调节滑轨，另有 86 个共用网格、材质和灯光的独立部件场景。组装件采用集合实例。字体、动态刻度和位置读数在 Android 中叠加，模型坐标与触点使用同一套尺寸。金属反光为固定摄影棚灯光下的预渲染效果。转盘和齿轮随部件旋转，分档旋钮保持车削面的高光方向，单独转动指示条。三联滚轮逐轴选用 12 帧循环。压簧按长度切换 20 个等线径螺旋模型。旧调节滑轨保留在 Blender 工程中，0.6.2 起改为纵向选择。

在仓库根目录用 Blender 5.2.1 和 uv 运行。第一条只重建工程。第二条会完整重渲和保存工程，需要更多时间。只改一件时可把第二条命令末尾改为 `-- dial_grip save` 并保留已有 PNG。只做 Android 打包可跳过以下步骤。

```sh
blender -b --factory-startup --python-exit-code 1 -P scripts/studio/forge.py -- save
CPU=1 SAMPLES=28 blender -t 6 -b --factory-startup --python-exit-code 1 -P scripts/studio/forge.py
uv run --with pillow python scripts/studio/pack.py
```

渲染中间件放在 `.audit/studio/`，每个设计单位对应 4 像素。脚本为部件加接触阴影，再压缩到 `app/src/main/assets/parts/`，并生成自适应图标前景。首批渲染使用 36 采样，续渲使用 24 采样。更换设备、采样或降噪器后，重渲像素可能略有差异。

## 发布和网站

上面的命令生成调试包。正式发行时，在本机受保护的 EDC_SIGNING_DIR 目录中准备 release.p12（别名 cyber-edc）和单独的 password 文件。先联网完成依赖解析，再运行 `scripts/release.sh` 离线执行测试、Lint、打包和验签。正式包与校验文件在 dist/public 中。请勿提交签名材料。

使用 pnpm 和 Python 3 运行 `pnpm dev` 查看 site 站点。需要验证下载时，从 Release 取得对应版本的 APK 和 .sha256 到 dist/public，运行 `pnpm stage` 对照页面哈希并复制到站点。仅网页加载 Umami 访问统计，APK 无网络权限。

## 素材与许可

玩具图像由项目内的 Blender 脚本生成，录屏和截图来自 Android 模拟器。9 个音效样本来自 Sound 生成的非音乐素材，处理过程见[声音和触感的边界](docs/mechanisms.md)。Gradle Wrapper 等第三方组件遵循各自的许可。仓库尚未授予额外的源码或素材再分发许可。
