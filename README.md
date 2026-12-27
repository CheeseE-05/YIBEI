<p align="center">
  <img src="assets/readme/icon.png" width="88" alt="忆杯手记图标">
</p>

<h1 align="center">忆杯手记 · YIBEI</h1>

<p align="center">一款适用于 Android 和 iOS 的离线咖啡手记，支持豆仓管理、配方管理与冲煮日历。</p>

<p align="center">
  <a href="https://github.com/CheeseE-05/YIBEI/releases/latest">下载应用</a> ·
  <a href="docs/RELEASE-2.0.md">2.0 更新日志</a> ·
  <a href="https://github.com/CheeseE-05/YIBEI/issues">问题反馈</a>
</p>

![忆杯手记 2.0：豆仓、配方菜单、冲煮日历与首页](assets/readme/preview.jpg)

## 忆杯手记 2.0

### 新版豆仓管理

按养豆、冲煮和冷冻状态管理咖啡豆。豆龄从烘焙日开始计算，自动扣除冷冻天数。冷冻豆可设置每袋克数，库存按整袋扣减，冲煮记录则保留每杯的实际用量。

### 配方管理

将常用配方存入「菜单」，预设每杯的用豆量、配料比例、杯型和容量。通过「调一杯」制作时，可以临时换豆或调整配料，不会改写原配方。新创作的饮品也可以在记录时加入菜单。

### 冲煮日历

通过周历或月历回顾每天的冲煮情况。「咖啡记录」展示饮品、配料和制作时间，「豆子记录」列出每次使用的咖啡豆和克数。

### 全新界面

首页、豆仓、菜单与统计采用统一的液态玻璃设计。双栏菜单便于对照饮品，长按底部导航图标即可查看记录、切换豆子状态或管理配方。

<details>
<summary>查看功能截图</summary>

**豆仓与冷冻分包**

![切换咖啡豆状态、设置冷冻日期与分包克数](assets/readme/freezer.jpg)

**配方菜单与调一杯**

![Android 和 iOS 的双栏菜单与选杯界面](assets/readme/paired-menu.jpg)

**冲煮日历与统计**

![咖啡记录、豆子记录与冲煮统计](assets/readme/journal.jpg)

**底部导航与快捷菜单**

![长按今天、豆仓、菜单和统计时的快捷操作](assets/readme/shortcuts.jpg)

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
