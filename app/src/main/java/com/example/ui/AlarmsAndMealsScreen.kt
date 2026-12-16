package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MealReminder
import com.example.model.PersianFormat
import com.example.model.RingtoneOption
import com.example.ui.theme.DropColors

@Composable
fun AlarmsAndMealsScreen(
    uiState: MainUiState,
    notificationGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onSelectRingtone: (RingtoneOption) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onToggleFullScreenRing: (Boolean) -> Unit,
    onStartTestRing: () -> Unit,
    onStopActiveAlarm: () -> Unit,
    onToggleMealEnabled: (String, Boolean) -> Unit,
    onUpdateMealTime: (String, Int) -> Unit,
    onAddCustomMeal: (String, Int) -> Unit,
    onDeleteMeal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRingtoneDialog by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealReminder?>(null) }
    var showAddMealDialog by remember { mutableStateOf(false) }

    if (showRingtoneDialog) {
        RingtonePickerDialog(
            ringtones = uiState.availableRingtones,
            selectedUri = uiState.prefs.alarmConfig.ringtoneUri,
            onDismiss = { showRingtoneDialog = false },
            onSelect = onSelectRingtone
        )
    }

    editingMeal?.let { meal ->
        PersianTimePickerDialog(
            title = "ساعت ${meal.title}",
            initialMinuteOfDay = meal.minuteOfDay,
            onDismiss = { editingMeal = null },
            onConfirm = { newMinute ->
                onUpdateMealTime(meal.id, newMinute)
                editingMeal = null
            }
        )
    }

    if (showAddMealDialog) {
        AddMealDialog(
            onDismiss = { showAddMealDialog = false },
            onAdd = onAddCustomMeal
        )
    }

    val isTestingRing = uiState.activeAlarm?.isTest == true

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
            if (uiState.activeAlarm != null) {
                item(key = "active_alarm_banner_tab2") {
                    ActiveAlarmBanner(
                        title = uiState.activeAlarm.title,
                        subtitle = uiState.activeAlarm.subtitle,
                        onStop = onStopActiveAlarm
                    )
                }
            }

            if (!notificationGranted || !uiState.canScheduleExactAlarms) {
                item(key = "permission_strip_tab2") {
                    PermissionAlertStrip(
                        notificationGranted = notificationGranted,
                        exactAlarmGranted = uiState.canScheduleExactAlarms,
                        onRequestNotification = onRequestNotificationPermission,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings
                    )
                }
            }

            // Section 1: Ringtone & Alarm Sound Configuration
            item(key = "ringtone_settings_card") {
                OutlinedCard(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "تنظیمات زنگ خور",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "برای زنگ قطره‌ها و یادآورهای زمان غذا",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Ringtone Selector Row
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showRingtoneDialog = true }
                                .testTag("select_ringtone_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "صدای زنگ خور",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = uiState.prefs.alarmConfig.ringtoneTitle,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "تغییر",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Test Ringtone Button
                        Button(
                            onClick = {
                                if (isTestingRing) onStopActiveAlarm() else onStartTestRing()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_ringtone_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = if (isTestingRing) {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            } else {
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            }
                        ) {
                            Icon(
                                imageVector = if (isTestingRing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = if (isTestingRing) "قطع صدای تست زنگ" else "تست زنگ خور",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // Vibration toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "لرزش هنگام زنگ",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Switch(
                                checked = uiState.prefs.alarmConfig.vibrateEnabled,
                                onCheckedChange = onToggleVibrate,
                                modifier = Modifier.testTag("vibrate_switch")
                            )
                        }

                        // Full-screen wake alarm toggle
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
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        text = "صفحه زنگ تمام‌صفحه",
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = "نمایش صفحه هشدار با دکمه تعویق و قطع زنگ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.prefs.alarmConfig.fullScreenRingEnabled,
                                onCheckedChange = onToggleFullScreenRing,
                                modifier = Modifier.testTag("fullscreen_ring_switch")
                            )
                        }
                    }
                }
            }

            // Section 2: Meal Time Alarms ("موقع غذا رو خبر بدهد")
            item(key = "meals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "زنگ خور زمان غذا",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "وعده‌هایی که می‌خواهید سر ساعت خبر بدهند را فعال کنید",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(uiState.prefs.meals, key = { it.id }) { meal ->
                MealReminderCard(
                    meal = meal,
                    onToggle = { enabled ->
                        if (enabled && !notificationGranted) {
                            onRequestNotificationPermission()
                        }
                        onToggleMealEnabled(meal.id, enabled)
                    },
                    onEditTime = { editingMeal = meal },
                    onDelete = { onDeleteMeal(meal.id) }
                )
            }

            item(key = "add_meal_button") {
                OutlinedButton(
                    onClick = { showAddMealDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("add_meal_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "افزودن یادآور غذا یا زمان دلخواه",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun MealReminderCard(
    meal: MealReminder,
    onToggle: (Boolean) -> Unit,
    onEditTime: () -> Unit,
    onDelete: () -> Unit
) {
    val mealAccent = DropColors.meal()
    val icon: ImageVector = when (meal.id) {
        "meal_breakfast" -> Icons.Default.Coffee
        "meal_dinner" -> Icons.Default.DinnerDining
        else -> Icons.Default.Restaurant
    }

    OutlinedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (meal.enabled) mealAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_card_${meal.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (meal.enabled) mealAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (meal.enabled) mealAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onEditTime)
                        .testTag("meal_time_${meal.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "تغییر ساعت ${meal.title}",
                            tint = mealAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = PersianFormat.formatMinute(meal.minuteOfDay),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!meal.isDefault) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_meal_${meal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "حذف ${meal.title}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Switch(
                checked = meal.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("meal_switch_${meal.id}")
            )
        }
    }
}
