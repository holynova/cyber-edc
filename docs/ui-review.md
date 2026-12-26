# 赛博 EDC 玩具页评审与修复 · 0.6.2

首屏让手指直接碰到玩具。握持方式决定玩具的位置，调整参数时才展开选项。评审使用 HN UI Layout & Typography Audit 检查视觉重心、分组和排字，使用 HN Tool UI Polisher 检查操作路径、控件状态和可达性。证据来自 Android 15 模拟器中的原生应用。

## 主要发现

| 优先级 | 旧版现象与影响 | 修复及复测 |
| --- | --- | --- |
| 阻塞 | [旧玩具页](screens/v9/before.png)在 320 dp 宽、200% 字号下只显示部分玩具名。四格文字超出金属滑块，难以确认选中了哪一档。 | [新版](screens/v9/large.png)只保留玩具名和操作入口。点橙色调节图标查看当前值，点选项行展开[纵向单选列表](screens/v9/large-options.png)。 |
| 阻塞 | [旧手感页](screens/v9/before-settings.png)把脉宽标签、数值和恢复默认挤在固定高度的一排，尾击毫秒单位被切掉。 | [新版](screens/v9/large-settings.png)把重置降到末尾，当前值与单位一起显示。标题固定，内容可滚动。 |
| 阻塞 | [旧调试台](screens/v9/before-lab.png)的标题和场景按钮换行后被裁切，声效状态也显示不全。 | [新版](screens/v9/large-lab.png)按字体和可用宽度改为两列场景，波形读数与参数滑杆分行。播放和停止始终可用。 |
| 重要 | [旧版双簧](screens/v8/press.png)固定靠底，独立滑轨、标题和玩具相距过远。按键这种短玩具的问题更明显。 | 默认[双手](screens/v9/dual.png)时玩具居中。[单手](screens/v9/one.png)时玩具靠下，整排切换控件在玩具上方。相同握持方式下换玩具，箭头保持在原位。 |
| 重要 | 频繁使用的切换和低频的参数争夺空间。 | 玩具名旁的方格打开[玩具箱](screens/v9/gallery.png)，空白处横滑可切换，触摸玩具不会误切。调试台移入[手感](screens/v9/tuning.png)。右上角进入[专注模式](screens/v9/focus.png)，玩具位置不变。 |

## 取舍与复测方法

- 根据 [Android 无障碍指南](https://developer.android.com/guide/topics/ui/accessibility/views/apps-views)，把握持切换、图标和列表选择的触控区域设为至少 48 dp。主体以原有 Blender 玩具为视觉中心，石墨色桌面用柔和照明和细颗粒衬托金属边缘，橙色保留给玩具、手感入口与选中数值。
- 根据 [Android 字体缩放指南](https://developer.android.com/about/versions/14/features)，在常规字号之外检查 [130%](screens/v9/mid.png) 与 200%。标题与两侧箭头放不下时隐藏箭头，保留玩具箱与横滑。玩具箱按文字宽度减少列数。
- 调节一次档位多了一步。选项会逐款记忆。复测时从推牌切到双簧再回推牌，确认档位保留。切换为单手后重新启动，确认模式保留。切换专注模式前后比对玩具位置。
- 模拟器只能检查布局、触控事件和设置保存。还需在 vivo 上验证系统字体、单手拇指可达范围和连续把玩时的手感。
