# 通用关于页面移植说明

以 BondMail 当前关于页为基础，在其他项目复用页面结构、视觉样式、赞助支持和完整子页面。已移除“感谢声明”，不再添加该入口、路由或文案。文档末尾附有 BondMail 当前完整中文内容；赞助地址完整保留，可直接复制。

## 交给下一个项目的实现要求

请为当前项目实现一套关于页面，按下列结构和参数制作。将应用名、图标、简介、版本、项目链接配置化，沿用当前项目主题和导航。关于主页与所有子页面采用同一套页面容器、分组列表、标题栏和返回动画，支持浅色、深色及项目已有的动态取色。不要只做主页而遗漏子页面。

布局和赞助内容可以直接复用。隐私说明、许可证和第三方组件列表须按目标项目的实际实现填写；附录中的 BondMail 邮箱、AI、账户和网络行为是原项目文案，不代表目标项目也有这些行为。不要把未使用的依赖或尚未实现的隐私措施写进新应用。

### 关于主页

1. 顶部标题“关于”和返回按钮。
2. 应用信息卡：图标、应用名、`V{versionName}` 和一句话简介。
3. 项目简介卡：标题“项目简介”、项目介绍、AI 协作说明（该项目确实适用时保留）。
4. “更多”分组，按以下顺序显示：

| 入口 | 副标题 | 行为 |
| --- | --- | --- |
| 前往 GitHub | 打开 {appName} 项目主页 | 用系统处理器打开仓库链接；失败时提示 |
| 赞助支持 | 支持 {appName} 的持续维护 | 打开赞助子页面 |
| 免责条款 | 合法使用、用户责任与第三方服务 | 打开条款子页面 |
| 开源声明 | 本应用使用的主要第三方组件 | 打开组件与许可证子页面 |
| 应用许可 | 本项目基于 {licenseName} 许可证发布 | 打开完整许可证子页面 |
| 隐私条款 | 了解应用如何处理你的数据 | 打开隐私子页面 |
| 软件版本 | V{versionName} · 点击检查更新 | 调用当前项目的更新检查功能 |

检查更新时副标题显示“正在检查更新…”。有更新时显示提示点。版本从构建信息读取，不写死版本号；更新源使用目标项目自己的 Release。没有更新服务时，实现可用的版本发布页跳转并准确描述按钮行为。

## 视觉参数

### 公共布局

| 项目 | 当前参数 |
| --- | --- |
| 页面 | 全屏、主题页面底色，处理状态栏和底部系统安全区 |
| 内容左右边距 | 16dp |
| 列表顶部 / 底部留白 | 8dp / 24dp |
| 卡片或大分组之间 | 16dp |
| 普通顶部栏外边距 | 横向 8dp、纵向 8dp |
| 顶部标题 | titleLarge、粗体，距返回控件 6dp |
| 应用图标 | 64 × 64dp，18dp 圆角 |
| 图标与应用信息间距 | 16dp |
| 应用名称 / 版本 | headlineSmall 粗体 / bodyMedium |
| 应用名与版本间距 | 4dp |
| 一句话简介上间距 | 16dp |
| 介绍正文上间距 | 10dp；AI 协作说明上间距 12dp |
| 菜单图标容器 | 46 × 46dp，15dp 圆角，图标内边距 11dp |
| 菜单行文字水平内边距 | 14dp |
| 菜单行纵向内边距 | 10dp |
| 菜单标题 / 副标题 | titleMedium 半粗体 / bodySmall，上下间距 2dp |
| 更新提示点 | 9dp，主题 error 色，位于图标容器右上角 |

文字允许随系统字号换行，长地址不截断。正文、标题、图标及背景均取主题颜色；弱化文字用 onSurfaceVariant，分组标题用 primary。不要硬编码黑白颜色。

### M3 分组样式

与首页、联系人、设置共用分组列表几何参数：外侧圆角 24dp、内部连接处 0dp、行间距 3dp、每行内容内边距 16dp。第一行仅顶部圆角，最后一行仅底部圆角，中间行直角；单行分组四角均为 24dp。形状由当前行位置推导，不能给每行套四角圆角卡片。

