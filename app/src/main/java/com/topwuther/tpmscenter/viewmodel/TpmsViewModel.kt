package com.topwuther.tpmscenter.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.topwuther.tpmscenter.models.AppSettings
import com.topwuther.tpmscenter.models.PressureUnit
import com.topwuther.tpmscenter.models.TempUnit
import com.topwuther.tpmscenter.models.TirePosition
import com.topwuther.tpmscenter.models.TireState
import com.topwuther.tpmscenter.repository.AppSettingsRepository
import com.topwuther.tpmscenter.repository.TPMSDataRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TpmsViewModel(
    private val repositoryAppSettings: AppSettingsRepository,
    private val repositoryTPMSData: TPMSDataRepository
) : ViewModel() {
    // App Settings
    val darkMode = repositoryAppSettings.darkMode
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )
    val themeColor = repositoryAppSettings.themeColor
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            Color(0xFF6750A4)
        )
    val deviceIds = repositoryAppSettings.deviceIds
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
    val popupAlarm = repositoryAppSettings.popupAlarm
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )
    val voiceAlarm = repositoryAppSettings.voiceAlarm
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )
    val batteryAlarm = repositoryAppSettings.batteryAlarm
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )
    val signalAlarm = repositoryAppSettings.signalAlarm
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )
    val pressureUnit = repositoryAppSettings.pressureUnit
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PressureUnit.BAR
        )
    val tempUnit = repositoryAppSettings.tempUnit
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            TempUnit.CELSIUS
        )
    val pressureMin = repositoryAppSettings.pressureMin
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            2.0f
        )
    val pressureMax = repositoryAppSettings.pressureMax
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            2.8f
        )
    val tempMax = repositoryAppSettings.tempMax
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            65
        )

    fun save(settings: AppSettings) {
        viewModelScope.launch {
            repositoryAppSettings.save(settings)
        }
    }

    // TPMS Data
    private val tireStates = mutableMapOf<TirePosition, StateFlow<TireState>>()
    fun getTireState(position: TirePosition) =
        tireStates.getOrPut(position) {
            repositoryTPMSData.getTireState(position)
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5000),
                    TireState()
                )
        }
}