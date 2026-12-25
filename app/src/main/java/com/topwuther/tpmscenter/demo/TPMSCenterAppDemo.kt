package com.topwuther.tpmscenter.demo

import android.util.Log
import androidx.compose.runtime.*
import com.topwuther.tpmscenter.models.AppSettings
import com.topwuther.tpmscenter.models.TireState
import com.topwuther.tpmscenter.models.TireStatus
import com.topwuther.tpmscenter.models.isSignalLost
import com.topwuther.tpmscenter.ui.TPMSCenterApp
import com.topwuther.tpmscenter.viewmodel.TpmsViewModel
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Demo-only data and in-memory event handling; replace this entry to use a real data source. */
@Composable
fun TPMSCenterAppDemo(
    viewModel: TpmsViewModel,
    animateReadings: Boolean = true
) {
    val tireStates = remember {
        mutableStateListOf(
            TireState(batteryVoltage = 2.45f, temperature = 35, pressure = 1.7f), // 模拟低电量电压
            TireState(batteryVoltage = 2.51f, temperature = 36, pressure = 3.3f),
            TireState(batteryVoltage = 1.85f, temperature = 34, status = TireStatus.LEAK, pressure = 3.1f),
            TireState() // 右后：暂无信号
        )
    }

    LaunchedEffect(animateReadings) {
        while (animateReadings) {
            delay(2000)
            for (i in tireStates.indices) {
                val current = tireStates[i]
                if (current.isSignalLost()) continue
                val deltaP = (Random.nextFloat() - 0.5f) * 0.04f
                val deltaT = Random.nextInt(-1, 2)
                val newStatus = when {
                    i == 2 && current.pressure < 1.9f -> TireStatus.LEAK
                    Random.nextFloat() < 0.05f -> TireStatus.entries.random()
                    else -> current.status
                }
                
                // 保持特定的模拟报警状态稳定更新
                val nextP = (current.pressure + deltaP).coerceIn(1.7f, 3.0f)
                val nextT = (current.temperature + deltaT).coerceIn(20, 80)

                tireStates[i] = current.copy(
                    pressure = nextP,
                    temperature = nextT,
                    status = newStatus
                )
            }
        }
    }
}
