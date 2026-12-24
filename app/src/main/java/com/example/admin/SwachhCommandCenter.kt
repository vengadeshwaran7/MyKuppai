package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.SwachhAiEngine
import com.example.model.CivicStanding
import com.example.model.DispatchReport
import com.example.model.DustbinRequest
import com.example.model.DustbinRequestStatus
import com.example.model.DustbinStatus
import com.example.model.GovernanceTier
import com.example.model.HotspotZone
import com.example.model.IndiaLocationCatalog
import com.example.model.NationalDirective
import com.example.model.NeighborhoodZone
import com.example.model.PublicDustbin
import com.example.model.ReportStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 6-Tier Hierarchical Swachh Bharat Command Center:
 * Citizen -> SafaiMitra/Driver -> Ward Inspector -> Collector/DM -> Chief Minister -> PM/PMO War Room.
 * All KPIs and briefs compute strictly from live Firestore collections.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwachhCommandCenterScreen(
    reports: List<DispatchReport>,
    dustbins: List<PublicDustbin>,
    standings: List<CivicStanding>,
    dustbinRequests: List<DustbinRequest>,
    directives: List<NationalDirective>,
    hotspots: List<HotspotZone>,
    currentZone: NeighborhoodZone,
    onUpdateDustbinRequestStatus: (String, DustbinRequestStatus, String) -> Unit,
    onBroadcastVanLocation: (lat: Double, lon: Double, active: Boolean, isDemo: Boolean, ppeVerified: Boolean, vehicleLabel: String) -> Unit,
    onPublishDirective: (tier: GovernanceTier, type: String, targetState: String, title: String, message: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var selectedTier by rememberSaveable { mutableStateOf(GovernanceTier.PRIME_MINISTER) }
    var selectedState by rememberSaveable { mutableStateOf(IndiaLocationCatalog.states.first()) }
    var aiBriefBullets by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingBrief by remember { mutableStateOf(false) }

    // SafaiMitra / Driver Shift Broadcast state
    var isShiftActive by rememberSaveable { mutableStateOf(false) }
    var useDemoRoute by rememberSaveable { mutableStateOf(false) }
    var ppeVerified by rememberSaveable { mutableStateOf(true) }
    var vehicleLabel by rememberSaveable { mutableStateOf("TN-01-SWM-104") }
    var demoStep by remember { mutableIntStateOf(0) }

    // Directive / Mann Ki Baat composer
    var directiveTitle by rememberSaveable { mutableStateOf("") }
    var directiveMessage by rememberSaveable { mutableStateOf("") }
    var directiveType by rememberSaveable { mutableStateOf("DIRECTIVE") }

    // Demo route fallback loop when driver activates Demo Route explicitly
    LaunchedEffect(isShiftActive, useDemoRoute) {
        if (!isShiftActive || !useDemoRoute) return@LaunchedEffect
        val baseLat = 13.0418
        val baseLon = 80.2341
        while (isShiftActive && useDemoRoute) {
            val offsetLat = kotlin.math.sin(demoStep * 0.4) * 0.004
            val offsetLon = kotlin.math.cos(demoStep * 0.4) * 0.004
            onBroadcastVanLocation(
                baseLat + offsetLat,
                baseLon + offsetLon,
                true,
                true,
                ppeVerified,
                vehicleLabel
            )
            demoStep += 1
            delay(5000L)
        }
    }

    val resolvedCount = remember(reports) {
        reports.count { ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED }
    }
    val overflowingBins = remember(dustbins) {
        dustbins.count { DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING }
    }
    val resolutionPct = remember(reports, resolvedCount) {
        if (reports.isEmpty()) 0 else ((resolvedCount * 100f) / reports.size).toInt()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 6-Tier Role Switcher Bar
        item(key = "tier_switcher") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = lStr(R.string.command_role_switcher_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GovernanceTier.entries.forEach { tier ->
                        val title = when (language) {
                            AppLanguage.TAMIL -> tier.shortTitleTa
                            AppLanguage.HINDI -> tier.shortTitleHi
                            else -> tier.shortTitleEn
                        }
                        FilterChip(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            label = { Text("${tier.levelNumber}. $title", maxLines = 1) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("command_tier_${tier.id.lowercase()}")
                        )
                    }
                }
            }
        }

        // Executive War Room Hero Banner
        item(key = "hero") {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(AdminNavyPrimary, AdminEmeraldOps))
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when (language) {
                                AppLanguage.TAMIL -> selectedTier.shortTitleTa
                                AppLanguage.HINDI -> selectedTier.shortTitleHi
                                else -> selectedTier.shortTitleEn
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = lStr(R.string.command_live_metrics_sub, reports.size + dustbinRequests.size, dustbins.size, resolutionPct),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // SafaiMitra / Driver Shift Broadcast Console
        if (selectedTier == GovernanceTier.SAFAI_MITRA) {
            item(key = "driver_console") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AdminEmeraldOps.copy(alpha = 0.5f)),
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
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = AdminEmeraldOps)
                            Text(
                                text = lStr(R.string.command_driver_shift_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = vehicleLabel,
                            onValueChange = { vehicleLabel = it.take(40) },
                            label = { Text(lStr(R.string.command_vehicle_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lStr(R.string.command_ppe_check_label), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = ppeVerified, onCheckedChange = { ppeVerified = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lStr(R.string.command_demo_route_label), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = useDemoRoute, onCheckedChange = { useDemoRoute = it })
                        }
                        Button(
                            onClick = {
                                val next = !isShiftActive
                                isShiftActive = next
                                onBroadcastVanLocation(
                                    13.0418,
                                    80.2341,
                                    next,
                                    useDemoRoute,
                                    ppeVerified,
                                    vehicleLabel
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isShiftActive) AdminCrimsonUrgent else AdminEmeraldOps
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("driver_shift_toggle_btn")
                        ) {
                            Text(
                                text = if (isShiftActive) lStr(R.string.command_stop_shift_btn)
                                else lStr(R.string.command_start_shift_btn),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Field Crew Lite Mode: Daily Route Bin Checklist (large 52dp+ buttons, persisted per day)
                val crewContext = androidx.compose.ui.platform.LocalContext.current
                val crewPrefs = remember { crewContext.getSharedPreferences("nammakuppai_crew_lite", android.content.Context.MODE_PRIVATE) }
                val todayKey = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) }
                val prefKey = "checked_bins_$todayKey"
                var checkedBins by remember(todayKey) {
                    mutableStateOf(crewPrefs.getStringSet(prefKey, emptySet())?.toSet().orEmpty())
                }
                if (dustbins.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, AdminNavyPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lStr(R.string.crew_lite_checklist_title, checkedBins.size, dustbins.take(8).size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            dustbins.take(8).forEach { bin ->
                                val isDone = bin.id in checkedBins
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDone) AdminEmeraldOps.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, if (isDone) AdminEmeraldOps else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .clickable {
                                            val next = if (isDone) checkedBins - bin.id else checkedBins + bin.id
                                            checkedBins = next
                                            crewPrefs.edit().putStringSet(prefKey, next).apply()
                                        }
                                        .testTag("crew_bin_check_${bin.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = if (isDone) AdminEmeraldOps else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = bin.areaLabel.ifBlank { bin.binType },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            if (bin.note.isNotBlank()) {
                                                Text(
                                                    text = bin.note,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // State / District Selector for CM / PM / DM Tiers
        if (selectedTier.levelNumber >= 4) {
            item(key = "state_selector") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = lStr(R.string.command_state_scope_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IndiaLocationCatalog.states.forEach { stateName ->
                            FilterChip(
                                selected = selectedState == stateName,
                                onClick = { selectedState = stateName },
                                label = { Text(stateName, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // AI Executive Brief Card (3 bullets)
        if (selectedTier.levelNumber >= 3) {
            item(key = "ai_brief") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = lStr(R.string.command_ai_brief_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    isLoadingBrief = true
                                    scope.launch {
                                        aiBriefBullets = SwachhAiEngine.generateExecutiveBrief(
                                            scopeTitle = "${selectedTier.shortTitleEn} — $selectedState",
                                            totalReports = reports.size,
                                            resolvedReports = resolvedCount,
                                            activeDustbins = dustbins.size,
                                            overflowingBins = overflowingBins,
                                            hotspotCount = hotspots.size,
                                            languageCode = language.code
                                        )
                                        isLoadingBrief = false
                                    }
                                },
                                enabled = !isLoadingBrief,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("command_generate_ai_brief_btn")
                            ) {
                                if (isLoadingBrief) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(lStr(R.string.command_generate_btn))
                                }
                            }
                        }
                        if (aiBriefBullets.isEmpty()) {
                            Text(
                                text = lStr(R.string.command_ai_brief_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            aiBriefBullets.forEach { bullet ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AdminEmeraldOps, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                    Text(bullet, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Repeat Hotspot Danger Zones (3+ complaints within ~250m)
        if (hotspots.isNotEmpty()) {
            item(key = "hotspots_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, AdminCrimsonUrgent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = AdminCrimsonUrgent)
                            Text(
                                text = lStr(R.string.command_hotspots_title, hotspots.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        hotspots.take(4).forEach { zone ->
                            Text(
                                text = "• ${zone.areaLabel} (${zone.complaintCount} reports) — ${zone.recommendation}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Dustbin Placement Requests Approval Queue (Ward Inspector / DM / Higher)
        if (selectedTier.levelNumber >= 3 && dustbinRequests.isNotEmpty()) {
            item(key = "dustbin_requests_header") {
                Text(
                    text = lStr(R.string.command_dustbin_requests_title, dustbinRequests.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(dustbinRequests.take(10), key = { "admin_req_${it.id}" }) { req ->
                val status = DustbinRequestStatus.fromRaw(req.status)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = req.streetOrWard,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = status.id,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminNavyPrimary
                            )
                        }
                        Text(
                            text = "${req.userName} • ${req.binType} • ${req.reason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onUpdateDustbinRequestStatus(req.id, DustbinRequestStatus.APPROVED, "Approved by ward officer") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Approve") }
                            Button(
                                onClick = { onUpdateDustbinRequestStatus(req.id, DustbinRequestStatus.INSTALLED, "Installed") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Installed") }
                        }
                    }
                }
            }
        }

        // Mann Ki Baat / National Directive Composer (CM & PMO)
        if (selectedTier.levelNumber >= 5) {
            item(key = "directive_composer") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AdminNavyPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = AdminNavyPrimary)
                            Text(
                                text = lStr(R.string.command_broadcast_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = directiveType == "DIRECTIVE",
                                onClick = { directiveType = "DIRECTIVE" },
                                label = { Text(lStr(R.string.command_type_directive)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = directiveType == "APPRECIATION",
                                onClick = { directiveType = "APPRECIATION" },
                                label = { Text(lStr(R.string.command_type_appreciation)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        OutlinedTextField(
                            value = directiveTitle,
                            onValueChange = { directiveTitle = it.take(100) },
                            label = { Text(lStr(R.string.command_broadcast_subject_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = directiveMessage,
                            onValueChange = { directiveMessage = it.take(360) },
                            label = { Text(lStr(R.string.command_broadcast_body_hint)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (directiveTitle.isNotBlank() && directiveMessage.isNotBlank()) {
                                    onPublishDirective(
                                        selectedTier,
                                        directiveType,
                                        selectedState,
                                        directiveTitle.trim(),
                                        directiveMessage.trim()
                                    )
                                    directiveTitle = ""
                                    directiveMessage = ""
                                }
                            },
                            enabled = directiveTitle.trim().length >= 2 && directiveMessage.trim().length >= 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("command_publish_directive_btn")
                        ) {
                            Text(lStr(R.string.command_broadcast_send_btn), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Published Directives Feed
        if (directives.isNotEmpty()) {
            item(key = "directives_list_header") {
                Text(
                    text = lStr(R.string.command_recent_directives_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(directives.take(5), key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(item.message, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${item.authorTier} • ${item.targetState}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
