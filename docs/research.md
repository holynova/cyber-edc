# 赛博 EDC 手感调研

第一版先试磁吸推牌。慢推一格，指腹应该能辨认出一次落位。继续按住，手机就安静下来。滑到头时，最后一格要有区别。确认这三点后，再比较旋钮和按键。这样能分别检验空间分档、密集轻点和两次独立冲击。

## 实物的节奏从哪里来

产品资料能确认机构和动作。下表的强弱顺序是根据机构推断的模拟方案。厂商没有在这些页面提供接触力、机身加速度或振动波形实测数据。力度用同一件玩具内的相对大小表示，不能跨产品换算成牛顿。

| 样本和资料 | 机构事实 | 手指可能感到什么 | 拟用的手机反馈 |
| --- | --- | --- | --- |
| [LAUTIE X-Lock 2.0](https://lautie.com/product/xlock-fidget-slider/) 与 [Shuffle](https://lautie.com/product/shuffle-kk-fidget-slider/) | 前者有 12 枚磁铁，后者用双排磁轨 | 离开稳定点时费力，越过吸附边界后突然落位 | 每次越界给一次中短击，端点加重，可选轻尾击。磁铁数不能直接当作档数 |
| [Choc V2 机械推牌](https://lautie.com/product/choc-v2-fidget-slider/) | 凹槽板间隔分明，锯齿板连续排齿 | 同样的手速下，疏槽像逐格跳，密齿像细碎摩擦 | 疏槽用分离的中击，密齿用更轻、更密的短点。滑得太快时合并事件 |
| [Mechanic-A 磁环](https://lautie.com/product/mechanic-a-fidget-ring/) | 可以改变磁铁数量和方向，去掉磁铁后可顺滑转动 | 阻力沿角度周期变化，转得越快越密 | 按角度分档，轻轻轻中，每四格一个定位点。重音是设计选择 |
| [Crocbeats 磁吸按夹](https://lautie.com/product/crocbeats-fidget-toy/) 与 [CHERRY MX Blue](https://www.cherry.de/en-us/product/mx2a-blue) | 前者有中心柱和强磁铁，后者有明确触发点及声音 | 按下突跳，保持时安静，释放时复位 | 按下偏重，松手偏轻。两击间隔由实际按住时长决定，触屏只用接触代替行程 |
| [Fidget Cube](https://www.antsylabs.com/products/fidget-cube-toy-limited-edition-collectible) | 同一玩具有翻转开关、按键、齿轮和摇杆 | 开关跨过中点后换边，齿轮反复过齿，摇杆回中 | 开关每次换边只响一次，摇杆只在回中时轻点。可以用来检验不同动作是否容易分辨 |
| [Carnival Nano](https://lautie.com/product/carnival-nano-spinner/) | 轮盘可增减磁铁，零磁时平滑空转 | 有磁时随转速降低逐渐变疏，无磁时缺少离散撞击 | 后续可做减速，按角度计算触发时间。零磁模式应当允许完全安静 |

手上的阻力、撞击传来的短振、耳朵听到的金属声是三种不同线索。手机能主动给短振，还能用滑块偏移和松手归位提示阻力。屏幕无法阻挡拇指，也无法靠一个马达把振动固定在屏幕某个点。第一版关掉音效，便于单独判断触觉。

## 把手势换成事件

假设相邻两格相隔 d，手速为 v，匀速滑动的事件间隔约为 d / |v|。每圈 N 格的旋钮以每秒 r 圈转动时，每秒过 N × |r| 格。例如每圈 24 格，半圈每秒相当于每格约 83 毫秒。这个数描述过齿节奏，和马达内部的振动频率无关。手指停止，事件也停止。

把一格距离记作 1。直接四舍五入会让停在 0.5 附近的手指反复触发。在合成轨迹 0.46、0.51、0.48、0.53、0.49、0.51 上，四舍五入切档 5 次。向右超过 0.58 才进档，退到 0.42 才回档，同一轨迹切档 0 次。这是算法对照，不能推断真人偏好。快速跨多格时只保留最新位置，不在手停后补发。

### 第一轮可以试的数值

以下是设计起点。Android 原语的 scale 是系统相对缩放量，波形的幅度是控制码。两者不能等同于体感百分比。[Android 的执行器说明](https://developer.android.com/develop/ui/views/haptics/actuators)将清晰短击的典型信号时长写为 10 到 20 毫秒。短点和尾击还需要在真机上判断能否分开。

| 事件 | 建议原语 | 相对强度系数 | 可调幅波形的主击起点 |
| --- | --- | --- | --- |
| 推牌过一格 | CLICK | 0.76 | 12 ms |
| 推牌撞到两端 | CLICK | 1.00 | 16 ms |
| 旋钮小齿 | TICK | 0.42 | 9 ms |
| 旋钮定位齿 | CLICK | 0.68 | 12 ms |
| 按下 | CLICK | 0.94 | 15 ms |
| 松开 | TICK | 0.50 | 10 ms |

- 总力度先用 65%。主击系数乘总力度。强到刺手时先降力度，弱到像没触发时单独试强档。
- 回弹只加在推牌端点。先比较单击与主击后静默 24 ms 再补一次轻点。尾击强度取主击的 30%。两击糊在一起就关掉尾击或拉大间隔。
- 档数决定一趟的颗粒数。先试推牌 5 档，旋钮 24 格。分不清相邻两格时，先减少档数。
- 触发间隔下限限制最密的过齿节奏。快滑时位置仍跟手。兼容模式拉开间隔，避免把短击连成持续的嗡声。
- 波形可调主击时长、起振、峰值和衰减。原语时长由系统决定。第一版用固定主击时长，以免同时改变太多变量。

## vivo 和其他安卓手机

[vivo 官方规格](https://www.vivo.com.cn/vivo/param/x200promini)列出 X200 Pro mini，型号 V2419A，X 轴线性马达。这里把“X200 mini”暂按该机理解。具体系统版本、驱动、马达原语支持和触感设置仍要在设备上读取。X 轴描述硬件方向，公开 API 不能据此指定向左或向右施力。

### 为什么只检测到一个振动器

[vivo 参数页](https://www.vivo.com.cn/vivo/param/x200promini)列出 X 轴线性马达，未列出另一颗独立转子振动马达。同一颗线性马达可以执行短促触感和长时间振动。根据 [Android VibratorManager](https://developer.android.com/reference/android/os/VibratorManager)，应用读取 getVibratorIds() 返回的可用 ID，再用 getVibrator(id) 单独调用。getDefaultVibrator() 是系统默认入口，不能在 ID 数量上再加一。手机报告一个 ID，能确定的是应用可单独控制一个振动器，无法据此清点机身内部器件。

[Android VibrationEffect](https://developer.android.com/reference/android/os/VibrationEffect) 允许用 DEFAULT_AMPLITUDE 请求默认幅度，也可以显式指定 1–255。调试台的两项 500 ms 测试只改变幅度请求。在同一握持姿势和同一用途下比较两项，再切换媒体与触感用途复测，可减少时长与系统策略对比较的干扰。短促的玩具脉冲即使把比例调到 100%，持续时间和每段权重仍会影响体感。

按 [Android 触觉 API](https://developer.android.com/develop/ui/views/haptics/haptics-apis)、[组合原语](https://developer.android.com/reference/android/os/VibrationEffect.Composition) 和 [设计原则](https://developer.android.com/develop/ui/views/haptics/haptics-principles)选择输出。

1. 先检查振动器和应用力度。Android 12 及更早版本读取系统触感开关，[Android 13 起交给系统处理](https://developer.android.com/reference/android/provider/Settings.System#HAPTIC_FEEDBACK_ENABLED)。只在前台随动作请求触觉，退出即取消。
2. Android 12 起可靠地查询单个原语。优先用设备调好的 CLICK 和 TICK。组合中有不支持的原语时，整组都可能无效。原语的延迟按前一个效果结束后计算。
3. Android 8 起可查询调幅能力。支持时可用分段时长和 0 到 255 的幅值，0 表示静默。不要假定同一控制码在两台机上同样强。
4. 只有开关能力时，使用疏一些的短脉冲或系统触感。偏心转子马达需要起转和停转，不适合照搬密集轻击。无法调幅也不能反推一定是转子马达。Z 轴线性马达同样按能力选择。
5. [Android 16 的包络接口](https://developer.android.com/develop/ui/views/haptics/custom-haptic-effects)需要额外硬件支持。只有设备支持相应包络、频段和控制点间隔时，才考虑调节频率或锐度。首版没有开放任意 Hz。

若要量化实物，按 [AOSP 测量指南](https://source.android.com/docs/core/interaction/haptics/measure)固定外部加速度计，记录安装方向、握持和采样率。对同一件玩具分别做慢拨、快拨和单击。对齐首次冲击，比较峰值、峰间距和尾振。手机重复相同装夹再对比。手指克服的静态阻力需另用测力装置测量。

## iPhone 的可行性

[Core Haptics](https://developer.apple.com/documentation/corehaptics/) 支持瞬态和连续事件，可以把固定组合保存为 AHAP。启动前用 [capabilitiesForHardware](https://developer.apple.com/documentation/corehaptics/chhapticengine/capabilitiesforhardware%28%29) 检查 supportsHaptics。按键和档点适合瞬态事件，细摩擦可以尝试随手速淡入淡出的连续事件。

苹果把[强度](https://developer.apple.com/documentation/corehaptics/chhapticevent/parameterid/hapticintensity)和[锐度](https://developer.apple.com/documentation/corehaptics/chhapticevent/parameterid/hapticsharpness)分开。可以先固定强度，单独比较锐度 0.3 和 0.8。跨平台复用档位和动作时机，各自重新调力度。这里仅评估接口，未做 iOS 安装包或实测。

## 怎么判断舒服

同一只手、同一个手机壳、同一系统强度和姿势，每轮只改一个参数。先盲推一趟，数清落位次数，再看屏幕。按住静止时观察有没有误触。快速往返后停手，留意是否还在追震。把两个设置交换顺序再试，避免总选后试的那个。

| 记录项 | 填写内容 |
| --- | --- |
| 环境 | 设备型号、Android 版本、输出路径、系统触感、手机壳 |
| 设置 | 玩具、力度、档数、尾击间隔 |
| 可辨认度 | 慢推能数几次，端点能否凭手感辨认，轻重是否不同 |
| 舒适度 | 1 到 5 分，另记刺、麻、拖尾、过弱或噪声，感到不适就停 |
| 下一轮 | 保留更舒服的一组，只改一个参数复测 |
