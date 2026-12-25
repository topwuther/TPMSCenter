package com.topwuther.tpmscenter.ui.widget

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.util.DisplayMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.ImageProvider
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.color.DynamicThemeColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentSize
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.topwuther.tpmscenter.R
import com.topwuther.tpmscenter.extensions.isBluetoothEnabled
import com.topwuther.tpmscenter.models.PressureUnit
import com.topwuther.tpmscenter.models.TirePosition
import com.topwuther.tpmscenter.models.TireState
import com.topwuther.tpmscenter.models.TireStatus
import com.topwuther.tpmscenter.models.TpmsWidgetState
import com.topwuther.tpmscenter.models.isSignalLost
import com.topwuther.tpmscenter.repository.AppSettingsRepository
import com.topwuther.tpmscenter.repository.TPMSDataRepository
import com.topwuther.tpmscenter.repository.TPMSServiceRepository

class TpmsAppWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TPMSWidget()
}

/** Render Bluetooth availability or the current tire pressure data. */
class TPMSWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single
    override val stateDefinition = null

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId
    ) {
        val settingsRepository = AppSettingsRepository(context)
        val tpmsRepository = TPMSDataRepository(context)

        provideContent {
            val bluetoothEnabled by rememberBluetoothEnabledState(context)
            val serviceRunning by TPMSServiceRepository.isRunning.collectAsState()
            val unavailableReason = when {
                bluetoothEnabled == null -> BluetoothUnavailableReason.UNSUPPORTED
                bluetoothEnabled == false -> BluetoothUnavailableReason.DISABLED
                !serviceRunning -> BluetoothUnavailableReason.SERVICE_NOT_RUNNING
                else -> null
            }
            if (unavailableReason != null) {
                GlanceTheme {
                    BluetoothUnavailableWidget(reason = unavailableReason)
                }
                return@provideContent
            }

            val unit by settingsRepository.pressureUnit.collectAsState(
                initial = PressureUnit.BAR
            )
            val frontLeft by tpmsRepository
                .getTireState(TirePosition.FRONT_LEFT)
                .collectAsState(initial = TireState())
            val frontRight by tpmsRepository
                .getTireState(TirePosition.FRONT_RIGHT)
                .collectAsState(initial = TireState())
            val rearLeft by tpmsRepository
                .getTireState(TirePosition.REAR_LEFT)
                .collectAsState(initial = TireState())
            val rearRight by tpmsRepository
                .getTireState(TirePosition.REAR_RIGHT)
                .collectAsState(initial = TireState())

            val state = TpmsWidgetState(
                pressureUnit = unit,
                frontLeft = frontLeft,
                frontRight = frontRight,
                rearLeft = rearLeft,
                rearRight = rearRight,
            )

            GlanceTheme {
                TpmsGlanceWidget(state)
            }
        }
    }
}

/** Observe Bluetooth changes while the Glance composition is active. */
@Composable
private fun rememberBluetoothEnabledState(context: Context): State<Boolean?> {
    val appContext = context.applicationContext
    val bluetoothEnabled = remember(appContext) {
        mutableStateOf(appContext.isBluetoothEnabled())
    }

    DisposableEffect(appContext) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                    bluetoothEnabled.value = appContext.isBluetoothEnabled()
                }
            }
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            // Bluetooth broadcasts can originate from a privileged non-system UID.
            ContextCompat.RECEIVER_EXPORTED,
        )
        // Refresh after registration to cover changes since the initial read.
        bluetoothEnabled.value = appContext.isBluetoothEnabled()

        onDispose {
            appContext.unregisterReceiver(receiver)
        }
    }

    return bluetoothEnabled
}

internal enum class TpmsWidgetTone { Primary, Muted, Warning }

internal enum class BluetoothUnavailableReason {
    UNSUPPORTED,
    DISABLED,
    SERVICE_NOT_RUNNING,
}

