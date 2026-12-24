package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LocalSuperAppStore
import com.example.data.local.LocalWorkerProfile
import com.example.data.local.WorkerTaskStatus
import com.example.model.DispatchReport
import com.example.model.GarbageCollector
import com.example.model.ReportStatus
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageWorkersAdminScreen(
    onSnackbar: (String) -> Unit,
    collectors: List<GarbageCollector> = emptyList(),
    liveReports: List<DispatchReport> = emptyList(),
    onAssignReportToWorker: ((DispatchReport, String) -> Unit)? = null,
    onMarkReportCleared: ((DispatchReport, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snap by LocalSuperAppStore.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        LocalSuperAppStore.ensureLoaded(context)
    }

    var editingWorker by remember { mutableStateOf<LocalWorkerProfile?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val pendingCount = snap.tasks.count { it.status == WorkerTaskStatus.PENDING.id }
    val inProgressCount = snap.tasks.count { it.status == WorkerTaskStatus.IN_PROGRESS.id }
    val clearedCount = snap.tasks.count { it.status == WorkerTaskStatus.CLEARED.id }
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val staffNames = remember(snap.workers, collectors) {
        (snap.workers.map { it.name.trim() } + collectors.map { it.name.trim() })
            .filter { it.isNotBlank() }
            .distinct()
    }
    val openLiveReports = remember(liveReports) {
        liveReports.filter { ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lStr(R.string.admin_manage_workers_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (collectors.isNotEmpty()) {
                            "${snap.workers.count { it.onDuty }}/${snap.workers.size} Workers • ${collectors.count { it.active }}/${collectors.size} Collectors"
                        } else {
                            "${snap.workers.count { it.onDuty }} On Duty / ${snap.workers.size} Total"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingWorker = null
                        showAddDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_worker_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lStr(R.string.admin_add_worker_btn))
                }
            }
        }

        // Live Daily Progress Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressBadge(lStr(R.string.admin_progress_pending), "$pendingCount", Color(0xFFDC2626), Modifier.weight(1f))
                ProgressBadge(lStr(R.string.admin_progress_in_progress), "$inProgressCount", Color(0xFFD97706), Modifier.weight(1f))
                ProgressBadge(lStr(R.string.admin_progress_cleared), "$clearedCount", AdminEmeraldOps, Modifier.weight(1f))
            }
        }

        // Worker Roster CRUD
        items(snap.workers, key = { it.id }) { worker ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (worker.onDuty) AdminEmeraldOps.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("admin_worker_card_${worker.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${worker.name} (${worker.workerCode} • PIN ${worker.pin})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${worker.ward} • ${worker.vehicle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${worker.phone} • Route: ${worker.routeStatus} • ★ ${worker.praiseCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminEmeraldOps
                            )
                        }
                        Switch(
                            checked = worker.onDuty,
                            onCheckedChange = { LocalSuperAppStore.toggleWorkerDuty(context, worker.id, it) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                editingWorker = worker
                                showAddDialog = true
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lStr(R.string.action_edit))
                        }
                        IconButton(
                            onClick = {
                                LocalSuperAppStore.deleteWorker(context, worker.id)
                                onSnackbar("Removed ${worker.name}")
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete worker", tint = Color(0xFFDC2626))
                        }
                    }
                }
            }
        }

        // Open Dumping Reports Assignment & Clear on Behalf
        item {
            Text(
                text = lStr(R.string.admin_assign_tasks_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(snap.tasks, key = { it.id }) { task ->
            val assignedWorker = snap.workers.firstOrNull { it.id == task.assignedWorkerId }
            val isCleared = task.status == WorkerTaskStatus.CLEARED.id
            var dropdownExpanded by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (isCleared) AdminEmeraldOps.copy(alpha = 0.35f) else Color(0xFFD97706).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${task.location} • ${task.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isCleared) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Cleared", tint = AdminEmeraldOps)
                        }
                    }

                    if (!isCleared && snap.workers.isNotEmpty()) {
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = assignedWorker?.name ?: "Assign Worker",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(lStr(R.string.admin_assigned_worker_label)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                snap.workers.forEach { w ->
                                    DropdownMenuItem(
                                        text = { Text("${w.name} (${w.ward})") },
                                        onClick = {
                                            dropdownExpanded = false
                                            LocalSuperAppStore.assignTaskToWorker(context, task.id, w.id)
                                            onSnackbar("Assigned to ${w.name}")
                                        }
                                    )
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                LocalSuperAppStore.markTaskCleared(context, task.id, "", task.assignedWorkerId.ifBlank { null })
                                onSnackbar("Marked cleared on worker's behalf")
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lStr(R.string.admin_clear_behalf_btn))
                        }
                    }
                }
            }
        }

        // Live Citizen Dumping Reports Assignment
        if (openLiveReports.isNotEmpty() && (onAssignReportToWorker != null || onMarkReportCleared != null)) {
            item {
                Text(
                    text = lStr(R.string.admin_citizen_reports_assign_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(openLiveReports.take(15), key = { "live_rep_${it.id}" }) { report ->
                var reportDropdownExpanded by remember { mutableStateOf(false) }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AdminNavyPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth().testTag("admin_worker_live_report_${report.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = report.location.ifBlank { report.issueType },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append(report.status)
                                if (report.assignedToName.isNotBlank()) {
                                    append(" • ")
                                    append(lStr(R.string.admin_assigned_to_fmt, report.assignedToName))
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (staffNames.isNotEmpty() && onAssignReportToWorker != null) {
                            ExposedDropdownMenuBox(
                                expanded = reportDropdownExpanded,
                                onExpandedChange = { reportDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = report.assignedToName.ifBlank { lStr(R.string.admin_assign_staff_label) },
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(lStr(R.string.admin_assign_staff_label)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reportDropdownExpanded) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = reportDropdownExpanded,
                                    onDismissRequest = { reportDropdownExpanded = false }
                                ) {
                                    staffNames.forEach { staffName ->
                                        DropdownMenuItem(
                                            text = { Text(staffName) },
                                            onClick = {
                                                reportDropdownExpanded = false
                                                onAssignReportToWorker(report, staffName)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (onMarkReportCleared != null) {
                            FilledTonalButton(
                                onClick = {
                                    val staff = report.assignedToName.ifBlank {
                                        staffNames.firstOrNull() ?: "Sanitary Supervisor"
                                    }
                                    onMarkReportCleared(report, staff)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lStr(R.string.admin_clear_behalf_btn))
                            }
                        }
                    }
                }
            }
        }

        // Worker Push-to-Talk Voice Updates Feed
        if (snap.walkieUpdates.isNotEmpty()) {
            item {
                Text(
                    text = lStr(R.string.admin_walkie_updates_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(snap.walkieUpdates, key = { it.id }) { upd ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminNavyPrimary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = AdminNavyPrimary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${upd.workerName} • ${upd.ward}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(upd.message, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(timeFmt.format(Date(upd.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        WorkerProfileEditorDialog(
            initial = editingWorker,
            onDismiss = { showAddDialog = false },
            onSave = { profile ->
                LocalSuperAppStore.saveWorker(context, profile)
                showAddDialog = false
                onSnackbar("Saved worker ${profile.name}")
            }
        )
    }
}

@Composable
private fun ProgressBadge(label: String, count: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkerProfileEditorDialog(
    initial: LocalWorkerProfile?,
    onDismiss: () -> Unit,
    onSave: (LocalWorkerProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var code by remember { mutableStateOf(initial?.workerCode ?: "NK-104") }
    var pin by remember { mutableStateOf(initial?.pin ?: "4567") }
    var ward by remember { mutableStateOf(initial?.ward ?: "Ward 105 • Kilpauk") }
    var vehicle by remember { mutableStateOf(initial?.vehicle ?: "Kuppai Vandi E-Cart") }
    var phone by remember { mutableStateOf(initial?.phone ?: "+91 ") }
    var onDuty by remember { mutableStateOf(initial?.onDuty ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = AdminEmeraldOps) },
        title = { Text(if (initial == null) "Add Sanitation Worker" else "Edit Worker Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Worker ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("PIN") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = ward, onValueChange = { ward = it }, label = { Text("Assigned Ward") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Vehicle / Cart") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("On Duty")
                    Switch(checked = onDuty, onCheckedChange = { onDuty = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = (initial ?: LocalWorkerProfile(
                        id = "",
                        workerCode = code,
                        pin = pin,
                        name = name,
                        ward = ward,
                        zoneId = "chennai_central",
                        vehicle = vehicle,
                        phone = phone,
                        scheduledTime = "6:30 AM – 10:30 AM",
                        onDuty = onDuty,
                        routeStops = listOf("Main Road", "Market Junction", "Park Corner")
                    )).copy(
                        name = name.trim().ifBlank { "Sanitation Worker" },
                        workerCode = code.trim().ifBlank { "NK-100" },
                        pin = pin.trim().ifBlank { "1234" },
                        ward = ward.trim().ifBlank { "Ward 102" },
                        vehicle = vehicle.trim().ifBlank { "Kuppai Vandi" },
                        phone = phone.trim(),
                        onDuty = onDuty
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(lStr(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(lStr(R.string.action_cancel))
            }
        }
    )
}
