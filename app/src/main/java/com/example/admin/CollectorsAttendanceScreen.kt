package com.example.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.CollectorAttendanceRepository
import com.example.model.AttendanceStatus
import com.example.model.CollectorAttendanceRecord
import com.example.model.CollectorRole
import com.example.model.CollectorShift
import com.example.model.GarbageCollector
import com.example.model.NeighborhoodZone
import com.example.ui.i18n.lStr
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectorsAttendanceScreen(
    collectors: List<GarbageCollector>,
    attendanceRecords: List<CollectorAttendanceRecord>,
    selectedDateKey: String,
    onDateKeyChange: (String) -> Unit,
    onSaveCollector: (
        existingId: String?,
        name: String,
        code: String,
        phone: String,
        zone: NeighborhoodZone,
        ward: String,
        role: CollectorRole,
        shift: CollectorShift,
        active: Boolean
    ) -> Unit,
    onDeleteCollector: (String) -> Unit,
    onMarkAttendance: (GarbageCollector, AttendanceStatus, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var zoneFilter by remember { mutableStateOf<NeighborhoodZone?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCollector by remember { mutableStateOf<GarbageCollector?>(null) }
    var noteDialogTarget by remember { mutableStateOf<Pair<GarbageCollector, AttendanceStatus>?>(null) }

    val attendanceMap = remember(attendanceRecords) {
        attendanceRecords.associateBy { it.collectorId }
    }

    val activeCollectors = remember(collectors) { collectors.filter { it.active } }
    val filteredCollectors = remember(collectors, zoneFilter) {
        if (zoneFilter == null) collectors else collectors.filter { it.assignedZone == zoneFilter!!.id }
    }

    val presentCount = activeCollectors.count {
        attendanceMap[it.id]?.status == AttendanceStatus.PRESENT.id
    }
    val lateCount = activeCollectors.count {
        attendanceMap[it.id]?.status == AttendanceStatus.LATE.id
    }
    val absentCount = activeCollectors.count {
        attendanceMap[it.id]?.status == AttendanceStatus.ABSENT.id
    }
    val leaveCount = activeCollectors.count {
        attendanceMap[it.id]?.status == AttendanceStatus.ON_LEAVE.id
    }
    val attendanceRate = if (activeCollectors.isNotEmpty()) {
        (((presentCount + lateCount).toFloat() / activeCollectors.size.toFloat()) * 100f).toInt()
    } else 0

    var dateOffset by remember { mutableIntStateOf(0) }

    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Live KPI header
        item(key = "collector_kpis") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AdminNavyPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White)
                        Text(
                            text = lStr(R.string.collectors_screen_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "$attendanceRate%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CollectorKpiTile(lStr(R.string.collectors_kpi_total), "${activeCollectors.size}", Modifier.weight(1f))
                        CollectorKpiTile(lStr(R.string.attendance_present), "$presentCount", Modifier.weight(1f))
                        CollectorKpiTile(lStr(R.string.attendance_late), "$lateCount", Modifier.weight(1f))
                        CollectorKpiTile(lStr(R.string.attendance_absent), "${absentCount + leaveCount}", Modifier.weight(1f))
                    }
                }
            }
        }

        // Action row: Add Collector + Export CSV
        item(key = "collector_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingCollector = null
                        showAddEditDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("add_collector_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lStr(R.string.collectors_add_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("Date,EmployeeCode,Name,Zone,Role,Shift,Status,CheckIn,Note")
                            collectors.forEach { c ->
                                val rec = attendanceMap[c.id]
                                appendLine(
                                    listOf(
                                        selectedDateKey,
                                        c.employeeCode,
                                        c.name,
                                        c.assignedZone,
                                        c.role,
                                        c.shift,
                                        rec?.status ?: "UNMARKED",
                                        rec?.checkInTime.orEmpty(),
                                        rec?.note.orEmpty()
                                    ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
                                )
                            }
                        }
                        runCatching {
                            val file = File(context.cacheDir, "attendance_$selectedDateKey.csv")
                            file.writeText(csv)
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Share Attendance CSV"))
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("export_attendance_csv_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV")
                }
            }
        }

        // Date selector chips
        item(key = "date_selector") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    0 to lStr(R.string.attendance_today),
                    -1 to lStr(R.string.attendance_yesterday),
                    -2 to CollectorAttendanceRepository.offsetDateKey(-2)
                ).forEach { (offset, label) ->
                    val key = CollectorAttendanceRepository.offsetDateKey(offset)
                    FilterChip(
                        selected = selectedDateKey == key,
                        onClick = {
                            dateOffset = offset
                            onDateKeyChange(key)
                        },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Zone filter chips
        item(key = "zone_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = zoneFilter == null,
                    onClick = { zoneFilter = null },
                    label = { Text(lStr(R.string.map_filter_all)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                NeighborhoodZone.entries.forEach { z ->
                    val countInZone = collectors.count { it.assignedZone == z.id && it.active }
                    if (countInZone > 0 || zoneFilter == z) {
                        FilterChip(
                            selected = zoneFilter == z,
                            onClick = { zoneFilter = z },
                            label = { Text("${lStr(z.labelRes)} ($countInZone)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (filteredCollectors.isEmpty()) {
            item(key = "empty_collectors") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = lStr(R.string.collectors_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = lStr(R.string.collectors_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredCollectors, key = { it.id }) { collector ->
                val rec = attendanceMap[collector.id]
                val role = CollectorRole.fromRaw(collector.role)
                val shift = CollectorShift.fromRaw(collector.shift)
                val zone = NeighborhoodZone.fromRaw(collector.assignedZone)

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        when (rec?.status) {
                            AttendanceStatus.PRESENT.id -> AdminEmeraldOps.copy(alpha = 0.55f)
                            AttendanceStatus.LATE.id -> Color(0xFFEF6C00).copy(alpha = 0.55f)
                            AttendanceStatus.ABSENT.id -> AdminCrimsonUrgent.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collector_card_${collector.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = collector.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${collector.employeeCode} • ${lStr(role.labelRes)} • ${lStr(shift.labelRes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(lStr(zone.labelRes), collector.assignedWard).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (collector.phone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${collector.phone}")))
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = lStr(R.string.collectors_call_cd), tint = AdminEmeraldOps)
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingCollector = collector
                                    showAddEditDialog = true
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = lStr(R.string.collectors_edit_cd), tint = AdminNavyPrimary)
                            }
                            IconButton(
                                onClick = { onDeleteCollector(collector.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = lStr(R.string.collectors_delete_cd), tint = AdminCrimsonUrgent)
                            }
                        }

                        if (!collector.active) {
                            Text(
                                text = lStr(R.string.collectors_inactive_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminCrimsonUrgent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AttendanceStatus.entries.forEach { st ->
                                val selected = rec?.status == st.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (st == AttendanceStatus.ABSENT || st == AttendanceStatus.ON_LEAVE) {
                                            noteDialogTarget = collector to st
                                        } else {
                                            onMarkAttendance(collector, st, "")
                                        }
                                    },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = {
                                        Text(
                                            text = lStr(st.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("att_${collector.id}_${st.id}")
                                )
                            }
                        }

                        if (rec != null) {
                            val meta = buildList {
                                if (rec.checkInTime.isNotBlank()) add("${lStr(R.string.attendance_checkin_label)}: ${rec.checkInTime}")
                                if (rec.note.isNotBlank()) add(rec.note)
                            }.joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        CollectorFormDialog(
            initial = editingCollector,
            onDismiss = { showAddEditDialog = false },
            onSave = { name, code, phone, zone, ward, role, shift, active ->
                onSaveCollector(editingCollector?.id, name, code, phone, zone, ward, role, shift, active)
                showAddEditDialog = false
            }
        )
    }

    noteDialogTarget?.let { (collector, status) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { noteDialogTarget = null },
            title = { Text("${collector.name} — ${lStr(status.labelRes)}") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(lStr(R.string.attendance_note_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onMarkAttendance(collector, status, note)
                    noteDialogTarget = null
                }) {
                    Text(lStr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogTarget = null }) {
                    Text(lStr(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CollectorKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectorFormDialog(
    initial: GarbageCollector?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, NeighborhoodZone, String, CollectorRole, CollectorShift, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var code by remember { mutableStateOf(initial?.employeeCode.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var ward by remember { mutableStateOf(initial?.assignedWard.orEmpty()) }
    var zone by remember { mutableStateOf(initial?.let { NeighborhoodZone.fromRaw(it.assignedZone) } ?: NeighborhoodZone.CHENNAI_CENTRAL) }
    var role by remember { mutableStateOf(initial?.let { CollectorRole.fromRaw(it.role) } ?: CollectorRole.SWEEPER) }
    var shift by remember { mutableStateOf(initial?.let { CollectorShift.fromRaw(it.shift) } ?: CollectorShift.MORNING) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lStr(if (initial == null) R.string.collectors_add_btn else R.string.collectors_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(lStr(R.string.collectors_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(lStr(R.string.collectors_code_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(lStr(R.string.collectors_phone_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ward,
                    onValueChange = { ward = it },
                    label = { Text(lStr(R.string.collectors_ward_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(lStr(R.string.collectors_role_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CollectorRole.entries.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(lStr(r.labelRes)) })
                    }
                }
                Text(lStr(R.string.collectors_shift_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CollectorShift.entries.forEach { s ->
                        FilterChip(selected = shift == s, onClick = { shift = s }, label = { Text(lStr(s.labelRes)) })
                    }
                }
                Text(lStr(R.string.collectors_zone_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NeighborhoodZone.entries.forEach { z ->
                        FilterChip(selected = zone == z, onClick = { zone = z }, label = { Text(lStr(z.labelRes)) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(lStr(R.string.collectors_active_label))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, code, phone, zone, ward, role, shift, active) },
                enabled = name.trim().length >= 2 && code.trim().length >= 2
            ) {
                Text(lStr(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lStr(R.string.action_cancel))
            }
        }
    )
}
