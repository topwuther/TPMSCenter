package com.topwuther.tpmscenter.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import android.os.LocaleList
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.topwuther.tpmscenter.R
import com.topwuther.tpmscenter.data.TPMSManager
import com.topwuther.tpmscenter.repository.AppSettingsRepository
import com.topwuther.tpmscenter.repository.BluetoothRepository
import com.topwuther.tpmscenter.repository.TPMSDataRepository
import com.topwuther.tpmscenter.repository.TPMSServiceRepository
import com.topwuther.tpmscenter.ui.widget.TPMSWidget
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TPMSService : LifecycleService() {

    private lateinit var notificationLocales: LocaleList

    companion object {
        private const val CHANNEL_ID = "tpms_service"
        private const val NOTIFICATION_ID = 1001
        val running: Boolean
            get() = TPMSServiceRepository.isRunning.value

        // Survives service destruction so the stopped state reaches the widget.
        private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    override fun onCreate() {
        super.onCreate()
        notificationLocales = resources.configuration.locales
        val repositoryAppSettings = AppSettingsRepository(applicationContext)
        val repositoryTPMSData = TPMSDataRepository(applicationContext)
        val repositoryBluetooth = BluetoothRepository(applicationContext)

        // 必须先创建 Channel
        createNotificationChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification()
        )

        TPMSManager(repositoryAppSettings,
            repositoryTPMSData,
            repositoryBluetooth,
            lifecycleScope) {
            lifecycleScope.launch {
//                Log.d("zzz", "TPMSWidget updateAll")
                TPMSWidget().updateAll(applicationContext)
            }
        }
        TPMSServiceRepository.setRunning(true)
        refreshWidget()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val locales = resources.configuration.locales
        if (locales == notificationLocales) return

        notificationLocales = locales
        createNotificationChannel()
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        refreshWidget()
    }

    override fun onDestroy() {
        TPMSServiceRepository.setRunning(false)
        refreshWidget()
        super.onDestroy()
    }

    private fun refreshWidget() {
        val appContext = applicationContext
        widgetUpdateScope.launch {
            try {
                TPMSWidget().updateAll(appContext)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("TPMSService", "Failed to update widget service state", exception)
            }
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_running))
            .setOngoing(true)
            .build()

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.service_channel_description)
        }

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}
