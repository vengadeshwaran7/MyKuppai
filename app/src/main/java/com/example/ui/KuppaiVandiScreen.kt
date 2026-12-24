package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compost
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationImportant
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.NeighborhoodZone
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.model.ScheduleWasteType
import com.example.model.WardSchedule
import com.example.model.WasteReport
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamRecyclingColor
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LocalSuperAppStore
import com.example.data.local.WorkerTaskStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun wasteTypeAccent(type: ScheduleWasteType): Color = when (type) {
    ScheduleWasteType.WET -> StreamCompostColor
    ScheduleWasteType.DRY -> StreamRecyclingColor
    ScheduleWasteType.EWASTE -> StreamEwasteColor
    ScheduleWasteType.MIXED -> Color(0xFF607D8B)
}

private fun wasteTypeIcon(type: ScheduleWasteType): ImageVector = when (type) {
    ScheduleWasteType.WET -> Icons.Rounded.Compost
    ScheduleWasteType.DRY -> Icons.Rounded.Recycling
    ScheduleWasteType.EWASTE -> Icons.Rounded.Devices
    ScheduleWasteType.MIXED -> Icons.Rounded.LocalShipping
}

@Composable
fun KuppaiVandiScreen(
    zone: NeighborhoodZone,
    streetAddress: String,
    customSchedule: WardSchedule?,
    reportsState: UiState<List<WasteReport>>,
    onSendMissedPickup: (dateIso: String, onDone: (Boolean) -> Unit) -> Unit,
    onOpenDriversMap: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val schedule = remember(zone, customSchedule) {
        customSchedule ?: WardSchedule.defaultForZone(zone)
    }
    val todayCal = remember { Calendar.getInstance() }
    val todayDow = todayCal.get(Calendar.DAY_OF_WEEK)
    val todayWaste = schedule.wasteTypeForDay(todayDow)
    val todayAccent = wasteTypeAccent(todayWaste)
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayDisplay = remember { SimpleDateFormat("EEEE, dd MMM", Locale.getDefault()).format(Date()) }

    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val missedReports = remember(reports) {
        reports.filter { ReportIssueType.fromRaw(it.issueType) == ReportIssueType.MISSED_PICKUP }
    }
    val alreadyAlertedToday = remember(missedReports, todayIso) {
        missedReports.any { r ->
            val ts = r.createdAt?.toDate() ?: return@any false
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(ts) == todayIso
        }
    }

    var isSubmitting by remember { mutableStateOf(false) }

    val weekDays = remember {
        listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .longPressHelp(lStr(R.string.action_cancel))
                            .testTag("kuppai_vandi_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_cancel)
                        )
                    }
                    Text(
                        text = lStr(R.string.kuppai_vandi_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Today's Schedule Hero Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = todayAccent.copy(alpha = 0.14f)
                    ),
                    border = BorderStroke(1.dp, todayAccent.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(todayAccent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = wasteTypeIcon(todayWaste),
                                    contentDescription = lStr(todayWaste.labelRes),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${lStr(R.string.kuppai_vandi_today_label)} • $todayDisplay",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = todayAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = lStr(todayWaste.labelRes),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = lStr(R.string.kuppai_vandi_time_window, schedule.pickupWindow),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = streetAddress.ifBlank { lStr(zone.labelRes) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (schedule.note.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = schedule.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (onOpenDriversMap != null) {
                            Button(
                                onClick = onOpenDriversMap,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_kuppai_vandi_live_map_btn")
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(lStr(R.string.drivers_gps_title), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Assigned Ward Sanitation Worker Card + One-Tap Praise
            item {
                val ctx = LocalContext.current
                val superSnap by LocalSuperAppStore.state.collectAsStateWithLifecycle()
                val assignedWorker = remember(superSnap.workers, zone) {
                    superSnap.workers.firstOrNull { it.zoneId == zone.id } ?: superSnap.workers.firstOrNull()
                }
                val completedTasks = remember(superSnap.tasks, assignedWorker?.id) {
                    superSnap.tasks.filter {
                        it.status == WorkerTaskStatus.CLEARED.id &&
                            (assignedWorker == null || it.assignedWorkerId == assignedWorker.id || it.ward == assignedWorker.ward)
                    }
                }
                if (assignedWorker != null) {
                    var praisedJustNow by remember(assignedWorker.id) { mutableStateOf(false) }
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("citizen_ward_worker_card"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF059669).copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF104926),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = Color(0xFF64E39B))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lStr(R.string.kuppai_vandi_worker_heading),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF059669),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = assignedWorker.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${assignedWorker.ward} • ${assignedWorker.scheduledTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (assignedWorker.onDuty) Color(0xFF059669).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (assignedWorker.onDuty) lStr(R.string.worker_status_on_duty) else lStr(R.string.worker_status_off_duty),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (assignedWorker.onDuty) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = lStr(R.string.kuppai_vandi_worker_stars, assignedWorker.praiseCount),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        LocalSuperAppStore.praiseWorker(ctx, assignedWorker.id, completedTasks.firstOrNull { !it.praisedByCitizen }?.id)
                                        praisedJustNow = true
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("say_thanks_worker_button")
                                ) {
                                    Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (praisedJustNow) lStr(R.string.kuppai_vandi_praised_thanks) else lStr(R.string.kuppai_vandi_praise_btn))
                                }
                            }
                        }
                    }
                }
            }

            // One-Tap Missed Pickup Alert Button
            item {
                if (alreadyAlertedToday) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lStr(R.string.kuppai_vandi_already_reported_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lStr(R.string.kuppai_vandi_already_reported_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            if (!isSubmitting) {
                                isSubmitting = true
                                onSendMissedPickup(todayIso) {
                                    isSubmitting = false
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD84315),
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .longPressHelp(lStr(R.string.help_lp_missed_pickup))
                            .testTag("missed_pickup_one_tap_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.NotificationImportant,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lStr(R.string.kuppai_vandi_missed_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lStr(R.string.kuppai_vandi_missed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Weekly Overview
            item {
                Text(
                    text = lStr(R.string.kuppai_vandi_weekly_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        weekDays.forEach { day ->
                            val isToday = day == todayDow
                            val wType = schedule.wasteTypeForDay(day)
                            val accent = wasteTypeAccent(wType)
                            val dayName = remember(day) {
                                Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, day) }
                                    .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault())
                                    .orEmpty()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isToday) accent.copy(alpha = 0.10f) else Color.Transparent
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = accent.copy(alpha = 0.16f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = lStr(wType.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Missed Pickup Alerts
            if (missedReports.isNotEmpty()) {
                item {
                    Text(
                        text = lStr(R.string.kuppai_vandi_recent_alerts),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(missedReports.take(5), key = { it.id }) { report ->
                    val normStatus = ReportStatus.fromRaw(report.status).normalized()
                    val isCleaned = normStatus == ReportStatus.CLEANED
                    val dateText = report.createdAt?.toDate()?.let {
                        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(it)
                    }.orEmpty()
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isCleaned) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (isCleaned) StreamCompostColor else Color(0xFFD84315),
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = report.location,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (dateText.isNotBlank()) {
                                    Text(
                                        text = dateText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = (if (isCleaned) StreamCompostColor else Color(0xFFD84315)).copy(alpha = 0.14f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = lStr(normStatus.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCleaned) StreamCompostColor else Color(0xFFD84315),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
