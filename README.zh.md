# TPMS Center

[English](README.md) · 简体中文

TPMS Center 是一款支持 Android 手机和车机的胎压监测应用，通过低功耗蓝牙（BLE）接收兼容传感器的广播数据。

## 主要功能

- 实时查看四个轮胎的胎压、胎温、传感器电量和状态。
- 支持自定义高压、低压和高温阈值，并在应用内显示异常提示。
- 胎压单位可选 bar、psi 或 kPa，胎温单位可选 °C 或 °F。
- 通过前台服务在后台持续监测，并可在桌面小组件中快速查看胎压。

![TPMS Center 桌面小组件预览](app/src/main/res/drawable/tpms_widget_preview.png)

## 快速开始

1. 在支持 BLE 且运行 Android 8.0（API 26）或更高版本的手机或车机上开启蓝牙，打开应用并按提示授权。
2. 打开「系统偏好设置」，在「传感器绑定」中将传感器 ID 填入对应轮位，然后点击「保存」。每个输入框最多接受六位十六进制字符。
3. 返回主界面查看数据。如需在桌面查看胎压，可从桌面启动器的小组件列表添加「胎压速览」。

应用支持使用 WLP BLE 广播格式且服务 UUID 为 `0xFBB0` 的传感器。

## 从源码构建

使用 Android Studio 打开项目，并安装 Android SDK Platform 37.1。项目配置 Gradle 守护进程使用 JetBrains Runtime 21。在仓库根目录运行以下命令构建调试版 APK。

```sh
./gradlew :app:assembleDebug
```

Windows 下请运行 `gradlew.bat :app:assembleDebug`。APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`。

## 赞助项目

扫描下方二维码即可赞助 TPMS Center。付款时可以在备注中注明希望这笔款项用于哪个项目的哪项功能，例如「TPMS Center 的桌面小组件」。

<img src="docs/wechat-sponsor.jpg" alt="TPMS Center 赞助二维码" width="300">

## 许可证

TPMS Center 采用 [GNU 通用公共许可证第 3 版（GPL v3）](LICENSE)。