“更多”标题位于分组外，左侧缩进 8dp，与分组间隔 12dp，labelLarge 半粗体、primary 色。M3 不在分组行之间额外绘制横线。免责声明按段落分行；隐私条款每个标题与其正文作为一个逻辑行；赞助地址每个网络为一行。应用信息卡和项目简介卡各自作为单行分组。

### 其他已有主题

Glass：内容卡片使用主题实体内容底色，26dp 圆角、18dp 内边距，1dp outlineVariant 边框（透明度 0.55）；菜单分隔线左缩进 60dp。保留主题自己的导航、按钮和弹窗外观，不把大段内容变成透明玻璃。

MIUIX：使用项目已有的 MIUIX Card、TopAppBar 和设置行，卡片内边距 18dp；保留对应主题的分隔线和交互。

新项目只实现自己已有的主题；不为复用关于页额外引入一整套主题库。

## 子页面与导航

赞助、免责、开源、应用许可、隐私均为独立页面，支持顶部返回、系统返回及项目已有的预测返回手势。进入时沿用全项目的前向动画，返回时恢复来源页面滚动位置。快速重复点击不应堆叠同一路由。关闭系统动画时保持可用的静态切换。

开源页面进入许可证全文后也采用相同返回交互。原实现先记录来源页面快照，待快照完成再导航；快照失败仍能打开子页。移植时优先接入目标项目的导航组件，不要求复制 BondMail 的整个导航控制器。

### 赞助支持

顶部介绍文案：

> 如果 {appName} 对你有帮助，欢迎自愿赞助支持。感谢每一份支持，所有功能均不以赞助为前提。

网络提示：

> 请选择对应网络并核对完整地址。ETH / ERC20 使用 Ethereum 网络，TRC20 使用 TRON 网络。

每个网络显示名称、完整地址和两个等宽按钮：“复制地址”“二维码”。地址使用等宽字体，可选择、换行，不能省略中间部分。复制原始地址，成功提示“地址已复制”。左右按钮间距 8dp，地址上下留白各 12dp。

二维码弹窗标题为网络名，内容依次为二维码、完整地址和以下说明：

> 二维码仅包含收款地址，请在钱包中选择上方对应网络。

底部按钮“关闭”。二维码保持正方形和四周留白，显示时不做平滑插值；适配主题后仍须有足够对比度。二维码内容直接使用下表地址，不附带金额、支付订单或其他账户。下表是维护者用于其他项目的同一组公开收款地址，应逐字保留大小写、下划线和连字符。

| 网络 | 完整地址 |
| --- | --- |
| Solana · SOL | `GseMb4yCgfhyMvkA7jP6QhMe4e5nMPnxgJqqrA8Aq7eJ` |
| Ethereum · ETH / ERC20 | `0xcB2f6fc5eF905e89cDeE7F2eB59faD9A93043324` |
| TON | `UQATTF8wVv_Q8x42OYyDOUcM1Ti0HA-VdZ0b5zUd78_lEYqj` |
| TRON · TRX / TRC20 | `TXDFyQKRSLt6dmbs3tcJbEJbcHsokbgKSn` |
| Sui · SUI | `0xd61db83d28fc0da34e55b9488d3927fc5b6515cc96c6109c0f8ed451980af4bb` |
| Bitcoin · BTC | `1BhMBUVLySJg3qNgFNxYPFMGbcd4KFxkrK` |
| Dogecoin · DOGE | `DEJ6MMqAjX55YfXXtFQVeYrCbadntYwZCs` |

可直接使用的 JSON：

```json
[
  {
    "network": "Solana · SOL",
    "address": "GseMb4yCgfhyMvkA7jP6QhMe4e5nMPnxgJqqrA8Aq7eJ"
  },
  {
    "network": "Ethereum · ETH / ERC20",
    "address": "0xcB2f6fc5eF905e89cDeE7F2eB59faD9A93043324"
  },
  {
    "network": "TON",
    "address": "UQATTF8wVv_Q8x42OYyDOUcM1Ti0HA-VdZ0b5zUd78_lEYqj"
  },
  {
    "network": "TRON · TRX / TRC20",
    "address": "TXDFyQKRSLt6dmbs3tcJbEJbcHsokbgKSn"
  },
  {
    "network": "Sui · SUI",
    "address": "0xd61db83d28fc0da34e55b9488d3927fc5b6515cc96c6109c0f8ed451980af4bb"
  },
  {
    "network": "Bitcoin · BTC",
    "address": "1BhMBUVLySJg3qNgFNxYPFMGbcd4KFxkrK"
  },
  {
    "network": "Dogecoin · DOGE",
    "address": "DEJ6MMqAjX55YfXXtFQVeYrCbadntYwZCs"
  }
]
```

