package com.topwuther.tpmscenter.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-local service state shared by TPMSService and its widget.
 * Keep this in memory: a new process must not inherit a stale running flag.
 * The service and widget must run in the same application process.
 */
object TPMSServiceRepository {
    private val mutableRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = mutableRunning.asStateFlow()

    internal fun setRunning(running: Boolean) {
        mutableRunning.value = running
    }
}
