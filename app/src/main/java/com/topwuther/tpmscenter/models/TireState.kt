package com.topwuther.tpmscenter.models

data class TireState(
    val batteryVoltage: Float = 3.0f,
    val pressure: Float = 0f,
    val temperature: Int = 0,
    val status: TireStatus = TireStatus.NORMAL
)

internal fun TireState.isSignalLost(): Boolean = this == TireState()