### 免责条款

页面标题“免责条款”，正文可选择复制，分段显示。附录提供原文。目标项目移植时把邮件领域词语替换为实际处理的数据和操作；无 AI 或翻译功能则删除对应段落，不保留不存在的服务行为。保留原文中的法定责任例外与用户权利段落，不将有条件的责任限制改成绝对免责。

### 开源声明与应用许可

开源声明包含说明文字、实际使用的组件名称和许可证、完整许可证入口、第三方版权与改动说明入口。原组件列表见附录，目标项目按实际依赖增删。完整许可和版权声明随安装包离线提供，保留原文，不以简短中文描述代替全文。

应用许可页面包含适用范围说明和项目完整 LICENSE；原项目为 MIT，版权行 `Copyright (c) 2026 GGBond-xxg`。其他项目使用自己的实际许可与版权所有者信息；复用 BondMail 代码时保留其适用的原版权和许可。

### 隐私条款

显示真实更新日期，按“本地数据、网络通信、翻译与 AI 服务、账户凭据、远程图片与外部链接、权限与后台同步、删除与保留、统计广告与数据出售、联系与反馈”组织段落。仅保留目标项目涉及的项目，并写明数据类型、存储位置、服务接收方、触发方式及删除方式。原项目完整内容见附录，尤其不能把“不追踪”“本机加密”“不经过开发者服务器”等描述自动套到其他项目。

## 配置和源码接入

建议提供一个 AboutConfig，集中管理 appName、appIcon、versionName、tagline、intro、aiCredit、repositoryUrl、issueUrl、releaseUrl、licenseName、licenseAsset、privacyUpdated、privacySections、disclaimerParagraphs、thirdPartyNotices 和 sponsorshipWallets。用主题适配器管理 page/content/onSurface/onSurfaceVariant/primary/outlineVariant 颜色与按钮组件。

BondMail 的公开项目地址：

- 仓库：https://github.com/GGBond-xxg/BondMail
- 反馈：https://github.com/GGBond-xxg/BondMail/issues
- 版本：https://github.com/GGBond-xxg/BondMail/releases/latest

移植到其他项目时，以上三个链接改为该项目的链接；赞助地址不随仓库名改变。

参考文件（路径均相对于 BondMail 仓库根目录）：

| 文件 | 用途 |
| --- | --- |
| app/src/main/java/com/bond/mail/ui/screens/AboutScreens.kt | 关于主页、赞助、免责声明、许可、隐私及共享布局 |
| app/src/main/java/com/bond/mail/ui/components/GroupedContentColumn.kt | M3 分组容器 |
| app/src/main/java/com/bond/mail/ui/components/MailContentDefaults.kt | 24dp 外圆角、0dp 内圆角、3dp 行间距 |
| app/src/main/java/com/bond/mail/data/support/Sponsorship.kt | 7 个公开收款地址的唯一数据源 |
| app/src/main/java/com/bond/mail/ui/components/SponsorshipQr.kt | 离线二维码及主题映射 |
| app/src/main/assets/sponsorship/ | 已生成的二维码 PNG，文件名是原始地址 |
| tools/generate_sponsor_qr.py | 从地址表生成二维码，并解码核对一致性 |
| app/src/main/assets/i18n/zh.json、zh-CHT.json、en.json | 简体中文、繁体中文、英文文案 |
| app/src/main/java/com/bond/mail/ui/MailApp.kt | 关于页路由和前后页面切换接入参考 |
| LICENSE、THIRD_PARTY_NOTICES.md、licenses/ | 本项目及第三方完整版权和许可证 |

源码依赖 BondMail 的主题、按钮、动效、国际化和构建信息封装。移植时将这些接口替换为目标项目对应组件；参考源码不是可直接独立编译的库。二维码可直接复用，也可由目标平台根据原始地址离线生成；原生成方式为 M 纠错级别、4 模块留白、每模块 10px。

## 验收

