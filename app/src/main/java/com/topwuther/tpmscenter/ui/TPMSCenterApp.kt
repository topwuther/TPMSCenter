package com.topwuther.tpmscenter.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.topwuther.tpmscenter.R
import com.topwuther.tpmscenter.extensions.isBluetoothEnabled
import com.topwuther.tpmscenter.extensions.requestBluetoothPermissions
import com.topwuther.tpmscenter.extensions.requestEnableBluetooth
import com.topwuther.tpmscenter.extensions.requestNotificationPermissions
import com.topwuther.tpmscenter.models.PermissionDialogType
import com.topwuther.tpmscenter.models.AppSettings
import com.topwuther.tpmscenter.models.PressureUnit
import com.topwuther.tpmscenter.models.TempUnit
import com.topwuther.tpmscenter.models.TireState
import com.topwuther.tpmscenter.models.TireStatus
import com.topwuther.tpmscenter.models.isSignalLost
import com.topwuther.tpmscenter.service.TPMSService
import com.topwuther.tpmscenter.ui.dialog.PermissionDialog
import com.topwuther.tpmscenter.ui.theme.TPMSCenterTheme

private val tirePositions = listOf(
    R.string.tire_front_left,
    R.string.tire_front_right,
    R.string.tire_rear_left,
    R.string.tire_rear_right,
)

private enum class BackDestination { MONITOR, SYSTEM }

private fun TireState.hasWarning(settings: AppSettings): Boolean {
    if (isSignalLost()) return settings.enableSignalAlarm
    return pressure < settings.lowPressureLimit ||
        pressure > settings.highPressureLimit ||
        temperature > settings.highTempLimit ||
        status.isError ||
        (getBatteryPercentage(batteryVoltage) < 20 && settings.enableBatteryAlarm)
}

fun getBatteryPercentage(voltage: Float): Int {
    val minV = 1.22f
    val maxV = 3.70f
    return ((voltage - minV) / (maxV - minV) * 100).toInt().coerceIn(0, 100)
}

@Composable
fun getBatteryDisplayInfo(percentage: Int): Pair<ImageVector, Color> {
    val batteryIcon = when {
        percentage >= 95 -> Icons.Filled.BatteryFull
        percentage >= 85 -> Icons.Filled.Battery6Bar
        percentage >= 70 -> Icons.Filled.Battery5Bar
        percentage >= 55 -> Icons.Filled.Battery4Bar
        percentage >= 40 -> Icons.Filled.Battery3Bar
        percentage >= 25 -> Icons.Filled.Battery2Bar
        percentage >= 10 -> Icons.Filled.Battery1Bar
        else -> Icons.Filled.Battery0Bar
    }

    val color = when {
        percentage >= 20 -> MaterialTheme.colorScheme.primary // 强调色
        else -> MaterialTheme.colorScheme.error // 红色
    }
    
    return Pair(batteryIcon, color)
}

