# 悬浮底部导航栏规范

版本：1.8 · 2026-12-16

**v1.6.6 M3 覆盖项**：M3 改用 `M3BottomDockParts`：左侧完整圆角胶囊、右侧独立圆形按钮，间距 10dp，保持 52dp 高度和 48dp 点击区域。导航保留 M3 动态配色，右侧写信为 primary/onPrimary，邮件详情删除为 error/onError；使用裁切内的 M3 点击反馈。主页与邮件详情继续共享持久的 `AppBottomDock`，动作、无障碍描述和进出邮件动画不变。下文拼接药丸、2dp 间距及连接圆角动画为历史实现，已被本项替代。

**MIUIX 新版覆盖项**：MIUIX 0.9.5-rc03 使用原生玻璃导航，54dp 高、仅图标、无可见文字、原生拖动与弹性选中块，右侧独立按钮同高；支持时透明模糊，否则实色回退。以下 52dp / 40dp / 44dp 参数与旧式按压透明度仅适用于 M3 和 Liquid Glass。外层宽度上限、底部留白、单一持久底栏规则仍共用。详见 [MIUIX 迁移规范](MIUIX_MIGRATION.md)。

适用于 BondMail 的 Material 3、MIUIX、Liquid Glass，以及希望复用同样底部导航布局的 Android 项目。这是项目级规范，不是 Material / HyperOS / iOS 官方组件尺寸。按参考图二的视觉比例取整为 dp；截图没有提供原设备 dp，不能把截图像素直接作为 dp 使用。

## 1. 统一尺寸

| 项目 | 标准值 | 说明 |
|---|---:|---|
| 导航胶囊可见高度 | M3 / Glass 52dp；MIUIX 默认 54dp | 不包含系统安全区、外部留白和阴影 |
| 整组可见宽度上限 | 300dp | 导航 + 主题间距 + 同高动作按钮；整组水平居中 |
| 外层布局宽度上限 | 324dp | 含左右各 12dp 留白；窄屏服从父级最大宽度 |
| 右侧独立按钮 | 与导航同高、等宽 | M3 为拼接半药丸，其他主题为圆形；顶底对齐 |
| 底部额外留白 | 手势提示条可见时 2dp；三键导航 8dp；导航栏隐藏时 20dp | 从系统导航栏安全区上边缘向上计算；对照真机文件管理，手势模式比原先 8dp 下移 6dp |
| 导航项点击高度 | 48dp | 视觉缩小不能缩小触摸区域 |
| 选中椭圆高度 | 40dp | M3 / Glass 使用；MIUIX 由原生组件管理 |
| 选中椭圆上下留白 | 各 6dp | `(52 - 40) / 2` |
| 选中椭圆左右内缩 | 各 6dp | 相对于单个导航项宽度 |
| 整组左右最小外边距 | 各 12dp | 受宽度上限约束时，居中后屏幕两侧留白会更大 |
| 两部件间距 | M3 2dp，其他 10dp | 真正布局空隙，不用分隔线模拟 |
| 整行顶部留白 | 10dp | 留出阴影与按压效果空间 |
| 导航图标 | 24dp | 居中；本次不改图标造型 |

屏幕底边至控件可见底边的距离：

```text
spacing        = navigationBars.bottom == 0 ? 20dp : (tappableElement.bottom > 0 ? 8dp : 2dp)
bottomDistance = WindowInsets.navigationBars.bottom + spacing
height         = bottomDockHeight() // MIUIX 54dp，其余 52dp
rowHeight      = WindowInsets.navigationBars.bottom + 10dp + height + spacing
visibleWidth   = min(300dp, availableWidth - 24dp)
gap            = M3 ? 2dp : 10dp
capsuleWidth   = visibleWidth - gap - height
```

手势导航、隐藏手势提示线、三键导航的系统 inset 可能不同。必须读取实时 inset，不能把截图里的底部像素距离写死，也不能在父级和底栏重复添加导航栏 padding。

## 2. 三种样式的边界

三种样式共享宽度上限、底部间距和独立按钮的对齐规则。MIUIX 使用原生 54dp 高度，三种主题均为仅图标导航。间隙、轮廓、选中色、图标、阴影、玻璃光学、按压和切换动画由各自样式负责。

### M3 拼接药丸

- `M3SplitDockParts` 只用于 Material 3；主页导航与邮件详情动作继续复用同一底栏。左右两个 `Surface` 各自绘制背景、描边与裁切，中间为 2dp 页面背景空隙。
- 高 52dp，两端外圆角 26dp，连接处默认 4dp；右部件宽 52dp，连接侧不能成为圆形。
- 左侧任意导航项按下仅改变左侧连接圆角；右侧按钮按下仅改变右侧连接圆角。连接圆角以 140ms 从 4dp 到 8dp，松开/取消后以 260ms 恢复，使用 `FastOutSlowInEasing`。连续按压从当前值接续；同帧快速点击沿用钱踪的按下态回退处理，恢复过程仍为 260ms。
- 关闭系统动效时两侧保持 4dp 静态轮廓；没有额外按压椭圆、ripple 或按压阴影。选中项保留 40dp 高度，以 300ms 平滑移动；关闭动效时立即定位。
- 左右背景同为不透明 `surfaceContainer`，无额外色调高度或物理阴影；描边同为 `outlineVariant` 的 38% 透明度。选中项为 `primaryContainer` / `onPrimaryContainer`，未选中图标为 `onSurfaceVariant`，右侧图标为 `onSurface`。全部跟随当前 M3 莫奈/浅深色方案。
- 尺寸和动效参数由 `BottomDockDefaults` 与 M3 专用 `M3SplitDockDefaults` 管理。以下旧式按压高亮描述仅适用于 Glass；MIUIX 使用原生组件动效。