- 主页及所有子页面浅深色一致，M3 首尾圆角与其他列表一致，长文字与地址不截断。
- 不存在感谢声明入口和页面；开源版权与完整许可证仍可打开。
- 7 个复制结果、二维码解码结果逐字等于对应地址，复制时有成功反馈。
- 顶部返回、系统返回、手势取消和完成均正常，返回保留滚动位置，快速点击不重复开页。
- 版本来自实际构建信息，仓库、反馈和更新链接属于目标项目。
- 隐私、AI 说明、许可证及第三方清单与目标项目实际功能一致。

## BondMail 当前完整中文文案

以下保留原项目实际文案，便于迁移时直接替换应用名和领域内容。隐私更新日期沿用原页面日期，不以此次整理日期代替。

### more

更多

### about

关于

### about_bondmail

关于 BondMail

### about_tagline

专注隐私与多账户管理的本地邮件客户端

### project_intro

项目简介

### project_intro_body

BondMail 是基于 Kotlin 与 Jetpack Compose 构建的开源邮件客户端。邮件、联系人和设置主要保存在你的设备上，应用不设置中转邮件服务器。

### open_source_licenses

开源声明

### open_source_licenses_desc

本应用使用的主要第三方组件

### app_license

应用许可

### app_license_desc

本项目基于 MIT 许可证发布

### privacy_policy

隐私条款

### privacy_policy_desc

了解应用如何处理你的数据

### software_version

软件版本

### check_for_updates

点击检查更新

### checking_for_updates

正在检查更新…

### go_to_github

前往 GitHub

### go_to_github_desc

打开 BondMail 项目主页

### open_source_statement

BondMail 感谢开源社区。本页面列出应用直接使用的主要第三方组件与许可证；各组件的版权归原作者所有。

### open_source_notice

此列表用于提供便捷说明，不替代依赖包内随附的完整版权与许可证文件。实际授权条款以各上游项目发布内容为准。

### privacy_updated

更新日期：2026 年 9 月 23 日

### privacy_local_title

本地数据

### privacy_local_body

邮箱配置、邮件缓存、联系人、草稿和应用设置保存在应用的本地私有存储中，用于提供收发信与离线查看功能。

### privacy_network_title

网络通信

### privacy_network_body

应用会直接连接你选择的 IMAP/SMTP 邮箱服务器；使用 Google 或 Microsoft 登录时，也会连接对应服务商完成授权。BondMail 不通过开发者运营的服务器中转邮件。

### privacy_credentials_title

账户凭据

### privacy_credentials_body

客户端授权码与自定义邮箱密码使用 Android Keystore 加密后保存在本机。Google 和 Microsoft 的令牌由服务商登录组件及其安全缓存管理，BondMail 不获取你的网页登录密码。

### privacy_remote_images_title

远程图片与外部链接

### privacy_remote_images_body

加载邮件中的远程图片可能向图片服务器暴露 IP 地址、访问时间和设备网络信息。你可以在设置中选择始终加载、仅 Wi-Fi 加载或从不加载。外部链接由你确认后交给其他应用打开。

### privacy_permissions_title

权限与后台同步

### privacy_permissions_body

通知权限用于显示新邮件提醒；前台服务、开机启动和唤醒锁用于按所选频率在后台检查邮件。

### privacy_delete_title

删除与保留

### privacy_delete_body

删除邮箱账户或联系人会移除对应的本地资料，不会删除邮箱服务器上的邮件。清除应用数据或卸载应用会移除全部本地缓存与设置。

### privacy_no_tracking_title

统计、广告与数据出售

### privacy_no_tracking_body

BondMail 不含广告，不集成开发者运营的分析或追踪服务，也不会出售你的个人数据。

### privacy_contact_title

联系与反馈

### privacy_contact_body

如对隐私或许可证有疑问，请前往 BondMail 的 GitHub 项目主页提交 Issue。

### sponsor_title

赞助支持

### sponsor_subtitle

支持 BondMail 的持续维护

### sponsor_intro

如果 BondMail 对你有帮助，欢迎自愿赞助支持。感谢每一份支持，所有功能均不以赞助为前提。

### sponsor_network_note

请选择对应网络并核对完整地址。ETH / ERC20 使用 Ethereum 网络，TRC20 使用 TRON 网络。

### sponsor_copy_address

复制地址

### sponsor_copied

地址已复制

### project_ai_credit

