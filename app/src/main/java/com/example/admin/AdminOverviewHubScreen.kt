package com.example.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.data.local.LocalWorkerProfile
import com.example.data.local.WorkerTaskItem
import com.example.model.AttendanceStatus
import com.example.model.BigBusiness
import com.example.model.CollectorAttendanceRecord
import com.example.model.DispatchReport
import com.example.model.DustbinRequest
import com.example.model.DustbinStatus
import com.example.model.GarbageCollector
import com.example.model.PublicDustbin
import com.example.model.ReportStatus
import com.example.ui.i18n.lStr
import com.google.firebase.auth.FirebaseUser

enum class AdminTab(val testTag: String, @StringRes val labelRes: Int) {
    OVERVIEW("admin_tab_overview", R.string.admin_tab_overview),
    REPORTS("admin_tab_reports", R.string.admin_tab_reports),
    DUSTBINS("admin_tab_dustbins", R.string.admin_tab_dustbins),
    CHATS("admin_tab_chats", R.string.admin_tab_chats),
    REWARDS("admin_tab_rewards", R.string.admin_tab_rewards),
    STATE_KPI("admin_tab_state_kpi", R.string.admin_tab_state_kpi),
    COMMAND("admin_tab_command", R.string.admin_tab_command),
    COLLECTORS("admin_tab_collectors", R.string.admin_tab_collectors),
    BUSINESSES("admin_tab_businesses", R.string.admin_tab_businesses),
    WORKERS("admin_tab_workers", R.string.admin_tab_workers)
}

