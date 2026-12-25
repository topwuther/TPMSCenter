package com.topwuther.tpmscenter.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat.startForegroundService
import com.topwuther.tpmscenter.service.TPMSService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            val intent = Intent(context, TPMSService::class.java)
            startForegroundService(context, intent)

            Log.d("zzz", "Successfully started TPMSService.")
        } catch (e: Exception) {
            Log.e("zzz", "Failed to start TPMSService.", e)
        }
    }
}