package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.RingtoneHelper
import com.example.ui.AlarmsAndMealsScreen
import com.example.ui.DropsScheduleScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.GhatrehYarTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GhatrehYarTheme {
                GhatrehYarApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhatrehYarApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    var notificationGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop,
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(R.string.tab_drops)) },
                    modifier = Modifier.testTag("nav_tab_drops")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Filled.Alarm else Icons.Outlined.Alarm,
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(R.string.tab_alarms)) },
                    modifier = Modifier.testTag("nav_tab_alarms")
                )
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            DropsScheduleScreen(
                uiState = uiState,
                notificationGranted = notificationGranted,
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenExactAlarmSettings = { RingtoneHelper.openExactAlarmSettings(context) },
                onFirstDropMinuteChange = viewModel::updateDraftFirstDropMinute,
                onGapMinutesChange = viewModel::updateDraftGapMinutes,
                onSleepHourChange = viewModel::updateDraftSleepHour,
                onWakeHourChange = viewModel::updateDraftWakeHour,
                onCalculateClick = {
                    viewModel.applySchedule(resetDone = false)
                    scope.launch {
                        snackbarHostState.showSnackbar("برنامه جدید قطره‌ها محاسبه و ذخیره شد")
                    }
                },
                onToggleDropAlarms = { enabled ->
                    viewModel.setDropAlarmsEnabled(enabled)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (enabled) "زنگ خور زمان قطره‌ها فعال شد" else "زنگ خور قطره‌ها خاموش شد"
                        )
                    }
                },
                onToggleSingleDropAlarm = viewModel::toggleEventAlarm,
                onToggleEventDone = viewModel::toggleEventDone,
                onClearAllDone = viewModel::clearAllDone,
                onStopActiveAlarm = viewModel::stopActiveAlarm,
                onOpenAlarmSettingsTab = { selectedTab = 1 },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            AlarmsAndMealsScreen(
                uiState = uiState,
                notificationGranted = notificationGranted,
                onRequestNotificationPermission = requestNotificationPermission,
                onOpenExactAlarmSettings = { RingtoneHelper.openExactAlarmSettings(context) },
                onSelectRingtone = viewModel::selectRingtone,
                onToggleVibrate = viewModel::setVibrateEnabled,
                onToggleFullScreenRing = viewModel::setFullScreenRingEnabled,
                onStartTestRing = viewModel::startTestRing,
                onStopActiveAlarm = viewModel::stopActiveAlarm,
                onToggleMealEnabled = { mealId, enabled ->
                    viewModel.toggleMealEnabled(mealId, enabled)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (enabled) "زنگ خور وعده فعال شد" else "زنگ خور وعده غیرفعال شد"
                        )
                    }
                },
                onUpdateMealTime = viewModel::updateMealTime,
                onAddCustomMeal = viewModel::addCustomMeal,
                onDeleteMeal = viewModel::deleteMeal,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
