package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.DropEvent
import com.example.model.DropType
import com.example.model.PersianFormat
import com.example.ui.theme.DropColors

@Composable
fun dropColor(type: DropType): Color {
    return when (type) {
        DropType.ARTIFICIAL_TEARS -> DropColors.artificialTears()
        DropType.CLOBIOTIC -> DropColors.clobiotic()
        DropType.BETAZONATE -> DropColors.betazonate()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DropsScheduleScreen(
    uiState: MainUiState,
    notificationGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onFirstDropMinuteChange: (Int) -> Unit,
    onGapMinutesChange: (Int) -> Unit,
    onSleepHourChange: (Int) -> Unit,
    onWakeHourChange: (Int) -> Unit,
    onCalculateClick: () -> Unit,
    onToggleDropAlarms: (Boolean) -> Unit,
    onToggleSingleDropAlarm: (String, Boolean) -> Unit,
    onToggleEventDone: (String, Boolean) -> Unit,
    onClearAllDone: () -> Unit,
    onStopActiveAlarm: () -> Unit,
    onOpenAlarmSettingsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFirstDropPicker by remember { mutableStateOf(false) }
    var showSleepPicker by remember { mutableStateOf(false) }
    var showWakePicker by remember { mutableStateOf(false) }

    if (showFirstDropPicker) {
        PersianTimePickerDialog(
            title = "ساعت اولین قطره",
            initialMinuteOfDay = uiState.draft.firstDropMinute,
            onDismiss = { showFirstDropPicker = false },
            onConfirm = {
                onFirstDropMinuteChange(it)
                showFirstDropPicker = false
            }
        )
    }

    if (showSleepPicker) {
        HourPickerDialog(
            title = "ساعت خواب (۰–۲۳)",
            selectedHour = uiState.draft.sleepHour,
            onDismiss = { showSleepPicker = false },
            onSelectHour = onSleepHourChange
        )
    }

    if (showWakePicker) {
        HourPickerDialog(
            title = "ساعت بیداری (۰–۲۳)",
            selectedHour = uiState.draft.wakeHour,
            onDismiss = { showWakePicker = false },
            onSelectHour = onWakeHourChange
        )
    }

    val schedule = uiState.schedule
    val todayEvents = remember(schedule.events) { schedule.events.filter { !it.isTomorrow } }
    val tomorrowEvents = remember(schedule.events) { schedule.events.filter { it.isTomorrow } }
    val doneCount = remember(schedule.events) { schedule.events.count { it.isDone } }
    val totalCount = schedule.events.size
    val nextPending = remember(schedule.events) { schedule.events.firstOrNull { !it.isDone } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active ringing banner if any alarm or test sound is playing
            if (uiState.activeAlarm != null) {
                item(key = "active_alarm_banner") {
                    ActiveAlarmBanner(
                        title = uiState.activeAlarm.title,
                        subtitle = uiState.activeAlarm.subtitle,
                        onStop = onStopActiveAlarm
                    )
                }
            }

            // Header Hero + Alarm Master Switch
            item(key = "hero_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "برنامه قطره‌های چشمی بعد از عمل",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ساعت ریختن اولین قطره را وارد کنید تا ساعت بقیه قطره‌ها تا شب خودکار محاسبه شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (totalCount > 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (nextPending != null) {
                                            "نوبت بعدی: ${nextPending.dropType.persianName} (${PersianFormat.formatMinute(nextPending.minuteOfDay)})"
                                        } else {
                                            "همه نوبت‌های امروز و فردا تیک خوردند"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${PersianFormat.toPersianNumber(doneCount)} از ${PersianFormat.toPersianNumber(totalCount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // Master Alarm Switch Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (uiState.prefs.alarmConfig.dropAlarmsEnabled) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (uiState.prefs.alarmConfig.dropAlarmsEnabled) {
                                                Icons.Default.NotificationsActive
                                            } else {
                                                Icons.Default.NotificationsOff
                                            },
                                            contentDescription = null,
                                            tint = if (uiState.prefs.alarmConfig.dropAlarmsEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "زنگ خور زمان قطره‌ها",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (uiState.prefs.alarmConfig.dropAlarmsEnabled) {
                                            "فعال • ${uiState.prefs.alarmConfig.ringtoneTitle}"
                                        } else {
                                            "برای زنگ زدن در ساعت هر قطره فعال کنید"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.prefs.alarmConfig.dropAlarmsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !notificationGranted) {
                                        onRequestNotificationPermission()
                                    }
                                    onToggleDropAlarms(enabled)
                                },
                                modifier = Modifier.testTag("drop_alarms_master_switch")
                            )
                        }

                        if (!notificationGranted || !uiState.canScheduleExactAlarms) {
                            PermissionAlertStrip(
                                notificationGranted = notificationGranted,
                                exactAlarmGranted = uiState.canScheduleExactAlarms,
                                onRequestNotification = onRequestNotificationPermission,
                                onOpenExactAlarmSettings = onOpenExactAlarmSettings
                            )
                        }

                        TextButton(
                            onClick = onOpenAlarmSettingsTab,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("go_to_alarm_tab_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 4.dp)
                            )
                            Text(
                                text = "انتخاب صدای زنگ و تنظیم یادآور غذا",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Inputs Card matching the HTML fields
            item(key = "inputs_card") {
                OutlinedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // First Drop Time
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ساعت اولین قطره",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showFirstDropPicker = true }
                                    .testTag("first_drop_time_field")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = PersianFormat.formatMinute(uiState.draft.firstDropMinute),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = "انتخاب ساعت اولین قطره",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Gap between drops (5..30 min)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "فاصله بین قطره‌ها (دقیقه)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { onGapMinutesChange(uiState.draft.gapMinutes - 1) },
                                        enabled = uiState.draft.gapMinutes > 5,
                                        modifier = Modifier.testTag("gap_decrease_button")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "کاهش فاصله")
                                    }
                                    Text(
                                        text = "${PersianFormat.toPersianNumber(uiState.draft.gapMinutes)} دقیقه",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { onGapMinutesChange(uiState.draft.gapMinutes + 1) },
                                        enabled = uiState.draft.gapMinutes < 30,
                                        modifier = Modifier.testTag("gap_increase_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "افزایش فاصله")
                                    }
                                }
                            }
                        }

                        // Sleep & Wake Hour Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HourSelectorTile(
                                label = "ساعت خواب (۰–۲۳)",
                                hour = uiState.draft.sleepHour,
                                icon = Icons.Default.Bedtime,
                                onClick = { showSleepPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sleep_hour_field")
                            )
                            HourSelectorTile(
                                label = "ساعت بیداری (۰–۲۳)",
                                hour = uiState.draft.wakeHour,
                                icon = Icons.Default.WbSunny,
                                onClick = { showWakePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wake_hour_field")
                            )
                        }

                        Button(
                            onClick = onCalculateClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("calculate_schedule_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (uiState.hasPendingDraftChanges) "محاسبه و ذخیره برنامه" else "محاسبه برنامه",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            // Legend + Summary Card (faithful to HTML #out summary)
            item(key = "summary_card") {
                OutlinedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DropType.entries.forEach { type ->
                                val c = dropColor(type)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(c, CircleShape)
                                    )
                                    Text(
                                        text = "${type.persianName} (${type.intervalLabel})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = "اولین قطره‌ها: ${PersianFormat.formatMinute(schedule.firstDropMinute)} — برنامه ۲۴ ساعته — بدون قطره از خواب ${PersianFormat.formatHour(schedule.sleepHour)} تا بیداری ${PersianFormat.formatHour(schedule.wakeHour)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DropType.entries.forEach { type ->
                                val times = schedule.summaryByDrop[type].orEmpty()
                                val timesText = times.joinToString("، ") { PersianFormat.formatMinute(it) }
                                val c = dropColor(type)
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(9.dp)
                                            .background(c, CircleShape)
                                    )
                                    Text(
                                        text = "${type.persianName}: $timesText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timeline List Header
            item(key = "timeline_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "جدول ساعت‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (doneCount > 0) {
                        TextButton(
                            onClick = onClearAllDone,
                            modifier = Modifier.testTag("clear_done_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 4.dp)
                            )
                            Text("پاک کردن تیک‌ها", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (todayEvents.isNotEmpty()) {
                item(key = "day_today") {
                    Text(
                        text = "امروز",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(todayEvents, key = { it.id }) { event ->
                    DropEventRow(
                        event = event,
                        masterAlarmEnabled = uiState.prefs.alarmConfig.dropAlarmsEnabled,
                        onToggleDone = { onToggleEventDone(event.id, it) },
                        onToggleAlarm = { onToggleSingleDropAlarm(event.id, it) }
                    )
                }
            }

            if (tomorrowEvents.isNotEmpty()) {
                item(key = "day_tomorrow") {
                    Text(
                        text = "فردا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
                    )
                }
                items(tomorrowEvents, key = { it.id }) { event ->
                    DropEventRow(
                        event = event,
                        masterAlarmEnabled = uiState.prefs.alarmConfig.dropAlarmsEnabled,
                        onToggleDone = { onToggleEventDone(event.id, it) },
                        onToggleAlarm = { onToggleSingleDropAlarm(event.id, it) }
                    )
                }
            }

            // Medical Notes Card (from HTML)
            item(key = "notes_card") {
                OutlinedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "نکات مهم مصرف",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val notes = listOf(
                            "فاصله‌ها طبق یادداشت روی جعبه‌ها هستند: اشک مصنوعی هر ۲ ساعت، کلوبیوتیک هر ۳ ساعت، بتازونیت هر ۴ ساعت.",
                            "بین دو قطره مختلف حداقل ۵ دقیقه فاصله بگذارید؛ اگر ساعت‌ها نزدیک شوند، برنامه قطره بعدی را کمی جلو می‌اندازد.",
                            "هر روز فقط ساعت اولین قطره را عوض کنید؛ ساعت خواب و بیداری در برنامه ذخیره می‌شود. فاصله شب ترجیحاً بیشتر از ۷ ساعت نباشد.",
                            "این ابزار فقط ساعت‌ها را حساب می‌کند. دستور نهایی و تعداد روزهای مصرف را از چشم‌پزشک یا داروخانه بپرسید."
                        )
                        notes.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourSelectorTile(
    label: String,
    hour: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = PersianFormat.formatHour(hour),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun DropEventRow(
    event: DropEvent,
    masterAlarmEnabled: Boolean,
    onToggleDone: (Boolean) -> Unit,
    onToggleAlarm: (Boolean) -> Unit
) {
    val barColor = dropColor(event.dropType)
    val bgColor by animateColorAsState(
        targetValue = if (event.isDone) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "rowBg"
    )

    OutlinedCard(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drop_row_${event.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleDone(!event.isDone) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = event.isDone,
                onCheckedChange = onToggleDone,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("drop_checkbox_${event.id}")
            )

            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = PersianFormat.formatMinute(event.minuteOfDay),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textDecoration = if (event.isDone) TextDecoration.LineThrough else TextDecoration.None,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .width(58.dp)
                    .alpha(if (event.isDone) 0.5f else 1f)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (event.isDone) 0.5f else 1f)
            ) {
                Text(
                    text = event.dropType.persianName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (event.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = event.dropType.intervalLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = masterAlarmEnabled && !event.isDone) {
                IconButton(
                    onClick = { onToggleAlarm(!event.alarmEnabled) },
                    modifier = Modifier.testTag("drop_alarm_toggle_${event.id}")
                ) {
                    Icon(
                        imageVector = if (event.alarmEnabled) Icons.Outlined.Notifications else Icons.Default.AlarmOff,
                        contentDescription = if (event.alarmEnabled) "غیرفعال کردن زنگ این نوبت" else "فعال کردن زنگ این نوبت",
                        tint = if (event.alarmEnabled) barColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveAlarmBanner(
    title: String,
    subtitle: String,
    onStop: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            FilledTonalButton(
                onClick = onStop,
                modifier = Modifier.testTag("banner_stop_alarm_button")
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeOff,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 4.dp)
                )
                Text("قطع زنگ")
            }
        }
    }
}

@Composable
fun PermissionAlertStrip(
    notificationGranted: Boolean,
    exactAlarmGranted: Boolean,
    onRequestNotification: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!notificationGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "برای نمایش اعلان و زنگ خور، دسترسی اعلان را فعال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onRequestNotification,
                        modifier = Modifier.testTag("grant_notification_button")
                    ) {
                        Text("فعال‌سازی")
                    }
                }
            }
            if (!exactAlarmGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "برای زنگ زدن دقیق سر ثانیه، اجازه زنگ دقیق را بدهید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenExactAlarmSettings,
                        modifier = Modifier.testTag("grant_exact_alarm_button")
                    ) {
                        Text("تنظیمات")
                    }
                }
            }
        }
    }
}
