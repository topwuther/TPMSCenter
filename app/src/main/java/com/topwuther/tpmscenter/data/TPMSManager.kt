package com.topwuther.tpmscenter.data

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.juul.kable.Scanner
import com.topwuther.tpmscenter.extensions.toByteArrayLE
import com.topwuther.tpmscenter.models.AppConfig
import com.topwuther.tpmscenter.models.TirePosition
import com.topwuther.tpmscenter.models.TireState
import com.topwuther.tpmscenter.models.TireStatus
import com.topwuther.tpmscenter.repository.AppSettingsRepository
import com.topwuther.tpmscenter.repository.BluetoothRepository
import com.topwuther.tpmscenter.repository.TPMSDataRepository
import com.topwuther.tpmscenter.ui.widget.TPMSWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class TPMSManager(
    private val appSettingsRepository: AppSettingsRepository,
    private val tpmsDataRepository: TPMSDataRepository,
    private val bluetoothRepository: BluetoothRepository,
    scope: CoroutineScope,
    updateCallback: () -> Unit
) {
    private val scanner = Scanner()

    private lateinit var deviceIds: List<String>

    init {
        scope.launch {
            appSettingsRepository.deviceIds.collect { ids ->
//                Log.d("zzz", "init: ${::deviceIds.isInitialized}")
//                Log.d("zzz", "Now Listening: $ids")
                if(!::deviceIds.isInitialized) {
                    deviceIds = ids.toList()
                    return@collect
                }
                ids.forEachIndexed { i, id ->
                    if(id == deviceIds[i]) return@forEachIndexed
                    tpmsDataRepository.setTireState(TireState(), TirePosition.entries[i])
                }
                deviceIds = ids.toList()
            }
        }
        scope.launch {
            bluetoothRepository.bluetoothEnabled.collectLatest { enabled ->
                if (!enabled) return@collectLatest
                Log.d("zzz", "start scanner")
                updateCallback()
                try {
                    scanner.advertisements.collect { adv ->
                        if(!::deviceIds.isInitialized) return@collect
                        val serviceUuid = adv.uuids.firstOrNull()
                        if (serviceUuid == null || !AppConfig.WLP_BLE_UUID.startsWith(serviceUuid.toString())) return@collect
                        val data = adv.manufacturerData?.data ?: return@collect
//                val address = adv.identifier.replace(":", "")
//                Log.d("zzz", "mac: ${address}, data: ${data.joinToString(" ") { "%02X".format(it) }}")
                        var isUpdated = false
                        deviceIds.forEachIndexed { i, id ->
                            if(id.isEmpty() || !isMyTire(id, data)) return@forEachIndexed
                            tpmsDataRepository.setTireState(parse(data), TirePosition.entries[i])
                            isUpdated = true
                        }
                        if(isUpdated) updateCallback()
                    }
                } catch (e: Exception) {
                    Log.d("zzz", "stop scanner")
                    updateCallback()
                }
            }
        }
    }

    fun isMyTire(id: String,data: ByteArray): Boolean {
        val hex = data.reversedArray().joinToString("") { "%02X".format(it) }
        return hex.startsWith(id)
    }

    fun parse(data: ByteArray): TireState {
        return TireState(
            batteryVoltage = data[0].toUByte().toInt() * 0.01f + 1.22f,
            pressure = (data[1].toUByte().toInt() + data[6].toUByte().toInt() * 256) * 0.03144f,
            temperature = data[2].toUByte().toInt() - 55,
            status = TireStatus.entries[data[3].toUByte().toInt()]
        )
    }

    fun checksum(manufacturerCode: Int, manufacturerData: ByteArray): Boolean {
        val data = manufacturerCode.toByteArrayLE() + manufacturerData
        if (data.size != 17) return false

        var crc = 0x0000

        for (i in data.indices) {
            // 跳过：校验高字节、扩展字节、校验低字节
            if (i in 7..9) continue

            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)

            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }

        val stored = ((data[7].toInt() and 0xFF) shl 8) or
                (data[9].toInt() and 0xFF)

        val extension = data[8].toInt() and 0xFF

        // 与 APK 一致：减法结果不做 16 位回绕
        return crc == stored - extension
    }
}