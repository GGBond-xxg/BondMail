# BondMail Gmail / Microsoft OAuth 配置

BondMail 已在 `app/src/main/assets/oauth/` 中随 APK 提供 Gmail 与 Microsoft 的 public-client JSON，新安装无需先导入文件，直接点击 Google / Microsoft 登录即可开始授权。内置文件与维护者提供的 `Gmail.json`、`Outlook.json` 内容一致；Outlook 与 Microsoft 365 共用微软配置。

## 默认配置、替换与恢复

- Gmail 默认项目为 `bondmail-android`，Android 客户端为 `174649301351-di1b79lu7lo0eo90oq4jnt3irqrpmrs2.apps.googleusercontent.com`。
- Microsoft 默认客户端为 `bce11a3f-f9ad-425a-bc98-4e9e561e8ba9`，支持个人与组织账户，租户为 `common`。
- 运行时替换：添加邮箱 → Gmail / Outlook / Microsoft 365 → 自定义 API 配置，选择 JSON 文件或粘贴后保存。页面显示当前使用内置还是自定义配置。
- 恢复默认：同一位置点击“恢复内置配置”。此操作只移除该服务商导入的客户端配置；不删除邮箱、邮件或 Google / Microsoft 授权。微软客户端实例会重新加载，切换客户端后已有邮箱可能需要重新授权。
- 后续版本替换默认值：修改 `app/src/main/assets/oauth/gmail.json` 或 `outlook.json` 后重新构建。已有用户导入的自定义配置会继续优先使用，直到用户主动恢复内置配置。

内置 JSON 不能替代服务商后台的应用登记或审核。APK 的包名和签名证书必须与 Google Cloud / Microsoft Entra 配置匹配；使用不同签名重新打包或开启 Play App Signing 时，需要登记实际分发证书。Gmail 的受限范围审核状态独立于打包配置，尚未通过审核时仍可能显示未经验证的警告。

手动导入的配置会保存到应用私有目录 `files/oauth_clients/`，优先级高于 APK 内置配置，且不会写入 Room、DataStore 或日志。Access Token 仍只用于当前 IMAP/SMTP 操作，不作为邮箱密码保存。

## Gmail

1. 在 Google Cloud 项目中启用 Gmail API。
2. 配置 OAuth 同意屏幕；测试状态下自行加入测试用户。
3. 为 `com.bond.mail` 和实际 APK 签名 SHA-1 创建 Android OAuth 客户端。
4. 下载 Android/installed 客户端 JSON。
5. 发布者可把 JSON 保存为 `app/src/main/assets/oauth/gmail.json`；或者在 BondMail 的 Gmail 添加页面底部粘贴或选择 JSON。此模式不需要域名。

Android 客户端由 Google Play services 根据包名和签名 SHA-1 自动匹配。BondMail 也兼容同项目的 Web 客户端 JSON；仅在 Web 模式下调用 `requestOfflineAccess(clientId)`。

请求范围：

- `https://mail.google.com/`
- `openid`
- `email`
- `profile`

## Outlook / Hotmail / Live

1. 在 Microsoft Entra 创建支持个人 Microsoft 账户的应用。
2. 添加 Android 平台，包名使用 `com.bond.mail`，签名哈希使用实际构建证书。
3. 下载或编写 MSAL JSON，保持 `account_mode` 为 `MULTIPLE`。
4. `redirect_uri` 必须以 `msauth://com.bond.mail/` 开头，并包含实际签名哈希。
5. 发布者可把 JSON 保存为 `app/src/main/assets/oauth/outlook.json`；或者在 Outlook 添加页面底部粘贴或选择 JSON。

MSAL 从“手动导入配置 → APK 内置配置”的优先级链创建客户端。Manifest 仅限定 `msauth://com.bond.mail/`，不再写死某个维护者的签名路径。

请求范围：

- `https://outlook.office.com/IMAP.AccessAsUser.All`
- `https://outlook.office.com/SMTP.Send`

## 安全约束

- APK 可以内置移动端 public-client 所需的 Client ID、包名、签名哈希和重定向 URI；这些标识本身不是客户端密钥。
- 不在仓库或 APK 中写入 Client Secret、私钥、Access Token、Refresh Token、授权码或邮箱密码。
- 不记录 Access Token、Refresh Token、授权码或完整邮箱正文。
- 不把 OAuth Token 存为普通邮箱密码。
- 新增或重新授权账户时，必须先用短期令牌通过 IMAP 与 SMTP 验证，再更新本地账户。

## 本次验证（2026-12-11）

- 两个内置 JSON 与维护者提供的文件按 JSON 内容逐项比较一致；最终优化 APK 也已检查包含相同文件。
- Debug 与 performance 构建通过；performance 的关键 Lint 检查通过，APK 签名与现有 v1.6.5.16 安装包一致，微软回调中的 Base64 哈希与此证书相符。
- 126 项 JVM 单元测试通过。
- 小米实机上 4 项 `OAuthClientDefaultsTest` 通过：首次默认加载、Google 覆盖持久化和恢复、Outlook/M365 共用覆盖及恢复、损坏配置恢复和服务商隔离。测试存储位于独立缓存目录，不覆盖实际邮箱配置。Gradle 的设备测试执行器缺少离线 UTP 依赖，已改用 ADB 执行已编译的同一测试 APK。
- 手动验证 Gmail 配置页：显示内置状态，保存相同 Client ID 的自定义 JSON 后显示自定义状态和恢复按钮；点击恢复后回到内置状态、清空编辑框。没有重新发起 Google 授权。
- 已构建 `releases/oauth-defaults/BondMail-oauth-defaults.apk` 并在已连接真机覆盖安装。保持现有版本号，此文件未作为新版本发布。
- 完整 `lintDebug` 仍有一处原有错误：`JsonI18n.kt:75` 在 Composable 中通过 `Locale.getDefault()` 读取非可观察的语言设置（`NonObservableLocale`）；本次未修改该文件，也未将完整 Lint 声称为通过。