项目构想、功能方向和使用反馈由作者主导，绝大部分代码实现、调试与文档编写在 GPT 的协助下完成。

### sponsor_qr

显示二维码

### sponsor_qr_note

二维码仅包含收款地址，请在钱包中选择上方对应网络。

### privacy_ai_title

翻译与 AI 服务

### privacy_ai_body

手动翻译会将标题和可翻译文字发送给所选服务。AI 操作会将原始标题、正文文字、你的要求，以及问答时的当前对话发送给你配置的服务。不包含图片和附件。服务密钥在本机加密保存；关闭助手后不在本地保留 AI 对话，服务商的数据保留与计费遵循其规则。AI 回复仅作为待审核草稿，不自动发送。

### sponsor_qr_short

二维码

### ai_disclaimer_title

免责条款

### ai_disclaimer_subtitle

合法使用、用户责任与第三方服务

### ai_disclaimer_body

BondMail 是邮件管理及辅助工具，不提供、鼓励或授权任何违法用途。请遵守适用法律法规，确保有权访问邮箱、处理邮件及向第三方提供相关内容，不得用于诈骗、骚扰、垃圾邮件、侵犯隐私、侵权或其他违法活动。

用户应对自己配置的账号、接口、技能及收发、转发、上传、发布的内容和操作负责。用户违法、违规或侵权使用所产生的责任，依法由相应责任主体承担；在适用法律允许的范围内，开发者不对用户自行实施的上述行为及其后果承担责任。使用本应用不代表开发者认可或参与用户的行为。

应用按现状提供。在适用法律允许的范围内，开发者不保证功能始终可用、无错误或适合特定目的，对使用或无法使用应用造成的损失不承担责任。重要邮件和配置请自行备份。

AI 摘要、解释和回复草稿及机器翻译可能存在错误、遗漏或不当表达，不代表开发者观点或承诺。采用或发送前请核对原邮件、收件人、事实、金额、日期与措辞；应用不会自动发送 AI 回复，是否采用、修改或发送由你决定。

使用 AI、翻译或其他第三方服务时，相关内容会按功能发送给你配置的服务商。AI 请求包含标题、正文文字及你的输入，不包含图片和附件。服务商的数据处理、费用与可用性适用其自身条款，请确认你有权提供相关内容并妥善保管密钥。

本条款不排除或限制依法不得免除的责任，包括适用法律规定的故意、重大过失等责任，也不影响用户依法享有的权利。责任认定以适用法律和具体事实为准，不能仅凭本条款免除法定责任。

### glass_open_source_details

Liquid Glass 主题使用 AndroidLiquidGlass 的 Backdrop 核心及改编的 Catalog 控件。BondMail 调整了弹窗坐标、绘制层、手势、无障碍、主题与光学参数。原组件遵循 Apache 2.0，完整许可含第 7 节不提供担保及第 8 节责任限制。Liquid Glass 是界面风格名称，本应用与 Apple 无关联，未使用 Apple 的专有界面代码或图像素材。

### view_full_license

查看完整许可与免责条款

### view_third_party_notices

查看第三方版权与改动说明

### app_license_scope

以下 MIT 许可适用于 BondMail 自身代码。第三方组件保留各自版权，依其各自许可发布；包括 Liquid Glass 使用的 Apache 2.0。详见开源声明。

### 当前开源组件清单

| 组件 | 页面声明的许可 |
| --- | --- |
| AndroidLiquidGlass / Backdrop 1.0.6 | Apache License 2.0 |
| MIUIX | Apache License 2.0 |
| theSVG | MIT License (package/tooling; brand rights retained) |
| AndroidX & Jetpack Compose | Apache License 2.0 |
| Kotlin & kotlinx.coroutines | Apache License 2.0 |
| MaterialKolor & Material Color Utilities | MIT / Apache License 2.0 |
| Microsoft Authentication Library (MSAL) | MIT License |
| jsoup | MIT License |
| Jakarta Mail for Android | CDDL 1.1 / GPL 2.0 with Classpath Exception |
| CircularRevealSwitch (Compose adaptation) | MIT License |
| Simple Icons | CC0 1.0 |
| Bootstrap Icons | MIT License |

### 本项目 MIT 许可全文

```text
MIT License

Copyright (c) 2026 GGBond-xxg

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

