# 40 ms 实验 · 旋转方向、回弹和声响

本轮依据是 vivo X200 Pro mini 上的一次个人试用。用户偏好满力度、约 40 ms 的主振，也喜欢旧版「雨点」。选择 36、38、40、42、44 ms 五档，先把触发时机调清楚，再判断是否需要更宽的范围。档位、振动包络和声音搭配都是本项目的试验值。下表引用的样本只用来核对机构和操作方式，未测量实物波形。

## 哪些地方该响

| 新玩具 | 实物及说明 | 手机上如何操作 | 触发依据 |
| --- | --- | --- | --- |
| 指尖陀螺 | [LAUTIE 三叶轴承结构](https://lautie.com/2024/12/17/meet-lautie-bit-04-tri-fidget-spinner/) | 向任一方向拨叶片，松手继续转动，再次触碰制动 | 用末段角速度决定方向和转数，减速中敲击逐渐变疏。每圈六次为虚拟标记，现实中无磁轴承可很平滑 |
| 单向棘轮 | [Project Ratchet 的单向戒指](https://projectratchet.com/blogs/news/spinner-rings-vs-the-ratchet-ring) | 默认顺转，可切换到逆转 | 每过一齿锁定新的下限，逆拨至止点只提示一次。切换方向相当于把戒指翻面 |
| 双联齿轮 | [3D Print Corner 的双轮玩具](https://www.3dcorner.eu/en/products/dual-gear-fidget-spinner) | 大小轮均可驱动，另一轮反转 | 以 16、12 齿为例，大轮每转 3/4 圈，小轮反向转一圈。每次啮合只发一击 |
| 回拨转盘 | [ITT 旋转拨号盘资料](https://www.telephonecollectors.info/index.php/browse/document-repository/catalogs-manuals/kellogg/14083-itt-basic-installation-and-key-system-manual-issue-2/file#page=122) | 顺时针蓄程，松开倒转 | 借用电话拨号机构。回程按格触发，65–160 ms 是每格时间，主振仍约 40 ms |
| 重力摆锤 | [Swingy Thing 桌面摆件](https://www.youtube.com/watch?v=NUJ5gXDvszY) | 拖开单个摆锤再松手 | 用阻尼摆近似，摆长改变往返周期，越过中线才发金属声，振幅衰减到阈值以下静止 |
| 跷板开关 | [Antsy Labs 的 Flip](https://www.antsylabs.com/products/fidget-cube-toy-limited-edition-collectible) | 点按两端或上下拨 | 过中点留有死区，保持同侧不重复触发 |
| 回中摇杆 | [Antsy Labs 的 Glide](https://www.antsylabs.com/products/fidget-cube-toy-limited-edition-collectible) | 推到外圈划弧，松手回中 | 4、6、8、12 个方向可选，切区和回中分开处理 |
| 弹簧栓笔 | [Tactile Turn 栓动笔](https://tactileturn.com/products/slim-bolt-action-pen) | 下拉到槽底再向右锁住，左拨解锁 | 模拟直槽和侧槽。到位、解锁和弹回是三个事件，手机行程经过简化 |
| 气泡板 | [Chuckle & Roar 按泡说明](https://chuckleandroar.com/content/Instructions/PopIt_Instructions.pdf) | 点按或划过，整板按完自动复位 | 每个泡独立记忆凹凸状态，划回同一泡不重复响 |
| 三联滚轮 | [Fidget Cube 的 Roll](https://www.antsylabs.com/products/fidget-cube-toy-limited-edition-collectible) 与 [LAUTIE Jackpot](https://lautie.com/product/jackpot-fidget-spinner/) | 按住任一滚轮上下拨，其余保持原位 | 三只滚轮各自保留转过的齿数，改变齿距只影响行程 |

## 自然场景和驾驶

- 绵绵细雨、雨打窗、阵雨和檐下滴水分别使用轻而稀疏的散点、偶尔的大滴、密度起伏、成对落点。旧版「雨点」保留间隔，主振改为 36–44 ms。
- 海浪用 16 个落点起伏一轮。溪流用连续小落点。远雷用强起、衰减、长停顿。水漂逐跳缩短间隔。冰雹比细雨更重。风吹树叶、马蹄和啄木鸟分别用成簇、四拍和短连击。声景用雨、水、林间和车内四种底声配合不同触发音，马蹄、雷声等节奏主要由触觉表达。
- 怠速每三次轻重循环。加速换挡把间隔从 150 ms 缩到 33 ms 后留 310 ms 空隙，同时提高发动机底声播放速率。桥面接缝模拟前后轮成对通过。碎石路的落点间隔和力度随机变化。随机序列使用固定种子，便于反复比较。
- 以上 16 个场景与基础测试分开。原始场景的总力度为 100%，段内存在强弱变化。手动改变速度和每段时长可以超出实验范围。玩具主击使用满力度，重音多 2 ms，松键少 2 ms，均限制在 36–44 ms。推牌保留独立的短尾击。

## 声音和触感的边界

Sound 生成两段无音乐音效素材，经裁切、归一化和环境循环交叉淡化，导出 9 个单声道 24 kHz PCM 样本。应用离线使用 Android SoundPool。玩具从马达接受的动作事件触发声音。场景按振动序列的累计时间调度，过期事件不追放。两种输出共享时序，实际起音与马达启动仍受设备、蓝牙链路和系统负载影响。建议先用手机自带扬声器比较，选同一手势依次试 38、40、42 ms，最后单独关闭音效复测。
