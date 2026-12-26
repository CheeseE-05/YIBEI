<p align="center">
  <img src="assets/readme/icon.png" width="88" alt="忆杯手记图标">
</p>

<h1 align="center">忆杯手记 · YIBEI</h1>

<p align="center">管理咖啡豆、收藏配方、记录每一次冲煮。支持 Android 和 iOS，可离线使用。</p>

<p align="center">
  <a href="https://github.com/CheeseE-05/YIBEI/releases/latest">下载应用</a> ·
  <a href="docs/RELEASE-2.0.md">2.0 更新日志</a> ·
  <a href="https://github.com/CheeseE-05/YIBEI/issues">问题反馈</a>
</p>

![忆杯手记：豆仓、配方菜单、手动拉花与随杯卡工作室](assets/readme/preview.jpg)

## 功能特性

- **豆仓管理**：记录产地、处理法、烘焙日期和风味，跟踪养豆、开袋与冷冻状态。冷冻豆支持按袋管理库存，冷冻期间暂停计算豆龄。
- **配方菜单**：保存饮品的杯型、容量、用豆量和各层配料。在「调一杯」中选用配方，单次调整不影响菜单。
- **冲煮手记**：通过周历和月历回顾每天的饮品与用豆量，按时间段查看冲煮杯数、常用咖啡豆和风味偏好。
- **手动拉花**：调节奶流，在杯面上铺奶、切纹，用拉花针修饰细节。制作时可沿用配方中的图案或重新绘制。
- **随杯卡**：将配方、风味描述和饮品图片排成卡片，自定义版式与配色，导出用于分享的图片或 A6 打印稿。

<details>
<summary>查看更多界面</summary>

![今天、豆仓、菜单与冲煮统计](assets/readme/overview.jpg)
![Android 和 iOS 的菜单与调一杯](assets/readme/paired-menu.jpg)
![咖啡记录与用豆日历](assets/readme/journal.jpg)
![随杯卡的模板、封面和配色](assets/readme/studio.jpg)

</details>

## 下载安装

| 平台 | 系统要求 | 安装包 |
| --- | --- | --- |
| Android | Android 8.0 及以上，ARM64 | [下载 APK](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/YIBEI-2.0.apk) |
| iOS | iOS 17 及以上 | [下载 IPA](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/YIBEI-2.0.ipa)（需自行签名） |

升级前请先在「设置与数据」中导出备份。Android 安装包使用调试签名，只有签名一致时才能覆盖安装。

## 数据与隐私

无需注册账号。豆仓、配方、冲煮记录和照片保存在本机，可离线使用。更换设备时可通过备份文件迁移数据，也可以单独导出或导入一份配方。

随杯卡的 AI 文案、插画和图片理解功能均为可选项。启用这些功能需要自行配置服务，使用时会向所选服务发送相关文字或图片。

## 从源码构建

[下载 2.0 源码](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/YIBEI-2.0-source.zip) 或克隆本仓库。

| 平台 | 开发环境 | 构建方式 |
| --- | --- | --- |
| Android | JDK 17、Android SDK 37、Build Tools 37.0.0 | 在仓库根目录运行 `./gradlew :app:assembleDebug` |
| iOS | macOS、Xcode 26 或更高版本 | 打开 [BeanBook.xcodeproj](ios/BeanBook.xcodeproj)，选择 `BeanBook` 运行。详见 [iOS 构建指南](ios/README-IOS.md) |

Android 发布构建请运行 `./gradlew :app:assembleRelease`。完成 iOS 设备构建和 IPA 打包后，可运行 `bash tools/package-release.sh` 生成安装包、源码包和校验清单。

## 反馈与支持

欢迎在 [GitHub Issues](https://github.com/CheeseE-05/YIBEI/issues) 提交问题或功能建议。报告问题时，请附上系统版本、复现步骤和预期结果。

[开发者 · 芝士鸡cheeseE](https://space.bilibili.com/397554088) · [第三方声明](THIRD_PARTY_NOTICES.txt)