@Composable
fun AdminOverviewHubScreen(
    user: FirebaseUser?,
    onAuthError: (String) -> Unit,
    reports: List<DispatchReport>,
    highPriorityOpenCount: Int,
    dustbins: List<PublicDustbin>,
    collectors: List<GarbageCollector>,
    attendanceRecords: List<CollectorAttendanceRecord>,
    workers: List<LocalWorkerProfile>,
    workerTasks: List<WorkerTaskItem>,
    chatAttentionCount: Int,
    pendingRedemptionsCount: Int,
    pendingScrapCount: Int,
    dustbinRequests: List<DustbinRequest>,
    bigBusinesses: List<BigBusiness>,
    onSelectTab: (AdminTab) -> Unit,
    onOpenAlertSheet: () -> Unit,
    onOpenFcmSheet: () -> Unit,
    onOpenCommunityModSheet: () -> Unit,
    onOpenScrapSheet: () -> Unit,
    onOpenScheduleSheet: () -> Unit,
    onOpenOfficialsSheet: () -> Unit,
    onOpenSettingsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openReportsCount = reports.count {
        ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED
    }
    val overflowingBinsCount = dustbins.count {
        DustbinStatus.fromRaw(it.status) == DustbinStatus.OVERFLOWING
    }
    val presentOrLateCount = attendanceRecords.count {
        it.status == AttendanceStatus.PRESENT.id || it.status == AttendanceStatus.LATE.id
    }
    val onDutyWorkersCount = workers.count { it.onDuty }
    val pendingDustbinReqCount = dustbinRequests.count {
        it.status.equals("PENDING", ignoreCase = true)
    }
    val totalCorporateCredits = bigBusinesses.sumOf { it.greenCreditsHeld }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .testTag("admin_hub_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Google Sign-In / Cloud Sync & Live Calling Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (user == null) {
                            AdminNavyPrimary.copy(alpha = 0.08f)
                        } else {
                            AdminEmeraldOps.copy(alpha = 0.10f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (user == null) AdminNavyPrimary.copy(alpha = 0.30f) else AdminEmeraldOps.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (user == null) Icons.Rounded.Call else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (user == null) AdminNavyPrimary else AdminEmeraldOps,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (user == null) {
                                        lStr(R.string.admin_signin_banner_title)
                                    } else {
                                        lStr(R.string.drawer_cloud_synced)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (user == null) {
                                        lStr(R.string.admin_signin_banner_desc)
                                    } else {
                                        user.email.orEmpty().ifBlank { user.displayName.orEmpty() }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (user == null) {
                            Box(modifier = Modifier.testTag("admin_hub_google_sign_in_button")) {
                                GoogleSignInButton(
                                    onAuthSuccess = {},
                                    onAuthError = onAuthError,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // 2. Executive Hero + 4-Metric Civic Pulse
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AdminNavyPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = lStr(R.string.admin_hub_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = lStr(R.string.admin_hub_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HubMetricPill(
                                label = lStr(R.string.admin_tab_reports),
                                value = "$openReportsCount",
                                modifier = Modifier.weight(1f)
                            )
                            HubMetricPill(
                                label = lStr(R.string.admin_tab_collectors),
                                value = "$presentOrLateCount/${collectors.size}",
                                modifier = Modifier.weight(1f)
                            )
                            HubMetricPill(
                                label = lStr(R.string.admin_tab_workers),
                                value = "$onDutyWorkersCount/${workers.size}",
                                modifier = Modifier.weight(1f)
                            )
                            HubMetricPill(
                                label = lStr(R.string.biz_kpi_credits_held),
                                value = "$totalCorporateCredits",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Section 1: Field Dispatch & Workforce
            item {
                HubSectionHeader(lStr(R.string.admin_hub_section_dispatch))
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_reports",
                        icon = Icons.Rounded.ReportProblem,
                        accent = if (highPriorityOpenCount > 0) AdminCrimsonUrgent else AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_reports_title),
                        subtitle = lStr(R.string.admin_hub_reports_sub, openReportsCount, highPriorityOpenCount),
                        badgeCount = openReportsCount,
                        onClick = { onSelectTab(AdminTab.REPORTS) }
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_dustbins",
                        icon = Icons.Rounded.DeleteSweep,
                        accent = if (overflowingBinsCount > 0) AdminCrimsonUrgent else AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_dustbins_title),
                        subtitle = lStr(R.string.admin_hub_dustbins_sub, dustbins.size, overflowingBinsCount),
                        badgeCount = overflowingBinsCount,
                        onClick = { onSelectTab(AdminTab.DUSTBINS) }
                    )
                )
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_collectors",
                        icon = Icons.Rounded.Badge,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_collectors_title),
                        subtitle = lStr(R.string.admin_hub_collectors_sub, collectors.size, presentOrLateCount),
                        badgeCount = collectors.count { it.active },
                        onClick = { onSelectTab(AdminTab.COLLECTORS) }
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_workers",
                        icon = Icons.Rounded.Engineering,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_workers_title),
                        subtitle = lStr(R.string.admin_hub_workers_sub, onDutyWorkersCount, workerTasks.size),
                        badgeCount = onDutyWorkersCount,
                        onClick = { onSelectTab(AdminTab.WORKERS) }
                    )
                )
            }

            // 4. Section 2: Voice/Video Calls, Chats & Alerts
            item {
                HubSectionHeader(lStr(R.string.admin_hub_section_comms))
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_chats",
                        icon = Icons.Rounded.Call,
                        accent = AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_chats_title),
                        subtitle = lStr(R.string.admin_hub_chats_sub, chatAttentionCount),
                        badgeCount = chatAttentionCount,
                        onClick = { onSelectTab(AdminTab.CHATS) }
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_broadcast",
                        icon = Icons.Rounded.Campaign,
                        accent = AdminAmberAlert,
                        title = lStr(R.string.admin_hub_broadcast_title),
                        subtitle = lStr(R.string.admin_hub_broadcast_sub),
                        badgeCount = 0,
                        onClick = onOpenAlertSheet
                    )
                )
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_fcm",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = if (highPriorityOpenCount > 0) AdminCrimsonUrgent else AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_fcm_title),
                        subtitle = lStr(R.string.admin_hub_fcm_sub),
                        badgeCount = highPriorityOpenCount,
                        onClick = onOpenFcmSheet
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_community",
                        icon = Icons.Rounded.Forum,
                        accent = AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_community_title),
                        subtitle = lStr(R.string.admin_hub_community_sub),
                        badgeCount = 0,
                        onClick = onOpenCommunityModSheet
                    )
                )
            }

            // 5. Section 3: Analytics, Command & Green Economy
            item {
                HubSectionHeader(lStr(R.string.admin_hub_section_analytics))
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_kpi",
                        icon = Icons.Rounded.Analytics,
                        accent = AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_kpi_title),
                        subtitle = lStr(R.string.admin_hub_kpi_sub),
                        badgeCount = 0,
                        onClick = { onSelectTab(AdminTab.STATE_KPI) }
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_command",
                        icon = Icons.Rounded.Public,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_command_title),
                        subtitle = lStr(R.string.admin_hub_command_sub),
                        badgeCount = pendingDustbinReqCount,
                        onClick = { onSelectTab(AdminTab.COMMAND) }
                    )
                )
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_businesses",
                        icon = Icons.Rounded.Business,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_businesses_title),
                        subtitle = lStr(R.string.admin_hub_businesses_sub, bigBusinesses.size, totalCorporateCredits),
                        badgeCount = bigBusinesses.size,
                        onClick = { onSelectTab(AdminTab.BUSINESSES) }
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_rewards",
                        icon = Icons.Rounded.Redeem,
                        accent = AdminAmberAlert,
                        title = lStr(R.string.admin_hub_rewards_title),
                        subtitle = lStr(R.string.admin_hub_rewards_sub, pendingRedemptionsCount),
                        badgeCount = pendingRedemptionsCount,
                        onClick = { onSelectTab(AdminTab.REWARDS) }
                    )
                )
            }

            // 6. Section 4: Verifications, Schedules & Settings
            item {
                HubSectionHeader(lStr(R.string.admin_hub_section_admin))
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_scrap",
                        icon = Icons.Rounded.VerifiedUser,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_scrap_title),
                        subtitle = lStr(R.string.admin_hub_scrap_sub, pendingScrapCount),
                        badgeCount = pendingScrapCount,
                        onClick = onOpenScrapSheet
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_schedule",
                        icon = Icons.Rounded.Schedule,
                        accent = AdminEmeraldOps,
                        title = lStr(R.string.admin_hub_schedule_title),
                        subtitle = lStr(R.string.admin_hub_schedule_sub),
                        badgeCount = 0,
                        onClick = onOpenScheduleSheet
                    )
                )
            }
            item {
                HubGridRow(
                    left = HubTileData(
                        tag = "admin_hub_tile_officials",
                        icon = Icons.Rounded.AccountBalance,
                        accent = AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_officials_title),
                        subtitle = lStr(R.string.admin_hub_officials_sub),
                        badgeCount = 0,
                        onClick = onOpenOfficialsSheet
                    ),
                    right = HubTileData(
                        tag = "admin_hub_tile_settings",
                        icon = Icons.Rounded.Settings,
                        accent = AdminNavyPrimary,
                        title = lStr(R.string.admin_hub_settings_title),
                        subtitle = lStr(R.string.admin_hub_settings_sub),
                        badgeCount = 0,
                        onClick = onOpenSettingsSheet
                    )
                )
            }
        }
    }
}

private data class HubTileData(
    val tag: String,
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val subtitle: String,
    val badgeCount: Int,
    val onClick: () -> Unit
)

@Composable
private fun HubMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HubSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold,
        color = AdminNavyPrimary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun HubGridRow(left: HubTileData, right: HubTileData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HubActionTile(tile = left, modifier = Modifier.weight(1f))
        HubActionTile(tile = right, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun HubActionTile(tile: HubTileData, modifier: Modifier = Modifier) {
    Card(
        onClick = tile.onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.28f)),
        modifier = modifier
            .heightIn(min = 96.dp)
            .testTag(tile.tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tile.accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = tile.accent,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                if (tile.badgeCount > 0) {
                    Badge(
                        containerColor = tile.accent,
                        contentColor = Color.White
                    ) {
                        Text("${tile.badgeCount}")
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
