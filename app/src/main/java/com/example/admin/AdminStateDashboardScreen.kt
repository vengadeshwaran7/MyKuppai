package com.example.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CivicStanding
import com.example.model.DispatchReport
import com.example.model.DustbinStatus
import com.example.model.NeighborhoodZone
import com.example.model.PublicDustbin
import com.example.model.ReportStatus
import com.example.model.ScrapBagSize
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.model.WasteLog
import com.example.model.WasteStream
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DashboardRange(val labelRes: Int, val daysBack: Long?) {
    WEEK(R.string.state_dash_range_7d, 7L),
    MONTH(R.string.state_dash_range_30d, 30L),
    ALL(R.string.state_dash_range_all, null)
}

private data class StreamBreakdownItem(
    val labelRes: Int,
    val weightKg: Double,
    val color: Color,
    val icon: ImageVector
)

private data class ZonePerformanceRow(
    val zone: NeighborhoodZone,
    val collectedKg: Double,
    val totalReports: Int,
    val cleanedReports: Int,
    val openReports: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStateDashboardScreen(
    wasteLogsState: UiState<List<WasteLog>>,
    reportsState: UiState<List<DispatchReport>>,
    scrapVerificationsState: UiState<List<ScrapVerificationRequest>>,
    dustbinsState: UiState<List<PublicDustbin>>,
    standingsState: UiState<List<CivicStanding>>,
    userZones: Map<String, String>,
    modifier: Modifier = Modifier,
    dustbinRequestsCount: Int = 0
) {
    val context = LocalContext.current
    var selectedRange by rememberSaveable { mutableStateOf(DashboardRange.MONTH) }

    val nowMs = remember { System.currentTimeMillis() }
    val cutoffMs = remember(selectedRange, nowMs) {
        selectedRange.daysBack?.let { nowMs - it * 24L * 60L * 60L * 1000L }
    }

    val allLogs = (wasteLogsState as? UiState.Success)?.data.orEmpty()
    val allReports = (reportsState as? UiState.Success)?.data.orEmpty()
    val allScrap = (scrapVerificationsState as? UiState.Success)?.data.orEmpty()
    val allDustbins = (dustbinsState as? UiState.Success)?.data.orEmpty()
    val allStandings = (standingsState as? UiState.Success)?.data.orEmpty()

    val logs = remember(allLogs, cutoffMs) {
        if (cutoffMs == null) allLogs
        else allLogs.filter { (it.createdAt?.toDate()?.time ?: nowMs) >= cutoffMs }
    }
    val reports = remember(allReports, cutoffMs) {
        if (cutoffMs == null) allReports
        else allReports.filter { (it.createdAt?.toDate()?.time ?: nowMs) >= cutoffMs }
    }
    val verifiedScrap = remember(allScrap, cutoffMs) {
        allScrap.filter {
            ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.VERIFIED &&
                (cutoffMs == null || (it.updatedAt?.toDate()?.time ?: nowMs) >= cutoffMs)
        }
    }

    val compostKg = remember(logs) {
        logs.filter { WasteStream.fromRaw(it.stream) == WasteStream.COMPOST }.sumOf { it.weightKg }
    }
    val recyclingKg = remember(logs) {
        logs.filter { WasteStream.fromRaw(it.stream) == WasteStream.RECYCLING }.sumOf { it.weightKg }
    }
    val ewasteKg = remember(logs) {
        logs.filter { WasteStream.fromRaw(it.stream) == WasteStream.EWASTE }.sumOf { it.weightKg }
    }
    val generalKg = remember(logs) {
        logs.filter { WasteStream.fromRaw(it.stream) == WasteStream.GENERAL }.sumOf { it.weightKg }
    }
    val scrapLoggedKg = remember(logs) {
        logs.filter { WasteStream.fromRaw(it.stream) == WasteStream.SCRAP }.sumOf { it.weightKg }
    }
    val scrapVerifiedEstimateKg = remember(verifiedScrap, scrapLoggedKg) {
        if (scrapLoggedKg > 0.0) scrapLoggedKg
        else verifiedScrap.sumOf { req ->
            when (ScrapBagSize.fromRaw(req.bagSize)) {
                ScrapBagSize.SMALL -> 3.0
                ScrapBagSize.MEDIUM -> 8.0
                ScrapBagSize.LARGE -> 18.0
            }
        }
    }
    val totalCollectedKg = remember(compostKg, recyclingKg, ewasteKg, generalKg, scrapVerifiedEstimateKg) {
        compostKg + recyclingKg + ewasteKg + generalKg + scrapVerifiedEstimateKg
    }

    val cleanedCount = remember(reports) {
        reports.count { ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED }
    }
    val resolutionPct = remember(reports, cleanedCount) {
        if (reports.isEmpty()) 0 else ((cleanedCount * 100f) / reports.size).toInt().coerceIn(0, 100)
    }

    val overflowingBins = remember(allDustbins) {
        allDustbins.count { DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING }
    }
    val officialBins = remember(allDustbins) { allDustbins.count { it.isOfficial } }
    val totalCitizens = remember(allStandings, userZones) {
        maxOf(allStandings.size, userZones.size)
    }
    val totalEcoPoints = remember(allStandings) { allStandings.sumOf { it.ecoPoints } }

    val streamBreakdown = remember(compostKg, recyclingKg, ewasteKg, generalKg, scrapVerifiedEstimateKg) {
        listOf(
            StreamBreakdownItem(R.string.state_dash_stream_wet, compostKg, Color(0xFF15803D), Icons.Rounded.Eco),
            StreamBreakdownItem(R.string.state_dash_stream_dry, recyclingKg, Color(0xFF0284C7), Icons.Rounded.Recycling),
            StreamBreakdownItem(R.string.state_dash_stream_scrap, scrapVerifiedEstimateKg, Color(0xFF0F766E), Icons.Rounded.Scale),
            StreamBreakdownItem(R.string.state_dash_stream_ewaste, ewasteKg, Color(0xFFD97706), Icons.Rounded.Memory),
            StreamBreakdownItem(R.string.state_dash_stream_general, generalKg, Color(0xFF64748B), Icons.Rounded.DeleteSweep)
        )
    }

    val zoneRows = remember(logs, reports, userZones) {
        val kgByZone = mutableMapOf<String, Double>()
        logs.forEach { log ->
            val zId = userZones[log.userId] ?: NeighborhoodZone.CHENNAI_CENTRAL.id
            kgByZone[zId] = (kgByZone[zId] ?: 0.0) + log.weightKg
        }
        val reportsByZone = reports.groupBy { it.neighborhoodZone }
        NeighborhoodZone.entries.map { zone ->
            val zReports = reportsByZone[zone.id].orEmpty()
            val cleaned = zReports.count { ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED }
            ZonePerformanceRow(
                zone = zone,
                collectedKg = kgByZone[zone.id] ?: 0.0,
                totalReports = zReports.size,
                cleanedReports = cleaned,
                openReports = zReports.size - cleaned
            )
        }.sortedWith(
            compareByDescending<ZonePerformanceRow> { it.collectedKg }
                .thenByDescending { it.totalReports }
        )
    }

    val activeZoneRows = remember(zoneRows) {
        zoneRows.filter { it.collectedKg > 0.0 || it.totalReports > 0 }.ifEmpty { zoneRows.take(5) }
    }
    val topWards = remember(allStandings) {
        allStandings
            .groupBy { it.streetName.trim().ifBlank { "General Ward" } }
            .map { (street, members) -> Triple(street, members.sumOf { it.ecoPoints }, members.size) }
            .sortedByDescending { it.second }
            .take(5)
    }

    val isLoading = wasteLogsState is UiState.Loading && reportsState is UiState.Loading

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Executive Hero Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("state_dashboard_hero_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(AdminNavyPrimary, AdminEmeraldOps))
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalance,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = lStr(R.string.state_dash_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = lStr(R.string.state_dash_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatWeight(totalCollectedKg),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = lStr(R.string.state_dash_total_collected_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        val rangeLabel = lStr(selectedRange.labelRes)
                        val shareSummary = remember(
                            totalCollectedKg, compostKg, recyclingKg, scrapVerifiedEstimateKg,
                            ewasteKg, reports.size, cleanedCount, resolutionPct, rangeLabel,
                            overflowingBins, totalCitizens
                        ) {
                            val dateStamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
                            buildString {
                                appendLine("NammaKuppai — State Waste Collection Report")
                                appendLine("Generated: $dateStamp | Period: $rangeLabel")
                                appendLine("----------------------------")
                                appendLine("Total Waste Collected: ${formatWeight(totalCollectedKg)}")
                                appendLine("• Wet / Compost: ${formatWeight(compostKg)}")
                                appendLine("• Dry / Recycling: ${formatWeight(recyclingKg)}")
                                appendLine("• Verified Scrap: ${formatWeight(scrapVerifiedEstimateKg)}")
                                appendLine("• E-Waste: ${formatWeight(ewasteKg)}")
                                appendLine("Reports Resolved: $cleanedCount / ${reports.size} ($resolutionPct%)")
                                appendLine("Overflowing Bins Alert: $overflowingBins")
                                appendLine("Active Citizens: $totalCitizens")
                            }
                        }

                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "NammaKuppai State Waste Collection Report")
                                    putExtra(Intent.EXTRA_TEXT, shareSummary)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Report"))
                            },
                            contentPadding = SmallButtonDefaults.ContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = AdminNavyPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_state_export))
                                .testTag("state_dashboard_export_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lStr(R.string.state_dash_share_report_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // 2. Time Range Filter Chips
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DashboardRange.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { selectedRange = range },
                        label = { Text(lStr(range.labelRes), maxLines = 1) },
                        modifier = Modifier.testTag("state_dash_range_${range.name}")
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        // 3. Real-Time Dynamic KPI Grid (zero hardcoded numbers)
        item {
            val totalCombinedRequests = reports.size + dustbinRequestsCount
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_total_reports),
                        value = "$totalCombinedRequests",
                        subtitle = lStr(R.string.state_dash_kpi_total_reports_sub, reports.size, dustbinRequestsCount),
                        accent = Color(0xFFD97706),
                        icon = Icons.Rounded.Warning,
                        modifier = Modifier.weight(1f)
                    )
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_active_bins),
                        value = "${allDustbins.size}",
                        subtitle = lStr(R.string.state_dash_kpi_official_bins_sub, officialBins, overflowingBins),
                        accent = Color(0xFF0284C7),
                        icon = Icons.Rounded.DeleteSweep,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_resolution),
                        value = "$cleanedCount",
                        subtitle = "$resolutionPct% • $cleanedCount / ${reports.size}",
                        accent = AdminEmeraldOps,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_citizens),
                        value = "$totalCitizens",
                        subtitle = "$totalEcoPoints pts",
                        accent = AdminNavyPrimary,
                        icon = Icons.Rounded.Groups,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_wet),
                        value = formatWeight(compostKg),
                        subtitle = lStr(R.string.state_dash_kpi_percent, sharePct(compostKg, totalCollectedKg)),
                        accent = Color(0xFF15803D),
                        icon = Icons.Rounded.Eco,
                        modifier = Modifier.weight(1f)
                    )
                    StateKpiTile(
                        title = lStr(R.string.state_dash_kpi_dry_scrap),
                        value = formatWeight(recyclingKg + scrapVerifiedEstimateKg),
                        subtitle = lStr(R.string.state_dash_kpi_percent, sharePct(recyclingKg + scrapVerifiedEstimateKg, totalCollectedKg)),
                        accent = Color(0xFF0F766E),
                        icon = Icons.Rounded.Recycling,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Stream-Wise Waste Collection Breakdown
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lStr(R.string.state_dash_stream_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val maxWeight = streamBreakdown.maxOfOrNull { it.weightKg }?.coerceAtLeast(1.0) ?: 1.0
                    streamBreakdown.forEach { item ->
                        val fraction = (item.weightKg / maxWeight).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(item.icon, contentDescription = null, tint = item.color, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = lStr(item.labelRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "${formatWeight(item.weightKg)} (${sharePct(item.weightKg, totalCollectedKg)}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = item.color
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = item.color,
                                trackColor = item.color.copy(alpha = 0.14f)
                            )
                        }
                    }
                }
            }
        }

        // 5. Infrastructure / Public Bins Status Strip
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (overflowingBins > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = if (overflowingBins > 0) BorderStroke(1.dp, AdminCrimsonUrgent.copy(alpha = 0.45f)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (overflowingBins > 0) Icons.Rounded.Warning else Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = if (overflowingBins > 0) AdminCrimsonUrgent else AdminEmeraldOps,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = lStr(R.string.state_dash_bins_heading),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lStr(R.string.state_dash_bins_summary, allDustbins.size, officialBins, overflowingBins),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 6. Zone-wise Collection Performance
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lStr(R.string.state_dash_zones_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    activeZoneRows.forEachIndexed { idx, row ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lStr(row.zone.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = lStr(R.string.state_dash_zone_reports_fmt, row.cleanedReports, row.totalReports, row.openReports),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = AdminEmeraldOps.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = formatWeight(row.collectedKg),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminEmeraldOps,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Top Active Wards
        if (topWards.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = lStr(R.string.state_dash_top_wards_heading),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        topWards.forEachIndexed { index, (wardName, pts, members) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (index == 0) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (index == 0) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = wardName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = lStr(R.string.state_dash_ward_citizens_fmt, members),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "$pts pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminNavyPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Data Audit Footer
        item {
            Text(
                text = lStr(R.string.state_dash_audit_footer, logs.size, verifiedScrap.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun StateKpiTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatWeight(kg: Double): String {
    return if (kg >= 1000.0) {
        String.format(Locale.US, "%.2f t", kg / 1000.0)
    } else if (kg % 1.0 == 0.0) {
        "${kg.toInt()} kg"
    } else {
        String.format(Locale.US, "%.1f kg", kg)
    }
}

private fun sharePct(part: Double, total: Double): Int {
    if (total <= 0.0) return 0
    return ((part / total) * 100.0).toInt().coerceIn(0, 100)
}
