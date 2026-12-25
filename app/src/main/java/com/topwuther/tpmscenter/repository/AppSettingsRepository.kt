package com.topwuther.tpmscenter.repository

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.topwuther.tpmscenter.extensions.dataStoreAppSettings
import com.topwuther.tpmscenter.models.AppSettings
import com.topwuther.tpmscenter.models.PressureUnit
import com.topwuther.tpmscenter.models.TempUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

class AppSettingsRepository(
    private val context: Context
) {
    companion object {
        // 深色模式
        private val DARK_MODE =
            booleanPreferencesKey("dark_mode")
        // 强调色
        private val THEME_COLOR =
            intPreferencesKey("theme_color")
        // 传感器列表
        private val DEVICE_IDS =
            stringPreferencesKey("device_ids")
        // 弹窗通知
        private val POPUP_ALARM =
            booleanPreferencesKey("popup_alarm")
        // 语音通知
        private val VOICE_ALARM =
            booleanPreferencesKey("voice_alarm")
        // 电池报警
        private val BATTERY_ALARM =
            booleanPreferencesKey("battery_alarm")
        // 信号丢失报警
        private val SIGNAL_ALARM =
            booleanPreferencesKey("signal_alarm")
        // 压力单位
        private val PRESSURE_UNIT =
            stringPreferencesKey("pressure_unit")
        // 温度单位
        private val TEMP_UNIT =
            stringPreferencesKey("temp_unit")
        // 低压警报值
        private val PRESSURE_MIN =
            floatPreferencesKey("pressure_min")
        // 高压警报值
        private val PRESSURE_MAX =
            floatPreferencesKey("pressure_max")
        // 高温警报值
        private val TEMP_MAX =
            intPreferencesKey("temp_max")
    }

    val darkMode: Flow<Boolean> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[DARK_MODE]
        }
    val themeColor: Flow<Color> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[THEME_COLOR]?.let { Color(it) }
        }
    val deviceIds: Flow<List<String>> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            val type = object : TypeToken<List<String>>() {}.type
            Gson().fromJson(preferences[DEVICE_IDS], type)
        }
    val popupAlarm: Flow<Boolean> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[POPUP_ALARM]
        }
    val voiceAlarm: Flow<Boolean> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[VOICE_ALARM]
        }
    val batteryAlarm: Flow<Boolean> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[BATTERY_ALARM]
        }
    val signalAlarm: Flow<Boolean> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[SIGNAL_ALARM]
        }
    val pressureUnit: Flow<PressureUnit> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[PRESSURE_UNIT]?.let {
                PressureUnit.valueOf(it)
            }
        }
    val tempUnit: Flow<TempUnit> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[TEMP_UNIT]?.let {
                TempUnit.valueOf(it)
            }
        }
    val pressureMin: Flow<Float> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[PRESSURE_MIN]
        }
    val pressureMax: Flow<Float> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[PRESSURE_MAX]
        }
    val tempMax: Flow<Int> =
        context.dataStoreAppSettings.data.mapNotNull { preferences ->
            preferences[TEMP_MAX]
        }

    suspend fun save(newSettings: AppSettings) {
        context.dataStoreAppSettings.edit { settings ->
            newSettings.darkMode?.let {
                settings[DARK_MODE] = it
            }
            settings[THEME_COLOR] = newSettings.themeColor.toArgb()
            settings[DEVICE_IDS] = Gson().toJson(newSettings.deviceIds)
            settings[POPUP_ALARM] = newSettings.enablePopupAlarm
            settings[VOICE_ALARM] = newSettings.enableVoiceAlarm
            settings[BATTERY_ALARM] = newSettings.enableBatteryAlarm
            settings[SIGNAL_ALARM] = newSettings.enableSignalAlarm
            settings[PRESSURE_UNIT] = newSettings.pressureUnit.name
            settings[TEMP_UNIT] = newSettings.tempUnit.name
            settings[PRESSURE_MIN] = newSettings.lowPressureLimit
            settings[PRESSURE_MAX] = newSettings.highPressureLimit
            settings[TEMP_MAX] = newSettings.highTempLimit
        }
    }
}