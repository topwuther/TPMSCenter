package com.topwuther.tpmscenter.models

import androidx.annotation.StringRes
import com.topwuther.tpmscenter.R

enum class TireStatus(@StringRes val labelRes: Int, val isError: Boolean = false) {
    NORMAL(R.string.status_normal),
    LEAK(R.string.status_leak, true),
    INFLATE(R.string.status_inflate),
    FIRST_TIME(R.string.status_first_time),
    POWER_ON(R.string.status_power_on),
    PERIODIC(R.string.status_periodic)
}
