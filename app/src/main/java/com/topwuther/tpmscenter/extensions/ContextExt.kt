package com.topwuther.tpmscenter.extensions

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

internal val Context.dataStoreAppSettings: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings"
)

internal val Context.dataStoreTPMSData: DataStore<Preferences> by preferencesDataStore(
    name = "tpms_data"
)

fun Context.isBluetoothEnabled(): Boolean? {
    val bluetoothManager =
        getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    val bluetoothAdapter = bluetoothManager?.adapter

    // null = 设备不支持蓝牙
    return bluetoothAdapter?.isEnabled
}

fun Context.requestEnableBluetooth() {
    (this as? Activity)?.let { activity ->
        val bluetoothManager =
            activity.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val bluetoothAdapter = bluetoothManager.adapter ?: return

        if (bluetoothAdapter.isEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(
                activity,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                1001
            )
            return
        }

        activity.startActivity(
            Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
        )
    }
}

fun Context.requestBluetoothPermissions() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Android 11+ 触发系统动态权限弹窗
        (this as? Activity)?.let { activity ->
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.BLUETOOTH_SCAN),
                0 // 填任意 requestCode 即可，无需处理回调
            )
        }
    } else {
        (this as? Activity)?.let { activity ->
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                0 // 填任意 requestCode 即可，无需处理回调
            )
        }
    }
}

fun Context.requestNotificationPermissions(){
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Android 13+ 触发系统动态权限弹窗
        (this as? Activity)?.let { activity ->
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                0 // 填任意 requestCode 即可，无需处理回调
            )
        }
    } else {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }
}
