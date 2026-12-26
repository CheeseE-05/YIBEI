# 忆杯手记 · iOS 构建指南

## 开发环境

- macOS，安装 Xcode 26 或更高版本
- 最低部署版本：iOS 17
- 工程：`ios/BeanBook.xcodeproj`，Scheme：`BeanBook`

## 在 Xcode 中运行

打开 `BeanBook.xcodeproj`，选择 `BeanBook` 和目标设备，执行 **Product → Run**。在真机上运行时，请先在 **Signing & Capabilities** 中选择开发团队，按需调整 Bundle Identifier。

## 命令行构建

以下命令均在仓库根目录执行。

### 模拟器

```sh
bash ios/scripts/build-simulator.sh
```

如需生成界面截图，运行 `bash ios/scripts/run-simulator-screenshots.sh --skip-build`。

### 真机安装包

```sh
bash ios/scripts/build-device-unsigned.sh
bash ios/scripts/package-ipa.sh
```

IPA 和 SHA-256 校验文件位于 `dist/`。脚本默认生成未签名的 IPA，安装到设备前需使用有效的开发证书和描述文件签名。

## GitHub Actions

在仓库的 **Actions** 页面中手动运行 [iOS 构建工作流](../.github/workflows/ios-unsigned.yml)，可生成未签名 IPA 和可选的模拟器截图。
