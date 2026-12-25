package com.topwuther.tpmscenter.ui.dialog

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.topwuther.tpmscenter.R
import com.topwuther.tpmscenter.models.AlarmDialogType
import com.topwuther.tpmscenter.ui.theme.TPMSCenterTheme

/** Stateless sensor alarm. The caller controls visibility and acknowledgement. */
@Composable
fun AlarmDialog(
    dialogType: AlarmDialogType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tireLabel: String = "",
) {
    DialogBase(onDismiss = onDismiss) {
        AlarmDialogContent(
            dialogType = dialogType,
            onDismiss = onDismiss,
            modifier = modifier,
            tireLabel = tireLabel,
        )
    }
}

@Composable
fun AlarmDialogContent(
    dialogType: AlarmDialogType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tireLabel: String = "",
) {
    val tire = tireLabel.trim()
    val title = when (dialogType) {
        AlarmDialogType.LOW_BATTERY -> stringResource(R.string.alarm_low_battery_title)
        AlarmDialogType.SIGNAL_LOST -> stringResource(R.string.signal_lost)
    }
    val message = when (dialogType) {
        AlarmDialogType.LOW_BATTERY -> if (tire.isEmpty()) {
            stringResource(R.string.alarm_low_battery_message)
        } else {
            stringResource(R.string.alarm_low_battery_tire_message, tire)
        }
        AlarmDialogType.SIGNAL_LOST -> if (tire.isEmpty()) {
            stringResource(R.string.alarm_signal_lost_message)
        } else {
            stringResource(R.string.alarm_signal_lost_tire_message, tire)
        }
    }
    DialogBaseContent(
        title = title,
        message = message,
        confirmText = stringResource(R.string.ok),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Preview(name = "电池低电量 · 日间", group = "报警弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "电池低电量 · 竖屏", group = "报警弹窗", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "电池低电量 · 夜间", group = "报警弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LowBatteryAlarmPreview() {
    AlarmPreview(AlarmDialogType.LOW_BATTERY)
}

@Preview(name = "信号丢失 · 日间", group = "报警弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "信号丢失 · 竖屏", group = "报警弹窗", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "信号丢失 · 夜间", group = "报警弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SignalLostAlarmPreview() {
    AlarmPreview(AlarmDialogType.SIGNAL_LOST)
}

@Composable
private fun AlarmPreview(dialogType: AlarmDialogType) {
    TPMSCenterTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                AlarmDialogContent(dialogType = dialogType, onDismiss = {}, tireLabel = stringResource(R.string.tire_front_left))
            }
        }
    }
}
