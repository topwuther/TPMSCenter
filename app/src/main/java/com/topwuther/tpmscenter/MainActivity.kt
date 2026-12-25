package com.topwuther.tpmscenter

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.topwuther.tpmscenter.models.AppSettings
import com.topwuther.tpmscenter.models.TirePosition
import com.topwuther.tpmscenter.repository.AppSettingsRepository
import com.topwuther.tpmscenter.repository.TPMSDataRepository
import com.topwuther.tpmscenter.ui.TPMSCenterApp
import com.topwuther.tpmscenter.ui.widget.TPMSWidget
import com.topwuther.tpmscenter.viewmodel.TpmsViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repositoryAppSettings = AppSettingsRepository(applicationContext)
        val repositoryTPMSData = TPMSDataRepository(applicationContext)
        setContent {
            val viewModel: TpmsViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        TpmsViewModel(repositoryAppSettings, repositoryTPMSData)
                    }
                }
            )

            TPMSCenterApp(
                settings = AppSettings(
                    darkMode = viewModel.darkMode.collectAsState().value,
                    themeColor = viewModel.themeColor.collectAsState().value,
                    deviceIds = viewModel.deviceIds.collectAsState().value,
                    enablePopupAlarm = viewModel.popupAlarm.collectAsState().value,
                    enableVoiceAlarm = viewModel.voiceAlarm.collectAsState().value,
                    enableBatteryAlarm = viewModel.batteryAlarm.collectAsState().value,
                    enableSignalAlarm = viewModel.signalAlarm.collectAsState().value,
                    pressureUnit = viewModel.pressureUnit.collectAsState().value,
                    tempUnit = viewModel.tempUnit.collectAsState().value,
                    lowPressureLimit = viewModel.pressureMin.collectAsState().value,
                    highPressureLimit = viewModel.pressureMax.collectAsState().value,
                    highTempLimit = viewModel.tempMax.collectAsState().value,
                ),
                tireStates = listOf(
                    viewModel.getTireState(TirePosition.FRONT_LEFT).collectAsState().value,
                    viewModel.getTireState(TirePosition.FRONT_RIGHT).collectAsState().value,
                    viewModel.getTireState(TirePosition.REAR_LEFT).collectAsState().value,
                    viewModel.getTireState(TirePosition.REAR_RIGHT).collectAsState().value,
                ),
                onSaveSettings = { settings ->
//                    Log.d("zzz", "save settings: $settings")
                    viewModel.save(settings)
                    lifecycleScope.launch {
//                        Log.d("zzz", "TPMSWidget updateAll")
                        TPMSWidget().updateAll(applicationContext)
                    }
                }
            )
        }
    }
}
