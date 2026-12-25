package com.topwuther.tpmscenter.models

internal data class TpmsWidgetState(
    val pressureUnit: PressureUnit = PressureUnit.BAR,
    var frontLeft: TireState = TireState(),
    var frontRight: TireState = TireState(),
    var rearLeft: TireState = TireState(),
    var rearRight: TireState = TireState(),
)