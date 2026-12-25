# TPMS Center

English · [简体中文](README.zh.md)

TPMS Center is a tire pressure monitoring app for Android phones and Android car head units. It reads Bluetooth Low Energy (BLE) broadcasts from compatible sensors.

## Features

- Live pressure, temperature, sensor battery level, and status for four tires.
- On-screen warnings with configurable thresholds for high and low pressure and high temperature.
- Pressure in bar, psi, or kPa and temperature in °C or °F.
- Background monitoring through a foreground service, plus a home screen widget for checking tire pressure at a glance.

![TPMS Center home screen widget preview](app/src/main/res/drawable/tpms_widget_preview.png)

## Getting started

1. On an Android phone or car head unit running Android 8.0 (API 26) or newer with BLE support, turn on Bluetooth, open the app, and follow its permission prompts.
2. Open **Settings**. Under **Sensor binding**, enter the sensor IDs for the corresponding wheel positions and tap **Save**. Each field accepts up to six hexadecimal characters.
3. Return to the dashboard to view readings. To see tire pressure on your home screen, add the **Tire Pressure** widget from your launcher’s widget picker.

The app reads sensors that use the WLP BLE broadcast format with service UUID `0xFBB0`.

## Build from source

Open the project in Android Studio with Android SDK Platform 37.1 installed. The Gradle daemon is configured to use JetBrains Runtime 21. To build a debug APK from the repository root, run the Gradle wrapper.

```sh
./gradlew :app:assembleDebug
```

On Windows, run `gradlew.bat :app:assembleDebug`. The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Support the project

Scan the QR code below to support TPMS Center. You can use the payment note to specify the project and feature you’d like to support, for example, “TPMS Center – home screen widget”.

<img src="docs/wechat-sponsor.jpg" alt="TPMS Center sponsorship QR code" width="300">

## License

TPMS Center is licensed under the [GNU General Public License, version 3](LICENSE).