- 三种样式的主导航和邮件详情共用 `AppBottomDock`，尺寸只由 `BottomDockDefaults` 定义。`GlassMainDock` 和独立预览用的 `MessageActionDock` 只做转接，不再维护第二份布局。
- Material 3：胶囊横向内边距 6dp、导航项左右 4dp、40dp 选中底形。MIUIX 内部选中块由原生 GlassNavigationBar 管理。
- Liquid Glass：`LiquidBottomTabs` 保留同一个光学底层；选中透镜缩到 40dp，点击/图标采样层仍为 48dp。胶囊横向内边距仍为 4dp。
- Glass 降级模式：使用同样的 52dp 高度和自适应底部留白；关闭特效不能改变布局尺寸。
- MIUIX / Glass 圆形动作按钮随高度同步缩小直径，以保持正圆；导航继续占据剩余宽度。三种主题均不显示文字标签，保留无障碍描述。

## 3. Compose 接入

唯一尺寸来源：`app/src/main/java/com/bond/mail/ui/theme/BottomDockDefaults.kt`。

```kotlin
Row(
    Modifier
        .widthIn(max = BottomDockDefaults.MaxWidth)
        .navigationBarsPadding()
        .padding(BottomDockDefaults.OuterPadding)
        .fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(if (material) M3SplitDockDefaults.Gap else 10.dp),
) {
    // 胶囊：height(Height)，内部项：height(ItemHeight)
    // 动作按钮：size(Height)
}
```

其他项目应复制或封装这一组尺寸，避免每个主题分别写 52、48、20。不要用 `scaleY` 缩小整个底栏，否则图标、触摸区域和圆角也会被压扁。列表尾部滚动留白须足够让末项完整滚到浮栏上方。

## 4. 显隐与玻璃背景

- 底栏常驻 Composition，通过 `bottomDockOffset`（`Modifier.offset { IntOffset(...) }`）收回，仅更新摆放位置，不改变屏幕测量高度。禁止用可见性切换反复移除整个底栏。
- 底栏的唯一挂载点在 `MailApp` 的 NavHost 之外、写信浮层之下。点击邮件后，等待内容准备期间保留主导航外观；实际进入时使用邮件页面的同一动画进度（260ms），将“邮件/联系人/设置 + 写信”交叉淡化为“回复/转发/分享 + 删除”。选中椭圆透明度、图标颜色、动作按钮填充同时插值，三种主题一致。提交返回时跟随页面的 220ms 退出进度反向恢复，取消返回手势保留邮件操作。容器始终固定，不创建第二套胶囊。
- Material 3 / MIUIX 选中底形不添加物理阴影或色调高度，避免恢复导航时出现突现的阴影边缘。
- MIUIX / Glass 选中底形保持 40dp 高度、左右各 6dp 内缩；按压反馈使用 44dp 高度、左右各 4dp 内缩，即四周各大 2dp，在 52dp 胶囊内仍保留上下各 4dp。反馈以 90ms 淡入，松手后 280ms 匀速淡出；快速点按也完成短促淡入后再退场，取消手势以 180ms 淡出。重复按压从当前透明度衔接，不叠加默认 ripple；关闭系统动画则立即更新。触摸区域保持完整导航项宽度和 48dp 高度，主页和邮件详情共用。M3 采用前述独立连接圆角反馈。
- 首页、联系人页的返回顶部按钮使用 `bottomDockAuxiliaryBounds`，在同一个 324dp 居中区域内靠右放置。48dp 按钮与 52dp 写信按钮共用中心线，右侧补偿 2dp，不能再按屏幕右边缘定位。
- 详情按邮件 ID 注册最新动作，退出时仅释放自己的注册，防止旧邮件回调覆盖新邮件。详情动作模式禁用玻璃导航拖选，不能把拖动误当成回复/删除。主界面和详情分别保留自己的滚动显隐状态。
- 全局玻璃源只包围主界面及 NavHost 内容；底栏作为兄弟层绘制。切换到详情后必须采样邮件正文，而不是继续采样被遮住的邮箱列表。
- Glass 不能只用 `graphicsLayer.translationY` 收回：隐藏期间发生重组/快照绘制后，可能缓存屏幕外的空背景；纯图层平移不会通知依赖布局坐标的玻璃重新采样。位置动画保证返回时重新发布采样坐标。
- 收回距离应覆盖整行高度及阴影，并包含实时系统底部 inset。本项目沿用 `112dp + navigationBarInset`，足以覆盖当前 82dp + inset 的行高。
- 只记录内容层作为玻璃采样源，底栏不得采样包含自身的图层，避免反馈和重复叠加。
- 返回预览同样只冻结详情内容层，禁止对整个窗口做 PixelCopy 后作为详情卡片缩放，否则截图底栏与常驻底栏会重复。详情层用 `rememberGraphicsLayer` 记录并异步转为位图；WebView 先缓存到硬件纹理，避免重放原始 Chromium functor。手势取消必须释放冻结画面。
- 背景必须是实时内容；禁止用增加不透明度掩盖模糊失效。用户主动把模糊设置为零时应尊重其设置。