@Composable
internal fun BluetoothUnavailableWidget(reason: BluetoothUnavailableReason) {
    val context = LocalContext.current
    val dpScale = 1f / context.resources.displayMetrics.density
    val colors = GlanceTheme.colors

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(colors.background)
            .cornerRadius((16 * dpScale).dp)
            .padding((12 * dpScale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(when (reason) {
                BluetoothUnavailableReason.UNSUPPORTED -> R.string.bluetooth_unsupported
                BluetoothUnavailableReason.DISABLED -> R.string.bluetooth_disabled
                BluetoothUnavailableReason.SERVICE_NOT_RUNNING -> R.string.widget_service_stopped
            }),
            style = TextStyle(
                color = colors.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 2,
        )
        Text(
            text = context.getString(when (reason) {
                BluetoothUnavailableReason.UNSUPPORTED -> R.string.widget_no_data
                BluetoothUnavailableReason.DISABLED -> R.string.widget_enable_bluetooth
                BluetoothUnavailableReason.SERVICE_NOT_RUNNING -> R.string.widget_open_app
            }),
            modifier = GlanceModifier.padding(top = (8 * dpScale).dp),
            style = TextStyle(
                color = colors.onSurfaceVariant,
                fontSize = 16.sp,
            ),
            maxLines = 3,
        )
    }
}

/** Pure Glance UI compliant with Material You styling guidelines. */
@Composable
internal fun TpmsGlanceWidget(
    state: TpmsWidgetState = TpmsWidgetState(),
) {
    val context = LocalContext.current
    val metrics = context.resources.displayMetrics
    val dpScale = 1f / metrics.density

    val colors = GlanceTheme.colors

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colors.background)
            .cornerRadius((16 * dpScale).dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        // 左边：前左 + 后左
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TireItem(
                tire = state.frontLeft,
                state = state,
                modifier = GlanceModifier.defaultWeight(),
            )

            TireItem(
                tire = state.rearLeft,
                state = state,
                modifier = GlanceModifier.defaultWeight(),
            )
        }

        // =========================
        // 中间：车辆 + 四个轮胎标记
        // =========================
        Box(
            modifier = GlanceModifier
                .width(200.dp)
                .height(110.dp)
        ) {

            // 车辆图片
            Image(
                provider = ImageProvider(R.drawable.ic_car),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize()
            )

            // 左前
            WheelMarker(
                isOk = !state.frontLeft.status.isError &&
                        state.frontLeft.batteryVoltage >= 2.4f &&
                        !state.frontLeft.isSignalLost(),
                x = 40.dp,
                y = 9.dp,
                width = 28.dp,
                height = 12.dp,
            )

            // 右前
            WheelMarker(
                isOk = !state.frontRight.status.isError &&
                        state.frontRight.batteryVoltage >= 2.4f &&
                        !state.frontRight.isSignalLost(),
                x = 130.dp,
                y = 9.dp,
                width = 28.dp,
                height = 12.dp,
            )

            // 左后
            WheelMarker(
                isOk = !state.rearLeft.status.isError &&
                        state.rearLeft.batteryVoltage >= 2.4f &&
                        !state.rearLeft.isSignalLost(),
                x = 40.dp,
                y = 85.dp,
                width = 28.dp,
                height = 12.dp,
            )

            // 右后
            WheelMarker(
                isOk = !state.rearRight.status.isError &&
                        state.rearRight.batteryVoltage >= 2.4f &&
                        !state.rearRight.isSignalLost(),
                x = 130.dp,
                y = 85.dp,
                width = 28.dp,
                height = 12.dp,
            )
        }

        // 右边：前右 + 后右
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TireItem(
                tire = state.frontRight,
                state = state,
                modifier = GlanceModifier.defaultWeight(),
            )

            TireItem(
                tire = state.rearRight,
                state = state,
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun WheelMarker(
    isOk: Boolean,
    x: Dp,
    y: Dp,
    width: Dp = 28.dp,
    height: Dp = 12.dp,
) {
    val color = if (isOk) {
        GlanceTheme.colors.primary
    } else {
        GlanceTheme.colors.error
    }
    Column(
        modifier = GlanceModifier.fillMaxSize()
    ) {
        Spacer(
            modifier = GlanceModifier.height(y)
        )

        Row(
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            Spacer(
                modifier = GlanceModifier.width(x)
            )

            Box(
                modifier = GlanceModifier
                    .width(width)
                    .height(height)
                    .background(color)
                    .cornerRadius(3.dp)
            ) {}
        }
    }
}

@Composable
private fun TireItem(
    tire: TireState,
    state: TpmsWidgetState,
    modifier: GlanceModifier = GlanceModifier,
) {
    val colors = GlanceTheme.colors
    val isLost = tire.isSignalLost()

    val tone = when {
        isLost -> TpmsWidgetTone.Muted
        tire.status.isError || tire.batteryVoltage < 2.4f ->
            TpmsWidgetTone.Warning
        else ->
            TpmsWidgetTone.Primary
    }

    val textColor = when (tone) {
        TpmsWidgetTone.Primary -> colors.onSurface
        TpmsWidgetTone.Muted -> colors.onSurfaceVariant
        TpmsWidgetTone.Warning -> colors.error
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (isLost) {
                "--"
            } else {
                val locale = LocalContext.current.resources.configuration.locales[0]
                String.format(locale, "%.2f %s", tire.pressure, state.pressureUnit.label)
            },
            style = TextStyle(
                color = textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )

//        if (!isLost) {
//            Text(
//                text = ,
//                style = TextStyle(
//                    color = textColor,
//                    fontSize = 16.sp,
//                ),
//            )
//        }
    }
}

// Glance Preview dimensions are dp. Render with mdpi metrics so 432 x 144 matches the car's px.
// Samples are fixed and never read DataStore, start services, or publish widget updates.

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 432, heightDp = 120)
@Composable
private fun TpmsWidgetNormalPreview() {
    WidgetPreview(normalPreviewState())
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 432, heightDp = 144)
@Composable
private fun TpmsWidgetWarningsPreview() {
    WidgetPreview(
        TpmsWidgetState(
            frontLeft = TireState(pressure = 2.45f, batteryVoltage = 2.2f),
            frontRight = TireState(pressure = 3.10f, status = TireStatus.INFLATE),
            rearLeft = TireState(pressure = 1.85f, status = TireStatus.LEAK),
            rearRight = TireState(), // Signal lost
        )
    )
}

@Composable
private fun WidgetPreview(
    state: TpmsWidgetState = TpmsWidgetState(),
    dark: Boolean = false,
    bluetoothEnabled: Boolean? = true,
    bluetoothServiceRunning: Boolean = true,
) {
    val baseContext = LocalContext.current
    val previewContext = remember(baseContext, dark) {
        val config = Configuration(baseContext.resources.configuration).apply {
            densityDpi = DisplayMetrics.DENSITY_DEFAULT
            fontScale = 1f
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        baseContext.createConfigurationContext(config)
    }
    CompositionLocalProvider(LocalContext provides previewContext) {
        GlanceTheme(colors = DynamicThemeColorProviders) {
            val reason = when {
                bluetoothEnabled == null -> BluetoothUnavailableReason.UNSUPPORTED
                !bluetoothEnabled -> BluetoothUnavailableReason.DISABLED
                !bluetoothServiceRunning -> BluetoothUnavailableReason.SERVICE_NOT_RUNNING
                else -> null
            }
            if (reason != null) {
                BluetoothUnavailableWidget(reason)
            } else {
                TpmsGlanceWidget(state)
            }
        }
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 432, heightDp = 120)
@Composable
private fun TpmsWidgetBluetoothDisabledPreview() {
    WidgetPreview(bluetoothEnabled = false)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 432, heightDp = 120)
@Composable
private fun TpmsWidgetNoBluetoothPreview() {
    WidgetPreview(bluetoothEnabled = null)
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 432, heightDp = 120)
@Composable
private fun TpmsWidgetBluetoothServiceNotRunningPreview() {
    WidgetPreview(bluetoothServiceRunning = false)
}

private fun normalPreviewState() = TpmsWidgetState(
    frontLeft = TireState(pressure = 2.52f),
    frontRight = TireState(pressure = 2.52f),
    rearLeft = TireState(pressure = 2.43f),
    rearRight = TireState(pressure = 2.48f),
)
