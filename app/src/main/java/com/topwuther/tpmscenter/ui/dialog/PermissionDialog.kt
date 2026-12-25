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
import com.topwuther.tpmscenter.models.PermissionDialogType
import com.topwuther.tpmscenter.ui.theme.TPMSCenterTheme

/**
 * Stateless permission prompt. The caller chooses the type and controls visibility and actions.
 * This component does not check permissions, launch settings, or start a service.
 * For NO_BLUETOOTH, the caller must handle exiting the app in onConfirm.
 */
@Composable
fun PermissionDialog(
    dialogType: PermissionDialogType,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogBase(
        onDismiss = onDismiss,
        dismissible = dialogType != PermissionDialogType.NO_BLUETOOTH,
    ) {
        AlarmPermissionContent(
            dialogType = dialogType,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            modifier = modifier,
        )
    }
}

/**
 * The content of the permission prompt. Extracted to allow previewing without the Dialog wrapper,
 * which can cause render issues in Android Studio Previews.
 */
@Composable
fun AlarmPermissionContent(
    dialogType: PermissionDialogType,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (dialogType) {
        PermissionDialogType.OVERLAY -> stringResource(R.string.permission_overlay_title)
        PermissionDialogType.NOTIFICATIONS -> stringResource(R.string.permission_notifications_title)
        PermissionDialogType.BLUETOOTH -> stringResource(R.string.permission_bluetooth_title)
        PermissionDialogType.BLUETOOTH_DISABLED -> stringResource(R.string.enable_bluetooth)
        PermissionDialogType.NO_BLUETOOTH -> stringResource(R.string.bluetooth_unsupported)
    }
    val message = when (dialogType) {
        PermissionDialogType.OVERLAY -> stringResource(R.string.permission_overlay_message)
        PermissionDialogType.NOTIFICATIONS -> stringResource(R.string.permission_notifications_message)
        PermissionDialogType.BLUETOOTH -> stringResource(R.string.permission_bluetooth_message)
        PermissionDialogType.BLUETOOTH_DISABLED -> stringResource(R.string.widget_enable_bluetooth)
        PermissionDialogType.NO_BLUETOOTH -> stringResource(R.string.permission_no_bluetooth_message)
    }
    DialogBaseContent(
        title = title,
        message = message,
        confirmText = when (dialogType) {
            PermissionDialogType.NO_BLUETOOTH -> stringResource(R.string.exit_app)
            PermissionDialogType.BLUETOOTH_DISABLED -> stringResource(R.string.enable)
            else -> stringResource(R.string.grant_permission)
        },
        dismissText = if (dialogType == PermissionDialogType.NO_BLUETOOTH) null else stringResource(R.string.not_now),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Preview(name = "悬浮窗权限 · 日间", group = "权限弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "悬浮窗权限 · 竖屏日间", group = "权限弹窗 · 竖屏", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun OverlayPermissionPromptPreview() {
    PermissionPromptPreview(PermissionDialogType.OVERLAY)
}

@Preview(name = "通知权限 · 日间", group = "权限弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "通知权限 · 竖屏日间", group = "权限弹窗 · 竖屏", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun NotificationPermissionPromptPreview() {
    PermissionPromptPreview(PermissionDialogType.NOTIFICATIONS)
}

@Preview(name = "蓝牙权限 · 日间", group = "权限弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "蓝牙权限 · 竖屏日间", group = "权限弹窗 · 竖屏", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun BluetoothPermissionPromptPreview() {
    PermissionPromptPreview(PermissionDialogType.BLUETOOTH)
}

@Composable
@Preview(name = "开启蓝牙 · 日间", group = "权限弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "开启蓝牙 · 竖屏日间", group = "权限弹窗 · 竖屏", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
private fun BluetoothDisabledPromptPreview() {
    PermissionPromptPreview(PermissionDialogType.BLUETOOTH_DISABLED)
}

@Composable
@Preview(name = "不支持蓝牙 · 日间", group = "权限弹窗", widthDp = 800, heightDp = 480,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "不支持蓝牙 · 竖屏日间", group = "权限弹窗 · 竖屏", widthDp = 360, heightDp = 800,
    uiMode = Configuration.UI_MODE_NIGHT_NO)
private fun NoBluetoothPromptPreview() {
    PermissionPromptPreview(PermissionDialogType.NO_BLUETOOTH)
}

@Composable
private fun PermissionPromptPreview(dialogType: PermissionDialogType) {
    TPMSCenterTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                AlarmPermissionContent(dialogType = dialogType, onConfirm = {}, onDismiss = {})
            }
        }
    }
}
