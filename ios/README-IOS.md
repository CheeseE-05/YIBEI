# 忆杯手记 iOS 2.0 · Build 19

在 Xcode 打开 `ios/BeanBook.xcodeproj` 并选择 `BeanBook` scheme。部署目标为 iOS 17，Bundle ID 为 `com.brewkin.beanbook.ios`。

## 导航与浮层

`BrewMotion.swift` 负责卡片同步浮入、选杯转场与成杯小票。制作记录持久化成功、确认面板收起后开始播放。详情页测量杯图位置，供小票退场时对齐。支持轻点跳过，并响应系统「减弱动态效果」。

`MenuView.swift` 让菜单和调一杯共用双栏网格，第三款饮品从第二行左侧开始排列。

`RootView.swift` 保留各页的独立导航栈。四个浏览图标使用 `UITabBar`。长按时由 `UIContextMenuInteraction` 展开原生菜单，可直接进入两种记录、豆仓操作、菜单管理或设置。橙色杯标是只有轻点操作的 `UIButton`，打开「调一杯」。

系统支持时，卡片和按钮使用 `glassEffect` 与 `Glass.interactive()`，调一杯按钮使用 `prominentGlass`，分段选择使用系统 `Picker`。面板内的大块内容共用系统材质，小按钮可独立响应。评分环、杯图和选中日期在附近投出柔和的颜色。iOS 26 及以上使用系统缩放转场，面板拉到最大时，材质会跟随系统调整。较早系统使用系统材质。系统弹窗、相机、相册及分享仍由系统呈现。

## 数据与图案

长按「今天」选择「查看豆子记录」，按日查看每次使用的豆名和实际克数。点一行可打开对应的咖啡详情。

`Store.swift` 区分保存菜单、制作记录、自由创作和编辑。`Models.swift` 中的 `menu` 和 `recipes` 分别存储配方与历史；冷冻记录保留分包规格 `frozenPack`、实际用量 `beanGrams` 和库存扣量 `stockGrams`。旧备份首次导入会生成独立菜单。

`LatteStudio.swift` 在本机绘制并保存杯面图案。`Components.swift` 的 `CupCanvasView` 用于调配、缩略图、详情和随杯卡。拿铁杯加奶泡后可手动拉花，制作时可沿用或重新绘制。棉纸版杯图优先显示手动拉花，其余根据配方匹配手绘插画。资源位于 `BeanBook/Assets.xcassets`。

## 构建与运行

从仓库根目录执行以下命令。模拟器目标使用本地已安装的 iOS 运行时。也可直接在 Xcode 选择目标设备运行。

```sh
bash ios/scripts/build-simulator.sh
bash ios/scripts/run-simulator-screenshots.sh --skip-build
```

构建未签名真机应用并封装成 IPA 时执行以下命令。

```sh
bash ios/scripts/build-device-unsigned.sh
bash ios/scripts/package-ipa.sh
```

默认输出 `dist/BeanBook-2.0-unsigned.ipa` 和校验文件。真机安装需要有效的开发者签名和对应的描述文件。也可在工程的 Signing & Capabilities 选择个人或团队签名后直接运行。

`.github/workflows/ios-unsigned.yml` 提供手动构建与可选的模拟器截图任务。2.0 的本地验证使用 iOS 26.5 SDK 和模拟器，未在 iOS 27 或实体设备上验证。