/**
 * The UI keeps a local settings draft; a new external settings value resets the draft.
 * [tireStates] contains four tires in 左前, 右前, 左后, 右后 order.
 * AppSettings.deviceIds stores sensor bindings in 左前, 右前, 左后, 右后 order.
 * Only clicking save emits the complete draft through [onSaveSettings].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TPMSCenterApp(
    settings: AppSettings,
    tireStates: List<TireState>,
    onSaveSettings: (AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
//    require(tireStates.size == 4) { "tireStates must contain 左前, 右前, 左后, 右后 in that order" }
    var draftSettings by remember(settings) { mutableStateOf(settings) }
    var savedSettings by remember(settings) { mutableStateOf(settings) }
    val hasUnsavedChanges = draftSettings != savedSettings
    var pendingBackDestination by remember(settings) { mutableStateOf<BackDestination?>(null) }
    var dispatchSystemBack by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val settingsVisible = isLandscape || showSettings
    val settingsListState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val completeBack: (BackDestination) -> Unit = { destination ->
        focusManager.clearFocus()
        keyboardController?.hide()
        pendingBackDestination = null
        when (destination) {
            BackDestination.MONITOR -> showSettings = false
            BackDestination.SYSTEM -> dispatchSystemBack = true
        }
    }
    val requestBack: () -> Unit = {
        val destination = if (!isLandscape && showSettings) BackDestination.MONITOR else BackDestination.SYSTEM
        if (hasUnsavedChanges) {
            focusManager.clearFocus()
            keyboardController?.hide()
            pendingBackDestination = destination
        } else {
            completeBack(destination)
        }
    }
    val saveSettings: () -> Unit = {
        val settingsToSave = draftSettings
        onSaveSettings(settingsToSave)
        savedSettings = settingsToSave
    }
    val updateSettings: (AppSettings) -> Unit = { settings ->
        draftSettings = settings
    }

    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    var permissionDialog by remember { mutableStateOf<PermissionDialogType?>(null) }

    BackHandler(
        enabled = !dispatchSystemBack && (hasUnsavedChanges || (!isLandscape && showSettings)),
        onBack = requestBack
    )
    LaunchedEffect(dispatchSystemBack) {
        if (dispatchSystemBack) {
            // Forward only after recomposition disables our handler, avoiding a second prompt.
            backDispatcher?.onBackPressed()
            dispatchSystemBack = false
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (isPreview) return@LifecycleEventEffect
        val notificationPermissionEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val fineLocationPermissionEnabled = ContextCompat.checkSelfPermission(
            context,
            if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                Manifest.permission.BLUETOOTH_SCAN
            else
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val bluetoothEnabled = context.isBluetoothEnabled()
        permissionDialog = when {
            !notificationPermissionEnabled -> PermissionDialogType.NOTIFICATIONS
            !fineLocationPermissionEnabled -> PermissionDialogType.BLUETOOTH
            bluetoothEnabled == false -> PermissionDialogType.BLUETOOTH_DISABLED
            bluetoothEnabled == null -> PermissionDialogType.NO_BLUETOOTH
            else -> null
        }
        if (permissionDialog == null) {
            if (!TPMSService.running) {
                val intent = Intent(context, TPMSService::class.java)
                context.startForegroundService(intent)
            }
        }
    }

    TPMSCenterTheme(
        seedColor = draftSettings.themeColor,
        darkTheme = draftSettings.darkMode ?: isSystemInDarkTheme()
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                if (!isLandscape && showSettings) {
                    TopAppBar(
                        title = { Text(stringResource(R.string.settings)) },
                        navigationIcon = {
                            IconButton(onClick = requestBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_to_dashboard))
                            }
                        }
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            floatingActionButton = {
                if (hasUnsavedChanges && settingsVisible) {
                    ExtendedFloatingActionButton(
                        onClick = saveSettings,
                        modifier = Modifier.imePadding(),
                        icon = { Icon(Icons.Filled.Save, contentDescription = null) },
                        text = { Text(stringResource(R.string.save)) }
                    )
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)

            if (isLandscape) {
                Row(modifier = contentModifier) {
                    MonitorPanel(
                        tireStates = tireStates,
                        settings = draftSettings,
                        modifier = Modifier.weight(1.3f).fillMaxHeight()
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsPanel(
                        modifier = Modifier.weight(0.7f).fillMaxHeight(),
                        settings = draftSettings,
                        onSettingsChange = updateSettings,
                        showSaveButton = hasUnsavedChanges,
                        listState = settingsListState
                    )
                }
            } else if (showSettings) {
                SettingsPanel(
                    modifier = contentModifier,
                    settings = draftSettings,
                    onSettingsChange = updateSettings,
                    showSaveButton = hasUnsavedChanges,
                    listState = settingsListState,
                    showTitle = false
                )
            } else {
                MonitorPanel(
                    tireStates = tireStates,
                    settings = draftSettings,
                    modifier = contentModifier,
                    onOpenSettings = { showSettings = true }
                )
            }
        }

        pendingBackDestination?.let { destination ->
            AlertDialog(
                onDismissRequest = { pendingBackDestination = null },
                title = { Text(stringResource(R.string.save_changes_title)) },
                text = { Text(stringResource(R.string.save_changes_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        saveSettings()
                        completeBack(destination)
                    }) {
                        Text(stringResource(R.string.save))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = { pendingBackDestination = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                        TextButton(onClick = {
                            draftSettings = savedSettings
                            completeBack(destination)
                        }) {
                            Text(stringResource(R.string.discard))
                        }
                    }
                }
            )
        }
        permissionDialog?.let { dialogType ->
            PermissionDialog(
                dialogType = dialogType,
                onConfirm = {
                    when (dialogType) {
                        PermissionDialogType.OVERLAY -> {}
                        PermissionDialogType.NOTIFICATIONS -> context.requestNotificationPermissions()
                        PermissionDialogType.BLUETOOTH -> context.requestBluetoothPermissions()
                        PermissionDialogType.BLUETOOTH_DISABLED -> context.requestEnableBluetooth()
                        else -> {}
                    }
                },
                onDismiss = {
                    (context as? Activity)?.finish()
                }
            )
        }
    }
}

@Composable
private fun MonitorPanel(
    tireStates: List<TireState>,
    settings: AppSettings,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null
) {
    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 600.dp
        val panelPadding = if (compact) 16.dp else 24.dp
        val carWidth = if (compact) (maxWidth * 0.18f).coerceIn(48.dp, 100.dp) else 180.dp
        val columnSpacing = if (compact) 8.dp else 16.dp
        val compactCards = (maxWidth - panelPadding * 2 - carWidth - columnSpacing * 2) / 2 < 160.dp

        Column(
            modifier = Modifier.fillMaxSize().padding(panelPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tireStates.any { it.hasWarning(settings) }) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.warning_detected),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (onOpenSettings != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        TireStatusCard(tireStates[0], settings, stringResource(tirePositions[0]), compact = compactCards)
                        TireStatusCard(tireStates[2], settings, stringResource(tirePositions[2]), compact = compactCards)
                    }

                    CarVisualizer(tireStates, settings, Modifier.size(carWidth, 320.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        TireStatusCard(tireStates[1], settings, stringResource(tirePositions[1]), compact = compactCards)
                        TireStatusCard(tireStates[3], settings, stringResource(tirePositions[3]), compact = compactCards)
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.app_footer, stringResource(R.string.app_copyright)),
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(vertical = 16.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
fun TireStatusCard(
    state: TireState,
    settings: AppSettings,
    position: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    // 综合判断当前卡片是否处于异常警报状态
    val batteryPct = getBatteryPercentage(state.batteryVoltage)
    val signalLost = state.isSignalLost()
    val isSignalAlert = signalLost && settings.enableSignalAlarm
    val isTireWarning = state.hasWarning(settings)
    val locale = LocalConfiguration.current.locales[0]

    val displayPressure = state.pressure * settings.pressureUnit.factor
    val displayTemp = if (settings.tempUnit == TempUnit.CELSIUS) state.temperature else (state.temperature * 9/5 + 32)

    OutlinedCard(
        modifier = modifier.widthIn(max = 190.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isTireWarning) MaterialTheme.colorScheme.errorContainer 
                            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            width = if (isTireWarning) 2.dp else 1.dp,
            color = if (isTireWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 20.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                maxItemsInEachRow = if (compact) 1 else Int.MAX_VALUE
            ) {
                Text(
                    text = position,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                
                Surface(
                    color = when {
                        isSignalAlert -> MaterialTheme.colorScheme.error
                        state.status.isError -> MaterialTheme.colorScheme.error 
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(if (signalLost) R.string.signal_lost else state.status.labelRes),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSignalAlert || state.status.isError) MaterialTheme.colorScheme.onError 
                               else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                maxItemsInEachRow = if (compact) 1 else Int.MAX_VALUE
            ) {
                Text(
                    text = if (signalLost) "--" else String.format(
                        locale, if (settings.pressureUnit == PressureUnit.KPA) "%.0f" else "%.2f", displayPressure
                    ),
                    style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    color = if (isTireWarning) MaterialTheme.colorScheme.onErrorContainer 
                            else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = settings.pressureUnit.label,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.Bottom).padding(bottom = if (compact) 4.dp else 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                maxItemsInEachRow = if (compact) 1 else Int.MAX_VALUE
            ) {
                Text(
                    text = if (signalLost) "--" else "$displayTemp${settings.tempUnit.label}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.temperature > settings.highTempLimit) MaterialTheme.colorScheme.error 
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val (batteryIcon, statusColor) = getBatteryDisplayInfo(batteryPct)
                    val batteryColor = if (signalLost) MaterialTheme.colorScheme.onSurfaceVariant else statusColor
                    Icon(
                        imageVector = batteryIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = batteryColor
                    )
                    Text(
                        text = if (signalLost) "--" else "$batteryPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = batteryColor
                    )

                    if (isSignalAlert) {
                        Text("🚫", fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsPanel(
    modifier: Modifier,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    showSaveButton: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    showTitle: Boolean = true
) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .imePadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = if (showSaveButton) 96.dp else 24.dp)
    ) {
        if (showTitle) {
            item {
                Text(
                    stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
                )
            }
        }

        // 主题与显示设置
        item {
            M3SettingsGroup(stringResource(R.string.appearance)) {
                // 深色模式切换
                M3ToggleItem(
                    label = stringResource(R.string.dark_mode),
                    checked = settings.darkMode ?: isSystemInDarkTheme(),
                    onCheckedChange = { onSettingsChange(settings.copy(darkMode = it)) }
                )

                Text(
                    text = stringResource(R.string.accent_color),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                val isDark = settings.darkMode ?: isSystemInDarkTheme()
                val colors = listOf(
                    Color.Black, // 黑白强调色：深色模式下显示为白色
                    Color(0xFF6750A4), // 深紫
                    Color(0xFF006C4C), // 深绿
                    Color(0xFF0061A4), // 深蓝
                    Color(0xFF7D5800)  // 琥珀
                )
                FlowRow(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    colors.forEach { color ->
                        val displayColor = if (color == Color.Black && isDark) Color.White else color
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(displayColor)
                                .clickable {
                                    onSettingsChange(settings.copy(themeColor = color))
                                }
                        ) {
                            if (settings.themeColor == color) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.accent_color_selected),
                                    tint = if (displayColor == Color.White) Color.Black else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 设备绑定
        item {
            M3SettingsGroup(stringResource(R.string.sensor_binding)) {
                tirePositions.forEachIndexed { index, position ->
                    ListItem(
                        headlineContent = { Text(stringResource(position), fontWeight = FontWeight.SemiBold) },
                        trailingContent = {
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }
                            var isFocused by remember { mutableStateOf(false) }
                            val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)

                            LaunchedEffect(isFocused, imeBottom) {
                                if (isFocused) {
                                    // Wait for the list to lay out at the new keyboard height.
                                    withFrameNanos { }
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }

                            OutlinedTextField(
                                value = settings.deviceIds.getOrNull(index).orEmpty(),
                                onValueChange = { input ->
                                    val deviceId = input
                                        .map { if (it in 'a'..'f') it.uppercaseChar() else it }
                                        .joinToString("")
                                        .filter { it in '0'..'9' || it in 'A'..'F' }
                                        .take(6)
                                    if (deviceId != settings.deviceIds.getOrNull(index).orEmpty()) {
                                        onSettingsChange(
                                            settings.copy(
                                                deviceIds = List(tirePositions.size) { position ->
                                                    if (position == index) deviceId
                                                    else settings.deviceIds.getOrNull(position).orEmpty()
                                                }
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .width(130.dp)
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .onFocusChanged { isFocused = it.isFocused },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }

        // 报警提醒
//        item {
//            M3SettingsGroup("通知与报警") {
//                M3ToggleItem("弹窗通知", settings.enablePopupAlarm) { onSettingsChange(settings.copy(enablePopupAlarm = it)) }
//                M3ToggleItem("语音通知", settings.enableVoiceAlarm) { onSettingsChange(settings.copy(enableVoiceAlarm = it)) }
//                M3ToggleItem("电池电量报警", settings.enableBatteryAlarm) { onSettingsChange(settings.copy(enableBatteryAlarm = it)) }
//                M3ToggleItem("信号丢失报警", settings.enableSignalAlarm) { onSettingsChange(settings.copy(enableSignalAlarm = it)) }
//            }
//        }

        // 单位选择
        item {
            M3SettingsGroup(stringResource(R.string.units)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.pressure_unit), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PressureUnit.entries.forEach { unit ->
                            val selected = settings.pressureUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onSettingsChange(settings.copy(pressureUnit = unit)) },
                                label = { Text(unit.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(stringResource(R.string.temperature_unit), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TempUnit.entries.forEach { unit ->
                            val selected = settings.tempUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = { onSettingsChange(settings.copy(tempUnit = unit)) },
                                label = { Text(unit.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 报警阈值
        item {
            M3SettingsGroup(stringResource(R.string.alert_thresholds)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val unit = settings.pressureUnit
                    val locale = LocalConfiguration.current.locales[0]

                    // 高压警报值
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.high_pressure_limit), modifier = Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.bodyLarge)
                        val displayHighPressure = settings.highPressureLimit * unit.factor
                        val pressureFormat = if (unit == PressureUnit.KPA) "%.0f" else "%.2f"
                        Text("${String.format(locale, pressureFormat, displayHighPressure)} ${unit.label}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.highPressureLimit * unit.factor,
                        onValueChange = {
                            val steppedValue = if (unit == PressureUnit.KPA) {
                                Math.round(it).toFloat()
                            } else {
                                Math.round(it * 10f) / 10f
                            }
                            onSettingsChange(settings.copy(highPressureLimit = steppedValue / unit.factor))
                        },
                        valueRange = (2.6f * unit.factor)..(3.5f * unit.factor)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 低压警报值
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.low_pressure_limit), modifier = Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.bodyLarge)
                        val displayAlertPressure = settings.lowPressureLimit * unit.factor
                        val pressureFormat = if (unit == PressureUnit.KPA) "%.0f" else "%.2f"
                        Text("${String.format(locale, pressureFormat, displayAlertPressure)} ${unit.label}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.lowPressureLimit * unit.factor,
                        onValueChange = {
                            val steppedValue = if (unit == PressureUnit.KPA) {
                                Math.round(it).toFloat()
                            } else {
                                Math.round(it * 10f) / 10f
                            }
                            onSettingsChange(settings.copy(lowPressureLimit = steppedValue / unit.factor))
                        },
                        valueRange = (1.5f * unit.factor)..(2.5f * unit.factor)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.high_temperature_limit), modifier = Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.bodyLarge)
                        Text("${settings.highTempLimit}°C", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.highTempLimit.toFloat(),
                        onValueChange = { onSettingsChange(settings.copy(highTempLimit = it.toInt())) },
                        valueRange = 50f..90f
                    )
                }
            }
        }
    }
}

@Composable
fun M3SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            content()
        }
    }
}

@Composable
fun M3ToggleItem(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
fun CarVisualizer(
    tires: List<TireState>,
    settings: AppSettings,
    modifier: Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Keep the vehicle and all four wheels inside the available width on phones.
            val vehicleScale = minOf(1f, size.width / 120.dp.toPx(), size.height / 260.dp.toPx())
            scale(vehicleScale) {
                val center = Offset(size.width / 2, size.height / 2)
                val carWidth = 90.dp.toPx()
                val carHeight = 220.dp.toPx()

                val carPath = Path().apply {
                    moveTo(center.x - carWidth/3, center.y - carHeight/2)
                    lineTo(center.x + carWidth/3, center.y - carHeight/2)
                    quadraticTo(center.x + carWidth/2, center.y - carHeight/2.2f, center.x + carWidth/2, center.y - carHeight/4)
                    lineTo(center.x + carWidth/2, center.y + carHeight/2.5f)
                    quadraticTo(center.x + carWidth/2, center.y + carHeight/2, center.x + carWidth/3, center.y + carHeight/2)
                    lineTo(center.x - carWidth/3, center.y + carHeight/2)
                    quadraticTo(center.x - carWidth/2, center.y + carHeight/2, center.x - carWidth/2, center.y + carHeight/2.5f)
                    lineTo(center.x - carWidth/2, center.y - carHeight/4)
                    quadraticTo(center.x - carWidth/2, center.y - carHeight/2.2f, center.x - carWidth/3, center.y - carHeight/2)
                }

                drawPath(carPath, primaryColor.copy(alpha = 0.05f))
                drawPath(carPath, outlineColor, style = Stroke(2.dp.toPx()))

                val wheelPos = listOf(
                    Offset(center.x - carWidth/2, center.y - carHeight/3.5f),
                    Offset(center.x + carWidth/2, center.y - carHeight/3.5f),
                    Offset(center.x - carWidth/2, center.y + carHeight/3.5f),
                    Offset(center.x + carWidth/2, center.y + carHeight/3.5f)
                )

                tires.forEachIndexed { i, tire ->
                    val isWarning = tire.hasWarning(settings)
                    val color = if (isWarning) errorColor else primaryColor

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(wheelPos[i].x - 10.dp.toPx(), wheelPos[i].y - 20.dp.toPx()),
                        size = Size(20.dp.toPx(), 40.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        alpha = if (isWarning) 1f else 0.8f
                    )
                }
            }
        }
    }
}

@Preview(
    name = "TirePressureApp",
    showBackground = true,
    device = "spec:width=1280dp,height=800dp,orientation=landscape"
)
@Preview(
    name = "Portrait phone",
    showBackground = true,
    device = "spec:width=360dp,height=800dp,orientation=portrait"
)
@Composable
fun TPMSCenterAppAppPreview() {
    TPMSCenterApp(
        settings = AppSettings(
            darkMode = null,
            themeColor = Color(0xFF6750A4),
            deviceIds = listOf(
                "000001",
                "000002",
                "000003",
                "000004",
            ),
            enablePopupAlarm = true,
            enableVoiceAlarm = true,
            enableBatteryAlarm = true,
            enableSignalAlarm = true,
            pressureUnit = PressureUnit.BAR,
            tempUnit = TempUnit.CELSIUS,
            highPressureLimit = 2.5f,
            lowPressureLimit = 1.5f,
            highTempLimit = 70
        ),
        tireStates = remember {
            mutableStateListOf(
                TireState(batteryVoltage = 2.45f, temperature = 35, pressure = 1.7f), // 模拟低电量电压
                TireState(batteryVoltage = 2.51f, temperature = 36, pressure = 3.3f),
                TireState(batteryVoltage = 1.85f, temperature = 34, status = TireStatus.LEAK, pressure = 3.1f),
                TireState() // 右后：暂无信号
            )
        },
        onSaveSettings = {}
    )
}
