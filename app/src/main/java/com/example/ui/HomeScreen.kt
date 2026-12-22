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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compost
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.location.LocationHelper
import com.example.model.BroadcastPriority
import com.example.model.DispatchReport
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.model.WardBroadcast
import com.example.model.WasteLog
import com.example.model.WasteReport
import com.example.model.WasteStream
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamHazardColor
import com.example.ui.theme.StreamRecyclingColor

@Composable
fun HomeScreen(
    defaultAddress: String,
    isDetectingGps: Boolean,
    reportsState: UiState<List<WasteReport>>,
    dispatchReportsState: UiState<List<DispatchReport>>,
    wasteLogsState: UiState<List<WasteLog>>,
    wardBroadcastsState: UiState<List<WardBroadcast>>,
    onDetectGpsClick: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onReportDumping: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenSellScrap: () -> Unit,
    onOpenCompostGuide: () -> Unit,
    onOpenAskAi: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val broadcasts = (wardBroadcastsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val dispatchReports = (dispatchReportsState as? UiState.Success)?.data.orEmpty()
    val logs = (wasteLogsState as? UiState.Success)?.data.orEmpty()
    val totalEcoPoints = remember(logs) { logs.sumOf { it.ecoPoints } }

    val latestReport = reports.firstOrNull()
    val latestDispatch = remember(latestReport, dispatchReports) {
        latestReport?.let { rep -> dispatchReports.firstOrNull { it.id == rep.id } }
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
            if (broadcasts.isNotEmpty()) {
                item {
                    LiveWardBroadcastCard(broadcast = broadcasts.first())
                }
            }

            item {
                Button(
                    onClick = onReportDumping,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .longPressHelp(lStr(R.string.help_lp_big_report))
                        .testTag("home_big_report_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lStr(R.string.home_big_report_cta),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lStr(R.string.home_big_report_sub),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeActionTile(
                        title = lStr(R.string.home_tile_community),
                        icon = Icons.Rounded.Groups,
                        accentColor = StreamRecyclingColor,
                        helpText = lStr(R.string.help_lp_tab_community),
                        testTag = "home_tile_community",
                        onClick = onOpenCommunity,
                        modifier = Modifier.weight(1f)
                    )
                    HomeActionTile(
                        title = lStr(R.string.home_tile_scrap),
                        icon = Icons.Rounded.Sell,
                        accentColor = StreamEwasteColor,
                        helpText = lStr(R.string.help_lp_tab_scrap),
                        testTag = "home_tile_scrap",
                        onClick = onOpenSellScrap,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                HomeActionTile(
                    title = lStr(R.string.home_tile_compost),
                    icon = Icons.Rounded.Compost,
                    accentColor = StreamCompostColor,
                    helpText = lStr(R.string.help_lp_tab_guide),
                    testTag = "home_tile_compost",
                    onClick = onOpenCompostGuide,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LatestReportStatusCard(
                    latestReport = latestReport,
                    latestDispatch = latestDispatch,
                    onClick = onReportDumping
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .longPressHelp(lStr(R.string.help_lp_leaderboard))
                        .clickable(onClick = onOpenLeaderboard)
                        .testTag("home_leaderboard_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = lStr(R.string.home_leaderboard_chip),
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lStr(R.string.home_leaderboard_chip),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$totalEcoPoints ${lStr(R.string.metric_eco_points)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    helpText: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(MaterialTheme.shapes.large)
            .longPressHelp(helpText)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeLocationCard(
    defaultAddress: String,
    isDetectingGps: Boolean,
    onDetectGpsClick: () -> Unit,
    onEditAddressClick: () -> Unit
) {
    val context = LocalContext.current
    val extractedCoords = remember(defaultAddress) { LocationHelper.extractCoordinates(defaultAddress) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("location_today_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .longPressHelp(lStr(R.string.help_lp_profile))
                    .clickable(onClick = onEditAddressClick)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = lStr(R.string.home_your_location),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = defaultAddress.ifBlank { lStr(R.string.hero_tap_set_address) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (extractedCoords != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = LocationHelper.formatCoords(extractedCoords.first, extractedCoords.second),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    LocationHelper.openInGoogleMaps(
                        context = context,
                        latitude = extractedCoords?.first,
                        longitude = extractedCoords?.second,
                        queryAddress = defaultAddress
                    )
                },
                modifier = Modifier.testTag("home_open_gmaps_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = lStr(R.string.action_open_google_maps),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }

            FilledTonalButton(
                onClick = onDetectGpsClick,
                enabled = !isDetectingGps,
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .longPressHelp(lStr(R.string.help_lp_gps))
                    .testTag("home_gps_button")
            ) {
                if (isDetectingGps) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = lStr(R.string.action_gps_short),
                        modifier = Modifier.size(SmallButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.action_gps_short),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LatestReportStatusCard(
    latestReport: WasteReport?,
    latestDispatch: DispatchReport?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .longPressHelp(lStr(R.string.help_lp_tab_report))
            .clickable(onClick = onClick)
            .testTag("home_latest_report_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = lStr(R.string.home_latest_report_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (latestReport == null) {
                Text(
                    text = lStr(R.string.home_no_reports_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val issue = ReportIssueType.fromRaw(latestReport.issueType)
                val status = ReportStatus.fromRaw(latestDispatch?.status ?: latestReport.status).normalized()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val isTamil = com.example.ui.i18n.LocalAppLanguage.current.code == "ta"
                        Text(
                            text = if (isTamil) issue.titleTa else issue.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = latestReport.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = when (status) {
                            ReportStatus.REPORTED -> MaterialTheme.colorScheme.errorContainer
                            ReportStatus.IN_PROGRESS -> StreamEwasteColor.copy(alpha = 0.16f)
                            else -> StreamCompostColor.copy(alpha = 0.16f)
                        }
                    ) {
                        Text(
                            text = lStr(status.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                ReportPipelineSteps(status = status)
            }
        }
    }
}

@Composable
fun ReportPipelineSteps(status: ReportStatus) {
    val activeColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.surfaceVariant
    val inProgressDone = status == ReportStatus.IN_PROGRESS || status == ReportStatus.CLEANED
    val cleanedDone = status == ReportStatus.CLEANED

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepDot(done = true, activeColor = activeColor, mutedColor = mutedColor)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(if (inProgressDone) activeColor else mutedColor)
            )
            StepDot(done = inProgressDone, activeColor = activeColor, mutedColor = mutedColor)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(if (cleanedDone) activeColor else mutedColor)
            )
            StepDot(done = cleanedDone, activeColor = activeColor, mutedColor = mutedColor)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = lStr(R.string.status_reported),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
            Text(
                text = lStr(R.string.status_in_progress),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (inProgressDone) FontWeight.Bold else FontWeight.Normal,
                color = if (inProgressDone) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = lStr(R.string.status_cleaned),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (cleanedDone) FontWeight.Bold else FontWeight.Normal,
                color = if (cleanedDone) StreamCompostColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepDot(
    done: Boolean,
    activeColor: Color,
    mutedColor: Color
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (done) activeColor else mutedColor),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun LiveWardBroadcastCard(broadcast: WardBroadcast) {
    val isUrgent = BroadcastPriority.fromRaw(broadcast.priority) == BroadcastPriority.URGENT
    val container = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_ward_broadcast_card"),
        shape = MaterialTheme.shapes.large,
        color = container,
        border = BorderStroke(1.dp, content.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isUrgent) Icons.Rounded.WarningAmber else Icons.Rounded.Campaign,
                contentDescription = lStr(R.string.citizen_ward_alert_label),
                tint = content,
                modifier = Modifier.padding(top = 2.dp).size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${lStr(R.string.citizen_ward_alert_label)} • ${broadcast.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = content
                )
                Text(
                    text = broadcast.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = content
                )
                Text(
                    text = broadcast.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun ErrorBannerCard(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp)
        )
    }
}

fun streamVisuals(stream: WasteStream): Pair<Color, ImageVector> = when (stream) {
    WasteStream.COMPOST -> StreamCompostColor to Icons.Rounded.Compost
    WasteStream.RECYCLING -> StreamRecyclingColor to Icons.Rounded.Recycling
    WasteStream.GENERAL -> StreamHazardColor to Icons.Rounded.DeleteOutline
    WasteStream.EWASTE -> StreamEwasteColor to Icons.Rounded.Eco
    WasteStream.CIVIC_REPORT -> StreamHazardColor to Icons.Rounded.ReportProblem
    WasteStream.EXPLORER -> StreamCompostColor to Icons.Rounded.Verified
    WasteStream.SCRAP -> StreamEwasteColor to Icons.Rounded.Sell
    WasteStream.COMMUNITY -> StreamRecyclingColor to Icons.Rounded.Groups
}
