# 忆杯手记 iOS 2.0 · Build 8

在 Xcode 打开 `ios/BeanBook.xcodeproj` 并选择 `BeanBook` scheme。部署目标为 iOS 17，Bundle ID 为 `com.brewkin.beanbook.ios`。

## 界面

`RootView.swift` 保留各页独立的导航栈。浏览区使用 `UITabBar`，切页时的滑块和拖动交给系统处理。长按浏览图标通过 `UIContextMenuInteraction` 展开 `UIMenu`。右侧杯标使用带主操作和菜单的 `UIButton`，轻点进入调配，长按展开快捷操作。进入详情和编辑子页时收起底栏。

iOS 26 及以上使用系统 `prominentGlass` 按钮、SwiftUI `glassEffect` 卡片和系统菜单。筛选、口感、甜度和随杯卡尺寸等使用 `Picker` 的 `.segmented` 样式。动画、菜单位置、顺序与触感由系统决定。低版本使用系统材质与兼容按钮。请使用 Xcode 26 或以上版本构建。

调配页、配方缩略图、详情页和随杯卡中的分层杯图共用 `Components.swift` 中的 `CupCanvasView`。三款杯子按各自比例绘制，液面高度由杯壁截面和当前克重决定。棉纸模板在 `PromoCardView.swift` 中根据杯型和原料匹配手绘插画。插画、图标、杯身和咖啡豆素材位于 `BeanBook/Assets.xcassets`。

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
