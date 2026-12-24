package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.VoiceNotePlayer
import com.example.location.LocationHelper
import com.example.media.CivicMediaHelper
import com.example.model.DispatchReport
import com.example.model.NeighborhoodZone
import com.example.model.ReportIssueType
import com.example.model.ReportSeverity
import com.example.model.ReportStatus
import com.example.ui.ErrorBannerCard
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class SupervisorQueueFilter {
    PENDING, DONE, ALL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsScreen(
    reportsState: UiState<List<DispatchReport>>,
    sortMode: SupervisorSortMode,
    onSortModeChange: (SupervisorSortMode) -> Unit,
    highlightedReportId: String? = null,
    onClearHighlight: () -> Unit = {},
    staffCandidates: List<String> = emptyList(),
    onAssignStaff: ((DispatchReport, String) -> Unit)? = null,
    onUpdateReport: (DispatchReport, ReportStatus, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(SupervisorQueueFilter.PENDING) }
    var resolveTarget by remember { mutableStateOf<DispatchReport?>(null) }
    var resolveNote by remember { mutableStateOf("") }
    var previewPhotoModel by remember { mutableStateOf<Any?>(null) }
    val listState = rememberLazyListState()

    val allReports = (reportsState as? UiState.Success)?.data.orEmpty()
    val openCount = remember(allReports) {
        allReports.count { ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED }
    }

    LaunchedEffect(highlightedReportId, allReports) {
        val targetId = highlightedReportId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val matched = allReports.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        searchQuery = ""
        filterMode = if (ReportStatus.fromRaw(matched.status).normalized() == ReportStatus.CLEANED) {
            SupervisorQueueFilter.ALL
        } else {
            SupervisorQueueFilter.PENDING
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
                color = AdminEmeraldOps.copy(alpha = 0.10f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = AdminEmeraldOps,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = lStr(R.string.admin_simple_reports_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AdminAmberContainer
                    ) {
                        Text(
                            text = "$openCount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AdminAmberAlert,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(80) },
                placeholder = { Text(lStr(R.string.admin_search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("admin_reports_search")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterMode == SupervisorQueueFilter.PENDING,
                        onClick = { filterMode = SupervisorQueueFilter.PENDING },
                        label = { Text(lStr(R.string.admin_filter_pending), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == SupervisorQueueFilter.DONE,
                        onClick = { filterMode = SupervisorQueueFilter.DONE },
                        label = { Text(lStr(R.string.admin_filter_done), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == SupervisorQueueFilter.ALL,
                        onClick = { filterMode = SupervisorQueueFilter.ALL },
                        label = { Text(lStr(R.string.filter_all), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == SupervisorSortMode.DATE,
                        onClick = { onSortModeChange(SupervisorSortMode.DATE) },
                        leadingIcon = { Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(lStr(R.string.supervisor_sort_date), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("supervisor_sort_date_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode == SupervisorSortMode.WARD,
                        onClick = { onSortModeChange(SupervisorSortMode.WARD) },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(lStr(R.string.supervisor_sort_ward), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("supervisor_sort_ward_chip")
                    )
                }
            }

            when (reportsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    ErrorBannerCard(message = reportsState.message, modifier = Modifier.padding(16.dp))
                }
                is UiState.Success -> {
                    val filteredAndSorted = remember(reportsState.data, searchQuery, filterMode, sortMode) {
                        val q = searchQuery.trim().lowercase()
                        val filtered = reportsState.data.filter { r ->
                            val norm = ReportStatus.fromRaw(r.status).normalized()
                            val matchesMode = when (filterMode) {
                                SupervisorQueueFilter.ALL -> true
                                SupervisorQueueFilter.PENDING -> norm != ReportStatus.CLEANED
                                SupervisorQueueFilter.DONE -> norm == ReportStatus.CLEANED
                            }
                            val matchesQuery = q.isBlank() ||
                                r.location.lowercase().contains(q) ||
                                r.description.lowercase().contains(q) ||
                                r.reporterLabel.lowercase().contains(q) ||
                                r.neighborhoodZone.lowercase().contains(q)
                            matchesMode && matchesQuery
                        }
                        when (sortMode) {
                            SupervisorSortMode.DATE -> filtered.sortedByDescending {
                                it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                            }
                            SupervisorSortMode.WARD -> filtered.sortedWith(
                                compareBy<DispatchReport>(
                                    { it.neighborhoodZone.lowercase() },
                                    { it.location.lowercase() }
                                ).thenByDescending {
                                    it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L
                                }
                            )
                        }
                    }

                    if (filteredAndSorted.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = AdminEmeraldOps,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(lStr(R.string.admin_empty_reports))
                                }
                            }
                        }
                    } else {
                        LaunchedEffect(highlightedReportId, filteredAndSorted) {
                            val targetId = highlightedReportId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
                            val idx = filteredAndSorted.indexOfFirst { it.id == targetId }
                            if (idx >= 0) {
                                listState.animateScrollToItem(idx)
                            }
                        }

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredAndSorted, key = { it.id }) { report ->
                                val issue = ReportIssueType.fromRaw(report.issueType)
                                val severity = ReportSeverity.fromRaw(report.severity)
                                val status = ReportStatus.fromRaw(report.status).normalized()
                                val zone = NeighborhoodZone.fromRaw(report.neighborhoodZone)
                                val isHighlighted = highlightedReportId == report.id
                                val photoModel = remember(report.photoData, report.beforePhotoUri) {
                                    CivicMediaHelper.decodePhotoModel(report.photoData, report.beforePhotoUri)
                                }
                                val dateLabel = remember(report.createdAt) {
                                    report.createdAt?.toDate()?.let {
                                        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(it)
                                    }.orEmpty()
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_report_card_${report.id}"),
                                    shape = MaterialTheme.shapes.large,
                                    border = when {
                                        isHighlighted -> BorderStroke(2.dp, AdminCrimsonUrgent)
                                        severity == ReportSeverity.HIGH && status != ReportStatus.CLEANED ->
                                            BorderStroke(1.dp, AdminCrimsonUrgent.copy(alpha = 0.45f))
                                        else -> null
                                    },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 4.dp else 1.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (language == AppLanguage.TAMIL) issue.titleTa else issue.titleEn,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = listOfNotNull(
                                                        lStr(zone.labelRes),
                                                        report.reporterLabel,
                                                        dateLabel.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = when (status) {
                                                    ReportStatus.REPORTED -> MaterialTheme.colorScheme.errorContainer
                                                    ReportStatus.IN_PROGRESS -> AdminAmberContainer
                                                    else -> AdminEmeraldContainer
                                                }
                                            ) {
                                                Text(
                                                    text = lStr(status.labelRes),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        if (photoModel != null) {
                                            AsyncImage(
                                                model = photoModel,
                                                contentDescription = issue.titleEn,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(170.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .clickable { previewPhotoModel = photoModel }
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = AdminCrimsonUrgent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = report.location,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            FilledTonalButton(
                                                onClick = {
                                                    LocationHelper.openInGoogleMaps(
                                                        context = context,
                                                        queryAddress = report.location
                                                    )
                                                },
                                                contentPadding = SmallButtonDefaults.CompactPadding,
                                                modifier = Modifier
                                                    .heightIn(min = SmallButtonDefaults.MinHeight)
                                                    .testTag("supervisor_open_map_${report.id}")
                                            ) {
                                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = lStr(R.string.supervisor_open_maps),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 2,
                                                    textAlign = TextAlign.Center,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Text(
                                            text = report.description,
                                            style = MaterialTheme.typography.bodyMedium
                                        )

                                        if (report.voiceNoteData.isNotBlank()) {
                                            VoiceNotePlayer(
                                                voiceNoteData = report.voiceNoteData,
                                                durationSec = report.voiceNoteDurationSec.toInt().coerceAtLeast(1)
                                            )
                                        }

                                        if (report.assignedToName.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = AdminNavyPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = lStr(R.string.admin_assigned_to_fmt, report.assignedToName),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AdminNavyPrimary
                                                )
                                            }
                                        }

                                        if (report.resolutionNote.isNotBlank()) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = report.resolutionNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }

                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (status != ReportStatus.CLEANED && staffCandidates.isNotEmpty() && onAssignStaff != null) {
                                                var staffMenuExpanded by remember { mutableStateOf(false) }
                                                Box {
                                                    OutlinedButton(
                                                        onClick = { staffMenuExpanded = true },
                                                        contentPadding = SmallButtonDefaults.CompactPadding,
                                                        modifier = Modifier
                                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                                            .testTag("supervisor_assign_staff_${report.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = report.assignedToName.ifBlank { lStr(R.string.admin_assign_staff_label) },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = staffMenuExpanded,
                                                        onDismissRequest = { staffMenuExpanded = false }
                                                    ) {
                                                        staffCandidates.forEach { staffName ->
                                                            DropdownMenuItem(
                                                                text = { Text(staffName) },
                                                                onClick = {
                                                                    staffMenuExpanded = false
                                                                    onClearHighlight()
                                                                    onAssignStaff(report, staffName)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    val waText = formatSupervisorWhatsAppMessage(report)
                                                    CivicMediaHelper.shareCivicTextToWhatsApp(context, waText)
                                                },
                                                contentPadding = SmallButtonDefaults.CompactPadding,
                                                modifier = Modifier
                                                    .heightIn(min = SmallButtonDefaults.MinHeight)
                                                    .longPressHelp(lStr(R.string.help_lp_supervisor_wa))
                                                    .testTag("supervisor_whatsapp_button_${report.id}")
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = lStr(R.string.supervisor_share_whatsapp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 2,
                                                    textAlign = TextAlign.Center,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (status == ReportStatus.REPORTED) {
                                                Button(
                                                    onClick = {
                                                        onClearHighlight()
                                                        onUpdateReport(
                                                            report,
                                                            ReportStatus.IN_PROGRESS,
                                                            report.resolutionNote.ifBlank { "Sanitation team dispatched" }
                                                        )
                                                    },
                                                    contentPadding = SmallButtonDefaults.CompactPadding,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = AdminNavyPrimary,
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = SmallButtonDefaults.MinHeight)
                                                        .longPressHelp(lStr(R.string.help_lp_supervisor_progress))
                                                        .testTag("supervisor_progress_button_${report.id}")
                                                ) {
                                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = lStr(R.string.supervisor_mark_in_progress),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 2,
                                                        textAlign = TextAlign.Center,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            if (status != ReportStatus.CLEANED) {
                                                Button(
                                                    onClick = {
                                                        onClearHighlight()
                                                        resolveNote = report.resolutionNote
                                                        resolveTarget = report
                                                    },
                                                    contentPadding = SmallButtonDefaults.CompactPadding,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = AdminEmeraldOps,
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = SmallButtonDefaults.MinHeight)
                                                        .longPressHelp(lStr(R.string.help_lp_supervisor_cleaned))
                                                        .testTag("supervisor_cleaned_button_${report.id}")
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = lStr(R.string.supervisor_mark_cleaned),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 2,
                                                        textAlign = TextAlign.Center,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (previewPhotoModel != null) {
        AlertDialog(
            onDismissRequest = { previewPhotoModel = null },
            text = {
                AsyncImage(
                    model = previewPhotoModel,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 420.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { previewPhotoModel = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(lStr(R.string.action_cancel))
                }
            }
        )
    }

    if (resolveTarget != null) {
        val target = resolveTarget!!
        AlertDialog(
            onDismissRequest = { resolveTarget = null },
            title = { Text(lStr(R.string.admin_resolve_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = resolveNote,
                    onValueChange = { resolveNote = it.take(300) },
                    label = { Text(lStr(R.string.admin_resolve_note_hint)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateReport(
                            target,
                            ReportStatus.CLEANED,
                            resolveNote.ifBlank { "Site cleared and verified by Sanitary Supervisor" }
                        )
                        resolveTarget = null
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminEmeraldOps,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(
                        text = lStr(R.string.supervisor_mark_cleaned),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { resolveTarget = null },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(
                        text = lStr(R.string.action_cancel),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        )
    }
}
