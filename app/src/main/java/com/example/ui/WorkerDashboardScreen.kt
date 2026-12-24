package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BinFieldStatus
import com.example.data.local.LocalSuperAppStore
import com.example.data.local.RouteProgressStatus
import com.example.data.local.WorkerTaskItem
import com.example.data.local.WorkerTaskStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.lStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WorkerForest = Color(0xFF104926)
private val WorkerEmerald = Color(0xFF059669)
private val WorkerMint = Color(0xFF64E39B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDashboardScreen(
    workerId: String,
    currentLanguage: AppLanguage,
    onOpenLanguagePicker: () -> Unit,
    onSwitchRole: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onSwitchRole)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val snap by LocalSuperAppStore.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        LocalSuperAppStore.ensureLoaded(context)
    }

    val worker = snap.workers.firstOrNull { it.id == workerId } ?: snap.workers.firstOrNull()
    if (worker == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(lStr(R.string.worker_empty_profile))
        }
        return
    }

    val myTasks = remember(snap.tasks, worker.id) {
        snap.tasks.filter { it.assignedWorkerId == worker.id || it.ward == worker.ward }
    }
    val dumpingTasks = remember(myTasks) { myTasks.filter { it.sourceType != "SCRAP_PICKUP" } }
    val scrapTasks = remember(myTasks) { myTasks.filter { it.sourceType == "SCRAP_PICKUP" } }
    val clearedCount = remember(myTasks) { myTasks.count { it.status == WorkerTaskStatus.CLEARED.id } }
    val wardBins = remember(snap.bins, worker.ward) {
        snap.bins.filter { it.ward == worker.ward }.ifEmpty { snap.bins }
    }

    var pendingClearTask by remember { mutableStateOf<WorkerTaskItem?>(null) }
    var uploadedAfterPhotoUri by remember { mutableStateOf("") }
    var isTalking by remember { mutableStateOf(false) }
    var talkSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isTalking) {
        if (isTalking) {
            talkSeconds = 0
            while (isTalking) {
                delay(1000)
                talkSeconds += 1
            }
        }
    }

    val afterPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadedAfterPhotoUri = uri.toString()
        }
    }

    val routeState = RouteProgressStatus.fromId(worker.routeStatus)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WorkerForest, titleContentColor = Color.White),
                title = {
                    Column {
                        Text(
                            text = worker.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${worker.workerCode} • ${worker.ward}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WorkerMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenLanguagePicker, modifier = Modifier.testTag("worker_lang_btn")) {
                        Icon(Icons.Rounded.Translate, contentDescription = currentLanguage.badge, tint = Color.White)
                    }
                    IconButton(onClick = onSwitchRole, modifier = Modifier.testTag("worker_switch_role_btn")) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = lStr(R.string.action_switch_role), tint = WorkerMint)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Daily Work Summary & Ward Star Appreciation
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = WorkerForest.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, WorkerEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (worker.onDuty) lStr(R.string.worker_status_on_duty) else lStr(R.string.worker_status_off_duty),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (worker.onDuty) WorkerEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = worker.onDuty,
                                    onCheckedChange = { LocalSuperAppStore.toggleWorkerDuty(context, worker.id, it) },
                                    modifier = Modifier.testTag("worker_duty_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WorkerStatPill(lStr(R.string.worker_stat_pickups), "${worker.pickupsCompletedToday}", WorkerEmerald, Modifier.weight(1f))
                                WorkerStatPill(lStr(R.string.worker_stat_cleared), "$clearedCount", WorkerForest, Modifier.weight(1f))
                                WorkerStatPill(lStr(R.string.worker_stat_stars), "★ ${worker.praiseCount}", Color(0xFFD97706), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Prominent Walkie-Talkie Push-to-Talk Voice Button
                item {
                    Button(
                        onClick = {
                            if (!isTalking) {
                                isTalking = true
                            } else {
                                val sec = talkSeconds.coerceAtLeast(1)
                                isTalking = false
                                LocalSuperAppStore.addWalkieUpdate(
                                    context = context,
                                    worker = worker,
                                    message = "Voice update sent from ${worker.ward} (${sec}s)",
                                    durationSec = sec
                                )
                                scope.launch {
                                    snackbarHostState.showSnackbar("Voice update sent to Supervisor (${sec}s)")
                                }
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTalking) Color(0xFFDC2626) else WorkerForest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 72.dp)
                            .testTag("worker_ptt_button")
                    ) {
                        Icon(
                            imageVector = if (isTalking) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = if (isTalking) "STOP & SEND (${talkSeconds}s)" else lStr(R.string.worker_ptt_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isTalking) "Recording voice update for Supervisor…" else lStr(R.string.worker_ptt_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = WorkerMint
                            )
                        }
                    }
                }

                // Today's Assigned Route & Big Start/Complete Toggle
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = WorkerEmerald, modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lStr(R.string.worker_route_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${worker.vehicle} • ${worker.scheduledTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            worker.routeStops.forEachIndexed { idx, stop ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = CircleShape, color = if (routeState == RouteProgressStatus.COMPLETED) WorkerEmerald else WorkerMint.copy(alpha = 0.35f), modifier = Modifier.size(24.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(stop, style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            val (btnLabel, btnIcon, btnColor, nextStatus) = when (routeState) {
                                RouteProgressStatus.NOT_STARTED -> Quad(lStr(R.string.worker_start_route), Icons.Rounded.PlayArrow, WorkerEmerald, RouteProgressStatus.IN_PROGRESS)
                                RouteProgressStatus.IN_PROGRESS -> Quad(lStr(R.string.worker_complete_route), Icons.Rounded.CheckCircle, WorkerForest, RouteProgressStatus.COMPLETED)
                                RouteProgressStatus.COMPLETED -> Quad(lStr(R.string.worker_route_done), Icons.Rounded.CheckCircle, Color(0xFF15803D), RouteProgressStatus.NOT_STARTED)
                            }
                            Button(
                                onClick = {
                                    LocalSuperAppStore.advanceWorkerRoute(context, worker.id, nextStatus)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Route status updated: ${nextStatus.name}")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = btnColor),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("worker_route_toggle_btn")
                            ) {
                                Icon(btnIcon, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(btnLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Assigned Dumping Reports Queue
                item {
                    Text(
                        text = "${lStr(R.string.worker_reports_heading)} (${dumpingTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(dumpingTasks, key = { it.id }) { task ->
                    val isCleared = task.status == WorkerTaskStatus.CLEARED.id
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isCleared) WorkerEmerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (isCleared) WorkerEmerald else Color(0xFFDC2626).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("worker_task_${task.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (isCleared) Icons.Rounded.CheckCircle else Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    tint = if (isCleared) WorkerEmerald else Color(0xFFDC2626)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(task.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = if (isCleared) WorkerEmerald.copy(alpha = 0.16f) else Color(0xFFDC2626).copy(alpha = 0.14f)) {
                                    Text(task.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Text(task.description, style = MaterialTheme.typography.bodySmall)
                            if (task.voiceNoteText.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text("🎙 ${task.voiceNoteText}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${task.latitude},${task.longitude}")
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Map")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+914425619206"))) }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Supervisor")
                                }
                            }
                            if (!isCleared) {
                                Button(
                                    onClick = {
                                        pendingClearTask = task
                                        uploadedAfterPhotoUri = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WorkerEmerald),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("worker_clear_btn_${task.id}")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(lStr(R.string.worker_mark_cleared_photo), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Dustbin Status Quick Taps
                item {
                    Text(
                        text = lStr(R.string.worker_bins_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(wardBins, key = { it.id }) { bin ->
                    val statusColor = when (BinFieldStatus.fromId(bin.status)) {
                        BinFieldStatus.EMPTIED -> WorkerEmerald
                        BinFieldStatus.OVERFLOWING -> Color(0xFFD97706)
                        BinFieldStatus.DAMAGED -> Color(0xFFDC2626)
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = statusColor)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bin.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${bin.area} • ${bin.status}", style = MaterialTheme.typography.labelSmall, color = statusColor)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { LocalSuperAppStore.updateBinStatus(context, bin.id, BinFieldStatus.EMPTIED, worker.name) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(lStr(R.string.worker_bin_emptied))
                                }
                                OutlinedButton(
                                    onClick = { LocalSuperAppStore.updateBinStatus(context, bin.id, BinFieldStatus.DAMAGED, worker.name) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFDC2626))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lStr(R.string.worker_bin_flagged))
                                }
                            }
                        }
                    }
                }

                // Dry Waste / Scrap Pickup Alerts
                if (scrapTasks.isNotEmpty()) {
                    item {
                        Text(
                            text = lStr(R.string.worker_scrap_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(scrapTasks, key = { it.id }) { scrap ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFD97706).copy(alpha = 0.08f)),
                            border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Recycling, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scrap.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${scrap.location} • ${scrap.description}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    // Mandatory After-Cleanup Photo Dialog
    pendingClearTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingClearTask = null },
            icon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = WorkerEmerald) },
            title = { Text(lStr(R.string.worker_after_photo_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(lStr(R.string.worker_after_photo_desc, task.location), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            afterPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("worker_pick_after_photo")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (uploadedAfterPhotoUri.isNotBlank()) "✓ Photo Attached" else lStr(R.string.worker_upload_photo_btn))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalSuperAppStore.markTaskCleared(context, task.id, uploadedAfterPhotoUri, worker.id)
                        pendingClearTask = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Job marked Cleared with photo ✓")
                        }
                    },
                    enabled = uploadedAfterPhotoUri.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = WorkerEmerald),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("worker_confirm_cleared_btn")
                ) {
                    Text(lStr(R.string.worker_confirm_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearTask = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(lStr(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun WorkerStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
