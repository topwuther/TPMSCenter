package com.topwuther.tpmscenter.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.topwuther.tpmscenter.extensions.dataStoreTPMSData
import com.topwuther.tpmscenter.models.TirePosition
import com.topwuther.tpmscenter.models.TireState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

class TPMSDataRepository(
    private val context: Context
) {
    companion object {
        // 左前
        private val FRONT_LEFT =
            stringPreferencesKey("front_left")
        // 右前
        private val FRONT_RIGHT =
            stringPreferencesKey("front_right")
        // 左后
        private val REAR_LEFT =
            stringPreferencesKey("rear_left")
        // 右后
        private val REAR_RIGHT =
            stringPreferencesKey("rear_right")
    }

    fun getTireState(position: TirePosition): Flow<TireState> =
        context.dataStoreTPMSData.data.mapNotNull { preferences ->
            val type = object : TypeToken<TireState>() {}.type
            val tp = when(position) {
                TirePosition.FRONT_LEFT -> FRONT_LEFT
                TirePosition.FRONT_RIGHT -> FRONT_RIGHT
                TirePosition.REAR_LEFT -> REAR_LEFT
                TirePosition.REAR_RIGHT -> REAR_RIGHT
            }
            Gson().fromJson(preferences[tp], type)
        }

    suspend fun setTireState(tireState: TireState, position: TirePosition) =
        context.dataStoreTPMSData.edit { preferences ->
            val tp = when(position) {
                TirePosition.FRONT_LEFT -> FRONT_LEFT
                TirePosition.FRONT_RIGHT -> FRONT_RIGHT
                TirePosition.REAR_LEFT -> REAR_LEFT
                TirePosition.REAR_RIGHT -> REAR_RIGHT
            }
            preferences[tp] = Gson().toJson(tireState)
        }
}