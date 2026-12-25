package com.topwuther.tpmscenter.models

import androidx.compose.ui.graphics.Color

data class AppSettings(
    val darkMode: Boolean?, // null: 跟随系统, true: 开启, false: 关闭
    val themeColor: Color,
    val deviceIds: List<String>, // 传感器编号顺序：左前、右前、左后、右后
    val enablePopupAlarm: Boolean,
    val enableVoiceAlarm: Boolean,
    val enableBatteryAlarm: Boolean,
    val enableSignalAlarm: Boolean,
    val pressureUnit: PressureUnit,
    val highTempLimit: Int,
    val lowPressureLimit: Float,
    val highPressureLimit: Float,
    val tempUnit: TempUnit,
)
