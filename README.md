# 忆杯手记 · YIBEI 2.0

从第一袋咖啡豆到下一杯配方。你可以查看咖啡豆的赏味期和余量，按层调配饮品，记录每杯的口感、评分和笔记，再为喜欢的配方做一张随杯卡。豆仓、调配和日记都能离线使用。

[Android · arm64 APK](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/Yibei-2.0-arm64-test.apk) · [iOS · 未签名 IPA](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/BeanBook-2.0-unsigned.ipa) · [SHA-256 校验值](https://github.com/CheeseE-05/YIBEI/releases/download/v2.0/SHA256SUMS.txt)

升级前先在「设置与数据」导出备份。Android 测试包使用调试签名，签名与已装版本不同时无法直接覆盖。iOS 包需要自行签名才能安装。

![今天、调一杯、我的豆仓和配方日记](assets/readme/overview.jpg)

## 底栏与快捷操作

左侧四个图标依次是今天、豆仓、配方和统计。轻点切页，或按住选中块直接左右滑动，松手停在目标页。豆仓状态、配方筛选、统计范围和随杯卡尺寸也可以滑选。

长按任意底栏图标打开快捷菜单。可以滑到选项后松手，也可以先松手再点选，点菜单外取消。长按书本图标可以直接为最近一杯制作随杯卡。

![两端快捷操作](assets/readme/shortcuts.jpg)

## 调一杯

轻点右下角橙色杯标进入调配页。长按杯标可以直接选「杯型与容量」「选择咖啡豆」或「自定义原料」。

点顶部杯名切换高球杯、郁金香杯和陶瓷拿铁杯。换杯保留每层的克重和顺序。两款透明玻璃杯可以从侧面看到分层，陶瓷拿铁杯从杯口看液面。浓缩或冷萃搭配奶类时会出现叶形拉花。

![高球杯、郁金香杯与陶瓷拿铁杯](assets/readme/glasses.jpg)

- 从 180、250、350、420、500、600 克中选一个常用规格，或自行输入 30 至 2000 之间的整数。容量指可装入的原料总克重。装满后停止倒入，低于当前净重的规格无法选中。
- 选择咖啡豆，或直接调配。横滑底部原料盘，按住原料倒入，松手停止。Android 也能轻点定量加入。左侧显示净重和余量，右侧可撤销、搅拌、恢复分层和清空。横滑杯子下方的分层列表，轻点一层修改克重或删除。
- 保存配方时一并记住杯型和容量。编辑只修改原记录，不重复扣减库存。「再调一杯」按原规格和配方开始新的一杯。普通调配时选择的杯子会成为下一杯的默认值。

![调配页和杯型选择面板](assets/readme/maker.jpg)

## 记录与分享

「今天」标出本周有调配记录的日子。豆仓支持添加咖啡豆、上传照片、抠图、按状态筛选和查看关联配方。配方日记按日期整理饮品，可按本月和高分筛选。点进详情查看原料分层、用豆、价格、评分和笔记。统计页展示冲煮频率、用豆量和风味偏好。

![豆子详情、配方详情、随杯卡和统计](assets/readme/journal.jpg)

随杯卡工作室提供棉纸、黑卡和留白三种版式。棉纸版用细线分隔产地和品名，右侧预留价格位置。选择「杯图」时，工作室会根据咖啡配方的杯型和奶类原料匹配手绘插画。没有对应插画的配方、黑卡和留白版仍显示实际分层杯图。

在上方切换社交尺寸与 A6 打印。点「设计」调整方向、模板、主题色、封面和文字，点「布局」拖动或隐藏元素。也可以导入图片，或使用 AI 插画和文案。右上角保存到配方，点右下角橙色分享图标，选择「导出到相册」或「分享与打印」。

![随杯卡工作室、卡片设计、布局和深色模式](assets/readme/studio.jpg)

在「配方日记 → 设置与数据」切换外观、备份或迁移本机数据。AI 文案、插画与图片理解需自行配置相应服务。

![深色模式、设置、添加咖啡豆和保存配方](assets/readme/appearance.jpg)

## 构建

| 平台 | 版本 | 工程与工具 |
| --- | --- | --- |
| Android | 2.0 · 28 | 根目录 Gradle 工程，Kotlin / Compose，JDK 17、Android SDK 37、Build Tools 37.0.0 |
| iOS | 2.0 · 8 | `ios/BeanBook.xcodeproj`，SwiftUI + UIKit，最低 iOS 17，使用 Xcode 26 或更新版本构建 |

Android 在根目录运行 `./gradlew :app:assembleDebug`，发布构建运行 `./gradlew :app:assembleRelease`。Release 仅支持 arm64-v8a，未配置 `keystore.properties` 时使用调试签名。正式更新需要与原应用相符的签名。内置本地抠图模型位于 `app/src/main/assets/u2netp.onnx`。

iOS 详见 [iOS 构建与签名](ios/README-IOS.md)。应用标识为 `com.brewkin.beanbook` 和 `com.brewkin.beanbook.ios`。运行 `bash tools/package-github.sh` 可将双端源码、预览图和构建脚本打包至 `dist/yibei2.0-github.zip`。

[版本说明](docs/RELEASE-2.0.md) · [第三方声明](THIRD_PARTY_NOTICES.txt)

开发者 **芝士鸡cheeseE** · [B 站主页](https://space.bilibili.com/397554088)
