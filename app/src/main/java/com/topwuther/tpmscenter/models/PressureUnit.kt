package com.topwuther.tpmscenter.models

enum class PressureUnit(val label: String, val factor: Float) {
    BAR("bar", 1.0f),
    PSI("psi", 14.5038f),
    KPA("kpa", 100f)
}