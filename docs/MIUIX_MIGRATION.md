# MIUIX 主题迁移与复用规范

2026-12-01。本次从 0.4.7 迁移到 **0.9.5-rc03**。这是候选版本；采用它是因为用户指定的新版玻璃导航与动态选中块位于 0.9.5 新增的 `miuix-glass` 中。不得混用 0.9.4 技能快照中的旧签名。

## 依赖与源码依据

- `miuix-ui-android`、`miuix-preference-android`、`miuix-glass-android`、`miuix-icons-symbol-android` 均为 0.9.5-rc03。
- 核对源码标签 `v0.9.5-rc03`，固定提交 `9620ddbad3d8d23e25eb3bfc314545ba7bad595e`。
- Kotlin / Compose 编译插件 2.4.21，Compose BOM 2026.11.01，AGP 9.5.3，Gradle 9.7.0，KSP 2.3.14。AGP 使用内置 Kotlin，不重复应用旧 Android Kotlin 插件。
- Activity Compose 1.13.0，为原生菜单和对话框提供 NavigationEventDispatcherOwner。
- compileSdk 37.2；targetSdk 36、minSdk 26 保持不变。新增的 blur 依赖按上游文档使用 manifest override；API 33 以下不创建 backdrop，使用原生组件的不透明回退。省电、高对比度与关闭动效也回退。
- MaterialKolor Material3 与 MIUIX 的取色引擎统一为 6.1.0；自定义 M3 调色显式保留 `SPEC_2021`，避免升级引擎默认规范导致变色。
- 许可证继续通过 AGP Variant assets API 打包到 `assets/licenses/`。

官方参考：[快速开始](https://compose-miuix-ui.github.io/miuix/zh_CN/guide/getting-started)、[玻璃表面](https://compose-miuix-ui.github.io/miuix/zh_CN/guide/glass)、[固定版本源码](https://github.com/compose-miuix-ui/miuix/tree/9620ddbad3d8d23e25eb3bfc314545ba7bad595e)。

## 组件规则

| 场景 | MIUIX 实现 |
|---|---|
| 根主题 | 一个 ThemeController / MiuixTheme；保留现有路由状态，不为换肤重建 NavHost |
| 设置、关于及子页 | 原生 Card、TopAppBar / SmallTopAppBar、ArrowPreference、SwitchPreference、分隔线 |
| 设置选项 | WindowDropdownPreference；选择坐标继续供主题切换动画使用 |
| 工具栏与服务菜单 | WindowListPopup、DropdownImpl；slot 菜单使用原生 Surface / MiuixIndication |
| 对话框 | WindowDialog，自有原生窗口；不再使用旧全局 MiuixPopupHost |
| 输入与搜索 | TextField / TextFieldDefaults、InputField；slot 表单保留独立标题、错误和密码输入行为 |
| 按钮、选择控件 | 原生 Button、TextButton、IconButton、Switch、Checkbox、RadioButton |
| 加载 | 原生线形 / 圆形 ProgressIndicator；正文加载圈居中于剩余阅读区 |
| 首页刷新 | 原生 PullToRefresh 配合 overScrollVertical；禁用重复的 Compose overscroll |
| 邮件、联系人、搜索结果 | 连续分组，组内 0dp 间距及 16dp 缩进分隔线；MIUIX 采用库的连续圆角路径和原生按压反馈 |
| 底部导航 | 原生 GlassNavigationBar 的材质、拖动预览和弹性选中块；右侧 GlassFloatingActionButton 独立 |

## 底部导航的产品约束

沿用外层 324dp 宽度上限、水平居中、底部安全区加 20dp 留白。MIUIX 与其他主题一样只显示图标（文字仅保留为无障碍描述），使用新版组件默认 54dp 高度，右侧按钮同高，两者间距 10dp。M3 与 Liquid Glass 的 52dp 规则不变。

背景只采样页面内容：`MailApp` 的页面层记录 MIUIX backdrop，底栏作为兄弟层绘制，不采样自身。不要把整个含底栏的窗口作为底栏 backdrop，否则有重复阴影、透明或递归采样风险。

首页与邮件详情只有一个持续存在的底栏。原生导航持有玻璃背景和滑动选中块；应用仅在内容槽中交叉淡化图标。进入正文时选中块淡出，图标变为回复／转发／分享，独立按钮从写邮件变为删除。返回反向过渡，避免重新创建一条导航。

## 其他主题的本次调整

- Liquid Glass 设置下拉选择器统一 `min(180dp, 行宽 × 0.60)`，标题占剩余空间；相同行宽下不再随选项文字长短改变按钮宽度。
- Liquid Glass 邮件与联系人也使用连续分组，首尾外圆角、内部细分隔线；选中项仍保留独立四角。
- M3 的拼接药丸、波浪加载以及原有分组间距保持独立。

## 列表左右留白

三个主题的邮件、联系人及搜索结果统一通过 `MailContentDefaults.RowHorizontalPadding` 设置左右各 16dp 的内容留白；分组分隔线使用同一参数。头像及时间／操作区均在此内容范围内布局，不再使用左 16dp、右 8dp 的不对称邮件内边距。外层列表沿用各主题对称的页面边距。标准、紧凑与舒适密度只调整高度和纵向留白，不改变左右留白。

## 验收重点

浅深色、窄屏与大字体；快速连续点击、拖动、长按取消；独立写邮件按钮；详情四个动作及返回后的单底栏；弹窗确认/取消；切换主题后菜单可用；连续分组的首尾、选中状态与批量插入；手势未达阈值回弹与完整刷新；不支持光学效果时的不透明回退。

## 本次验证记录

- JVM 单元测试：113 项通过。
- Android 17 真机：`MiuixMigrationUiTest`、`SharedBottomDockTest`、`M3SplitDockTest`、`GlassDockRecoveryTest`、`GlassAppearanceReviewTest`、`M3GroupedListTest` 通过。
- MIUIX 覆盖浅深色、透明模糊和无 backdrop 回退、菜单选择、对话框关闭、快速点击、拖动切换、长按取消、独立写信按钮、回复/转发/分享/删除与返回后的单一底栏。最终增加了无可见文字标签的断言。
- 浅深色截图核对了原生页面/卡片层级、连续分组与图标居中；实际设置页核对了 Glass 选择器统一宽度，并验证 MIUIX 与 Glass 来回切换。
- 低于 API 33 的实体设备、平板和折叠屏未在本机实测；回退使用上游组件路径，不能把当前真机测试当作这些设备的验证。