## 5. 验收步骤

1. 三种样式分别查看邮件、联系人、设置和邮件详情：整组可见宽度最多 300dp 并居中，胶囊与独立按钮均为 52dp 高，底边位于手势安全区上方 2dp（三键导航为 8dp，系统导航栏隐藏时为 20dp）。选中椭圆为 40dp 高，上下各 6dp 留白。
2. 浅色、深色下检查选中项、图标、描边，至少 48dp 点击区域可用。
3. 在 Glass 设置页向下滚动直到底栏隐藏，打开“桌面小组件”等子页面，返回后反向滚动让底栏出现。重复三次；后方文字应保持模糊，边缘折射应恢复。
4. 底栏可见时直接进入子页面并返回；再次隐藏/显示，效果应一致。
5. 三种样式之间切换，检查点击、选中状态、写信入口及滚动显隐。
6. 手势导航和三键导航分别检查：底栏完全收回，无圆角残边；显示时不覆盖系统按钮。
7. 关闭系统动画、省电/高对比度或不支持特效的 Android 版本：降级底栏尺寸一致，无透明失读问题。
8. 连续打开邮件、返回、打开另一封：底栏位置与尺寸不变，仅图标/颜色改变；回复/转发/分享指向当前邮件，删除仍先弹确认；返回取消时维持详情动作。

### Glass 问题定位

设备复现和临时图层日志显示：隐藏时胶囊采样纵坐标移到屏幕之外（例如 2670px 高屏幕上的 y=2807px），进入子页面使该位置重新绘制；返回后的纯图层平移沿用这份空采样。图层没有被释放、RenderEffect 也仍存在。采用位置阶段的 `offset` 后，原始复现路径恢复模糊与折射；没有提高材质不透明度，也没有修改移植的 Backdrop 核心。

这是本项目底栏显隐与坐标依赖采样之间的集成问题。没有在上游独立示例中复现，不能据此认定为上游缺陷。`GlassDockRecoveryTest` 使用红蓝条纹背景验证隐藏期间重绘后模糊仍存在，避免只检测“底栏是否显示”而漏掉透明退化。

### 本次验证记录

- 1.4 增补：`M3SplitDockTest` 在连接手机上通过浅/深色像素与真实触摸事件验证：2dp 空隙透出页面背景；两部件各自圆角变化且不变圆；按压无额外着色；取消不触发操作；快速连续导航和右侧操作正确；关闭系统动效时圆角保持静态。`SharedBottomDockTest` 的三主题主界面/邮件详情复用与动作回调回归通过。最终测试 APK 已覆盖安装，并目视检查 M3 莫奈深色布局及实际写信入口。
- 已在连接的 Xiaomi 24129PN74C（Android 17，520dpi）上复现旧问题，并验证同一路径的修复效果。
- 已目视检查三种样式的收窄/缩高布局；设备上整组可见宽度约 975px（300dp），胶囊和动作按钮高度约 169px（52dp）。
- `assembleDebug`、`assembleDebugAndroidTest` 编译通过；`GlassDockRecoveryTest` 浅色/深色各三轮隐藏、强制重绘、显示的像素断言通过。
- 1.1 增补：`SharedBottomDockTest` 验证三种样式各两次主界面/详情切换，底栏 `LayoutCoordinates` 实例及尺寸不变，四个详情操作均使用当前邮件回调；`InlineTranslationLayoutTest` 验证翻译按钮与收窄后的动作圆钮对齐。M3 的分组/刷新测试 `M3GroupedListTest` 同样通过。
- 1.2 增补：`BackCardNavigationTest` 使用原生 WebView 与独立底栏标记，验证左右边缘的返回预览、取消和提交；冻结画面保留 Chromium 正文像素，标记只出现在常驻底栏原位，不会被复制到缩放卡片内。`MailLoadingPresentationTest` 验证三种样式的浅/深色正文占位区均与同帧页面底色一致。
- 本次未切换设备系统导航方式，三键导航及低版本/省电降级仍按上面的验收清单复核，不能把单台设备验证当作全机型保证。

## 6. 变更范围

本规范覆盖主导航和邮件详情动作栏的共同尺寸、选中态及常驻容器生命周期。顶部栏、内容卡片等由各自规范管理。
