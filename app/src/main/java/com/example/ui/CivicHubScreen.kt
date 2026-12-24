package com.example.ui

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.media.CivicMediaHelper
import com.example.model.CivicSenseVideo
import com.example.model.CivicSenseVideoCatalog
import com.example.model.CivicStanding
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.model.UserProfile
import com.example.model.WasteLog
import com.example.model.WasteReport
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamRecyclingColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private enum class LeaderboardScope {
    STREET_WARD,
    TOP_CITIZENS
}

private data class LiveStreetGroup(
    val streetName: String,
    val totalPoints: Long,
    val activeHouseholds: Int,
    val members: List<CivicStanding>,
    val containsCurrentUser: Boolean
)

private data class EcoBadgeSpec(
    val tag: String,
    val titleEn: String,
    val titleTa: String,
    val progressLabel: String,
    val progressFraction: Float,
    val unlocked: Boolean,
    val goldAccent: Boolean,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicHubScreen(
    currentUserId: String,
    profile: UserProfile?,
    defaultAddress: String,
    scrapRequestsCount: Int = 0,
    reportsState: UiState<List<WasteReport>>,
    wasteLogsState: UiState<List<WasteLog>>,
    leaderboardState: UiState<List<CivicStanding>>,
    onCheckInStreak: () -> Unit,
    onOpenReportTab: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onOpenGreenCertificate: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val logs = (wasteLogsState as? UiState.Success)?.data.orEmpty()

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val totalEcoPoints = remember(logs) { logs.sumOf { it.ecoPoints } }
    val streakDays = profile?.cleanStreakDays ?: 0L
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val checkedInToday = profile?.lastStreakDate == todayIso

    val cleanedReports = remember(reports) {
        reports.filter { ReportStatus.fromRaw(it.status).normalized() == ReportStatus.CLEANED }
    }

    val unsetStreetLabel = lStr(R.string.civic_unset_street)
    val userStreetName = remember(defaultAddress, unsetStreetLabel) {
        defaultAddress.trim().ifBlank { unsetStreetLabel }
    }
    val userDisplayName = remember(profile) {
        profile?.displayName?.takeIf { it.isNotBlank() } ?: "NammaKuppai Citizen"
    }

    // Build real live Firestore rankings (guaranteed to include signed-in user immediately)
    val liveCitizens = remember(
        leaderboardState,
        currentUserId,
        userDisplayName,
        userStreetName,
        totalEcoPoints,
        streakDays,
        scrapRequestsCount,
        reports,
        cleanedReports
    ) {
        val remote = (leaderboardState as? UiState.Success)?.data.orEmpty()
        val myCurrentStanding = CivicStanding(
            id = currentUserId,
            userId = currentUserId,
            displayName = userDisplayName,
            streetName = userStreetName,
            ecoPoints = totalEcoPoints,
            cleanStreakDays = streakDays,
            pickupsCompleted = scrapRequestsCount.toLong(),
            reportsCount = reports.size.toLong(),
            cleanedSpotsCount = cleanedReports.size.toLong()
        )
        val merged = remote.filter { it.userId != currentUserId } + myCurrentStanding
        merged.sortedWith(
            compareByDescending<CivicStanding> { it.ecoPoints }
                .thenByDescending { it.cleanedSpotsCount }
                .thenByDescending { it.cleanStreakDays }
        )
    }

    val liveStreets = remember(liveCitizens, currentUserId, unsetStreetLabel) {
        liveCitizens
            .groupBy { it.streetName.trim().ifBlank { unsetStreetLabel } }
            .map { (street, members) ->
                val sortedMembers = members.sortedByDescending { it.ecoPoints }
                LiveStreetGroup(
                    streetName = street,
                    totalPoints = sortedMembers.sumOf { it.ecoPoints },
                    activeHouseholds = sortedMembers.size,
                    members = sortedMembers,
                    containsCurrentUser = sortedMembers.any { it.userId == currentUserId }
                )
            }
            .sortedByDescending { it.totalPoints }
    }

    val myCitizenRank = remember(liveCitizens, currentUserId) {
        liveCitizens.indexOfFirst { it.userId == currentUserId }.let { if (it >= 0) it + 1 else 1 }
    }
    val myStreetRank = remember(liveStreets) {
        liveStreets.indexOfFirst { it.containsCurrentUser }.let { if (it >= 0) it + 1 else 1 }
    }
    val topStreetPoints = remember(liveStreets) {
        liveStreets.maxOfOrNull { it.totalPoints }?.coerceAtLeast(1L) ?: 1L
    }
    val topCitizenPoints = remember(liveCitizens) {
        liveCitizens.maxOfOrNull { it.ecoPoints }?.coerceAtLeast(1L) ?: 1L
    }

    var selectedScope by rememberSaveable { mutableStateOf(LeaderboardScope.STREET_WARD) }
    var selectedCitizenDetail by remember { mutableStateOf<CivicStanding?>(null) }
    var selectedStreetDetail by remember { mutableStateOf<LiveStreetGroup?>(null) }
    var activeVideo by remember { mutableStateOf<CivicSenseVideo?>(null) }

    val ecoBadges = remember(totalEcoPoints, reports.size) {
        listOf(
            EcoBadgeSpec(
                tag = "badge_green_starter",
                titleEn = "Green Starter",
                titleTa = "பசுமைத் தொடக்கம்",
                progressLabel = "${totalEcoPoints.coerceAtMost(50L)}/50 pts",
                progressFraction = (totalEcoPoints / 50f).coerceIn(0f, 1f),
                unlocked = totalEcoPoints >= 50L,
                goldAccent = false,
                icon = Icons.Rounded.AutoAwesome
            ),
            EcoBadgeSpec(
                tag = "badge_spot_reporter",
                titleEn = "Spot Reporter",
                titleTa = "புகார் நாயகன்",
                progressLabel = "${reports.size.coerceAtMost(1)}/1 reports",
                progressFraction = if (reports.isNotEmpty()) 1f else 0f,
                unlocked = reports.isNotEmpty(),
                goldAccent = false,
                icon = Icons.Rounded.ReportProblem
            ),
            EcoBadgeSpec(
                tag = "badge_segregation_pro",
                titleEn = "Segregation Pro",
                titleTa = "பிரித்தெடுக்கும் வல்லுநர்",
                progressLabel = "${totalEcoPoints.coerceAtMost(200L)}/200 pts",
                progressFraction = (totalEcoPoints / 200f).coerceIn(0f, 1f),
                unlocked = totalEcoPoints >= 200L,
                goldAccent = true,
                icon = Icons.Rounded.Eco
            ),
            EcoBadgeSpec(
                tag = "badge_zero_burn",
                titleEn = "Zero-Burn Champion",
                titleTa = "புகை இல்லா சாம்பியன்",
                progressLabel = "${totalEcoPoints.coerceAtMost(500L)}/500 pts",
                progressFraction = (totalEcoPoints / 500f).coerceIn(0f, 1f),
                unlocked = totalEcoPoints >= 500L,
                goldAccent = true,
                icon = Icons.Rounded.Shield
            )
        )
    }

    val goldColor = StreamEwasteColor

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (onBack != null) {
                item {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("civic_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_back),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lStr(R.string.action_back))
                    }
                }
            }

            // 1. Hero Civic Standing & Daily Clean Check-In Banner
            item {
                CivicHeroCard(
                    userDisplayName = userDisplayName,
                    userStreetName = userStreetName,
                    totalEcoPoints = totalEcoPoints,
                    myCitizenRank = myCitizenRank,
                    totalCitizens = liveCitizens.size,
                    streakDays = streakDays,
                    checkedInToday = checkedInToday,
                    onCheckInStreak = onCheckInStreak,
                    onOpenGreenCertificate = onOpenGreenCertificate
                )
            }

            // 1b. Monthly Ward Cleanliness Report Card
            item {
                MonthlyWardCleanlinessCard(
                    wardLabel = userStreetName,
                    reports = reports
                )
            }

            // 2. Bilingual Cleanliness Leaderboard Section + Scope Pill Toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = lStr(R.string.leaderboard_badges_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${lStr(R.string.leaderboard_badges_subtitle)} • ${lStr(R.string.civic_detail_tap_hint)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().testTag("leaderboard_scope_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LeaderboardScopePill(
                                selected = selectedScope == LeaderboardScope.STREET_WARD,
                                titleEn = lStr(R.string.scope_my_street_en),
                                titleTa = lStr(R.string.scope_my_street_ta),
                                onClick = { selectedScope = LeaderboardScope.STREET_WARD },
                                modifier = Modifier.weight(1f).testTag("toggle_my_street_pill")
                            )
                            LeaderboardScopePill(
                                selected = selectedScope == LeaderboardScope.TOP_CITIZENS,
                                titleEn = lStr(R.string.scope_top_citizens_en),
                                titleTa = lStr(R.string.scope_top_citizens_ta),
                                onClick = { selectedScope = LeaderboardScope.TOP_CITIZENS },
                                modifier = Modifier.weight(1f).testTag("toggle_top_citizens_pill")
                            )
                        }
                    }
                }
            }

            // 3. Live Interactive Leaderboard Card (Real Firestore Data, Clickable Rows!)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("street_leaderboard_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (leaderboardState is UiState.Loading && liveCitizens.size <= 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Syncing live rankings…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (selectedScope == LeaderboardScope.STREET_WARD) {
                            val myStreetGroup = liveStreets.firstOrNull { it.containsCurrentUser }
                            if (myStreetGroup != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { selectedStreetDetail = myStreetGroup }
                                        .testTag("pinned_user_street_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lStr(R.string.pinned_your_street_label, myStreetRank),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = myStreetGroup.streetName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${myStreetGroup.totalPoints} pts",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            liveStreets.forEachIndexed { index, streetGroup ->
                                val rank = index + 1
                                LiveStreetRow(
                                    rank = rank,
                                    group = streetGroup,
                                    topPoints = topStreetPoints,
                                    goldColor = goldColor,
                                    onClick = { selectedStreetDetail = streetGroup }
                                )
                            }
                        } else {
                            liveCitizens.forEachIndexed { index, citizen ->
                                val rank = index + 1
                                LiveCitizenRow(
                                    rank = rank,
                                    standing = citizen,
                                    isCurrentUser = citizen.userId == currentUserId,
                                    topPoints = topCitizenPoints,
                                    goldColor = goldColor,
                                    onClick = { selectedCitizenDetail = citizen }
                                )
                            }
                        }

                        if (liveCitizens.size <= 1) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lStr(R.string.civic_empty_neighbors_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val msg = appRes.getString(
                                    R.string.whatsapp_share_rank_msg,
                                    userStreetName,
                                    myStreetRank,
                                    totalEcoPoints
                                )
                                CivicMediaHelper.shareCivicTextToWhatsApp(context, msg)
                            },
                            contentPadding = SmallButtonDefaults.ContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StreamCompostColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .longPressHelp(lStr(R.string.help_lp_share_whatsapp))
                                .testTag("share_rank_whatsapp_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lStr(R.string.action_share_rank_whatsapp),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 4. Embedded Civic Sense Awareness Videos Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = lStr(R.string.civic_videos_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = lStr(R.string.civic_videos_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(CivicSenseVideoCatalog.videos, key = { it.id }) { video ->
                            CivicVideoPreviewCard(
                                video = video,
                                onPlay = { activeVideo = video }
                            )
                        }
                    }
                }
            }

            // 5. My Eco-Points Badges 2x2 Grid
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("eco_badges_grid_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = lStr(R.string.badges_grid_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lStr(R.string.badges_grid_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ecoBadges.chunked(2).forEach { rowBadges ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowBadges.forEach { badge ->
                                    EcoBadgeTile(
                                        badge = badge,
                                        goldColor = goldColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Spot Fix Before & After Proof
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = lStr(R.string.spot_fix_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = lStr(R.string.spot_fix_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (cleanedReports.isEmpty()) {
                        FilledTonalButton(
                            onClick = onOpenReportTab,
                            contentPadding = SmallButtonDefaults.ContentPadding,
                            modifier = Modifier.longPressHelp(lStr(R.string.help_lp_big_report))
                        ) {
                            Text(
                                text = lStr(R.string.nav_report_dumping),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (cleanedReports.isNotEmpty()) {
                items(cleanedReports, key = { it.id }) { spot ->
                    SpotFixProofCard(
                        report = spot,
                        onShareWhatsApp = {
                            val msg = appRes.getString(R.string.whatsapp_share_spotfix_msg, spot.location)
                            CivicMediaHelper.shareCivicTextToWhatsApp(context, msg)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Interactive Citizen Detail Sheet
    if (selectedCitizenDetail != null) {
        val citizen = selectedCitizenDetail!!
        ModalBottomSheet(
            onDismissRequest = { selectedCitizenDetail = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CitizenDetailSheetContent(
                standing = citizen,
                isCurrentUser = citizen.userId == currentUserId,
                onDismiss = { selectedCitizenDetail = null }
            )
        }
    }

    // Interactive Street Detail Sheet
    if (selectedStreetDetail != null) {
        val street = selectedStreetDetail!!
        ModalBottomSheet(
            onDismissRequest = { selectedStreetDetail = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            StreetDetailSheetContent(
                group = street,
                currentUserId = currentUserId,
                onShareInvite = {
                    val msg = appRes.getString(
                        R.string.whatsapp_share_rank_msg,
                        street.streetName,
                        liveStreets.indexOf(street).let { if (it >= 0) it + 1 else 1 },
                        street.totalPoints
                    )
                    CivicMediaHelper.shareCivicTextToWhatsApp(context, msg)
                }
            )
        }
    }

    // Interactive Embedded Civic Sense Video Player
    if (activeVideo != null) {
        CivicSenseVideoPlayerDialog(
            video = activeVideo!!,
            onDismiss = { activeVideo = null },
            onWatchYouTube = { query ->
                CivicMediaHelper.openYouTubeSearch(context, query)
            }
        )
    }
}

@Composable
private fun CivicHeroCard(
    userDisplayName: String,
    userStreetName: String,
    totalEcoPoints: Long,
    myCitizenRank: Int,
    totalCitizens: Int,
    streakDays: Long,
    checkedInToday: Boolean,
    onCheckInStreak: () -> Unit,
    onOpenGreenCertificate: (() -> Unit)? = null
) {
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0D3B2E),
            Color(0xFF114232)
        )
    )
    Card(
        modifier = Modifier.fillMaxWidth().testTag("civic_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.5.dp, Color(0xFF2D6A56)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = lStr(R.string.civic_hero_rank_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "#$myCitizenRank / $totalCitizens • $userDisplayName",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userStreetName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$totalEcoPoints",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = lStr(R.string.metric_eco_points),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color(0xFFFDE68A),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = lStr(R.string.streak_days_progress, streakDays.coerceAtMost(30L)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }

            LinearProgressIndicator(
                progress = { (streakDays.coerceIn(0L, 30L) / 30f).coerceAtLeast(0.03f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                color = Color(0xFFFDE68A),
                trackColor = Color.White.copy(alpha = 0.22f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckInStreak,
                    enabled = !checkedInToday,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0D3B2E),
                        disabledContainerColor = Color.White.copy(alpha = 0.25f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("streak_checkin_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lStr(if (checkedInToday) R.string.streak_done_today else R.string.streak_action_checkin),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                if (onOpenGreenCertificate != null) {
                    OutlinedButton(
                        onClick = onOpenGreenCertificate,
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_download_green_cert_btn")
                    ) {
                        Text(
                            text = lStr(R.string.download_green_cert_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardScopePill(
    selected: Boolean,
    titleEn: String,
    titleTa: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTamil = LocalAppLanguage.current.code == "ta"
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isTamil) titleTa else titleEn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveStreetRow(
    rank: Int,
    group: LiveStreetGroup,
    topPoints: Long,
    goldColor: Color,
    onClick: () -> Unit
) {
    val barColor = when {
        rank == 1 -> goldColor
        group.containsCurrentUser -> MaterialTheme.colorScheme.primary
        else -> StreamRecyclingColor
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = when {
            group.containsCurrentUser -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
            rank == 1 -> goldColor.copy(alpha = 0.09f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        border = when {
            group.containsCurrentUser -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
            rank == 1 -> BorderStroke(1.2.dp, goldColor.copy(alpha = 0.6f))
            else -> null
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("street_rank_row_$rank")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (rank == 1) goldColor else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (rank == 1) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            text = group.streetName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = lStr(R.string.active_households_count, group.activeHouseholds),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${group.totalPoints} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (rank == 1) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = goldColor.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = goldColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lStr(R.string.cleanest_street_badge_bilingual),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = goldColor
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (group.totalPoints.toFloat() / topPoints.toFloat()).coerceIn(0.06f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
private fun LiveCitizenRow(
    rank: Int,
    standing: CivicStanding,
    isCurrentUser: Boolean,
    topPoints: Long,
    goldColor: Color,
    onClick: () -> Unit
) {
    val barColor = if (rank == 1) goldColor else MaterialTheme.colorScheme.primary
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrentUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        border = if (isCurrentUser) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("citizen_rank_row_$rank")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (rank == 1) goldColor else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (rank == 1) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isCurrentUser) "${standing.displayName} (You)" else standing.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = standing.streetName.ifBlank { lStr(R.string.civic_unset_street) },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${standing.ecoPoints} pts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (standing.ecoPoints.toFloat() / topPoints.toFloat()).coerceIn(0.06f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}

@Composable
private fun CitizenDetailSheetContent(
    standing: CivicStanding,
    isCurrentUser: Boolean,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = lStr(R.string.civic_sheet_citizen_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (isCurrentUser) "${standing.displayName} (You)" else standing.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = standing.streetName.ifBlank { lStr(R.string.civic_unset_street) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ImpactMetricTile(
                label = lStr(R.string.metric_eco_points),
                value = "${standing.ecoPoints}",
                modifier = Modifier.weight(1f)
            )
            ImpactMetricTile(
                label = lStr(R.string.civic_stat_streak),
                value = "${standing.cleanStreakDays}d",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ImpactMetricTile(
                label = lStr(R.string.civic_stat_pickups),
                value = "${standing.pickupsCompleted}",
                modifier = Modifier.weight(1f)
            )
            ImpactMetricTile(
                label = lStr(R.string.civic_stat_reports),
                value = "${standing.reportsCount}",
                modifier = Modifier.weight(1f)
            )
            ImpactMetricTile(
                label = lStr(R.string.civic_stat_spotfixes),
                value = "${standing.cleanedSpotsCount}",
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedButton(
            onClick = onDismiss,
            contentPadding = SmallButtonDefaults.ContentPadding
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
}

@Composable
private fun StreetDetailSheetContent(
    group: LiveStreetGroup,
    currentUserId: String,
    onShareInvite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = lStr(R.string.civic_sheet_street_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${group.streetName} • ${group.totalPoints} Eco Pts (${group.activeHouseholds} households)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        HorizontalDivider()

        group.members.forEachIndexed { idx, member ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${idx + 1} ${if (member.userId == currentUserId) "${member.displayName} (You)" else member.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (member.userId == currentUserId) FontWeight.Bold else FontWeight.Normal
                )
                Text(
                    text = "${member.ecoPoints} pts",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Button(
            onClick = onShareInvite,
            contentPadding = SmallButtonDefaults.ContentPadding
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = lStr(R.string.action_share_rank_whatsapp),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ImpactMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CivicVideoPreviewCard(
    video: CivicSenseVideo,
    onPlay: () -> Unit
) {
    val firstAccent = Color(video.scenes.first().accentHex)
    Card(
        modifier = Modifier
            .width(248.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onPlay)
            .testTag("civic_video_card_${video.id}"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                firstAccent.copy(alpha = 0.9f),
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.35f),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = video.topicBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = video.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.PlayCircleFilled,
                    contentDescription = lStr(R.string.civic_video_watch),
                    tint = Color.White,
                    modifier = Modifier.size(46.dp).align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val isTamil = LocalAppLanguage.current.code == "ta"
                Text(
                    text = if (isTamil) video.titleTa else video.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CivicSenseVideoPlayerDialog(
    video: CivicSenseVideo,
    onDismiss: () -> Unit,
    onWatchYouTube: (String) -> Unit
) {
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    var sceneIndex by remember(video.id) { mutableIntStateOf(0) }
    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var voiceEnabled by remember(video.id) { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val currentScene = video.scenes[sceneIndex.coerceIn(0, video.scenes.lastIndex)]

    LaunchedEffect(sceneIndex, isPlaying, voiceEnabled, ttsReady) {
        if (voiceEnabled && ttsReady && isPlaying) {
            val useTamil = appLanguage.code == "ta"
            val locale = if (useTamil) Locale.forLanguageTag("ta-IN") else Locale.forLanguageTag("en-IN")
            tts.language = locale
            val spokenText = if (useTamil) currentScene.captionTa else currentScene.captionEn
            tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "${video.id}_$sceneIndex")
        } else {
            tts.stop()
        }
    }

    LaunchedEffect(sceneIndex, isPlaying, video.id) {
        if (isPlaying) {
            delay(5500L)
            sceneIndex = if (sceneIndex < video.scenes.lastIndex) sceneIndex + 1 else 0
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "video_motion")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("civic_video_player_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                // Animated Video Frame Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color(currentScene.accentHex))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.14f),
                            radius = (size.minDimension * 0.34f) * pulseRadius,
                            center = Offset(size.width * 0.5f, size.height * 0.45f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.1f),
                            radius = (size.minDimension * 0.52f) * pulseRadius,
                            center = Offset(size.width * 0.5f, size.height * 0.45f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = lStr(R.string.civic_video_scene_counter, sceneIndex + 1, video.scenes.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.35f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel), tint = Color.White)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = video.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (sceneIndex + 1).toFloat() / video.scenes.size.toFloat() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(5.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                }

                // Bilingual Subtitles + Playback Controls
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = currentScene.captionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentScene.captionTa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { isPlaying = !isPlaying },
                                contentPadding = SmallButtonDefaults.ContentPadding
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = lStr(R.string.toast_action_play_pause_video),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    sceneIndex = if (sceneIndex < video.scenes.lastIndex) sceneIndex + 1 else 0
                                },
                                contentPadding = SmallButtonDefaults.ContentPadding
                            ) {
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    contentDescription = lStr(R.string.toast_action_next_video),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { voiceEnabled = !voiceEnabled },
                            contentPadding = SmallButtonDefaults.ContentPadding
                        ) {
                            Icon(
                                imageVector = if (voiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lStr(if (voiceEnabled) R.string.civic_video_voice_on else R.string.civic_video_voice_off),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onWatchYouTube(video.youtubeQuery) },
                        contentPadding = SmallButtonDefaults.ContentPadding
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lStr(R.string.civic_video_youtube),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EcoBadgeTile(
    badge: EcoBadgeSpec,
    goldColor: Color,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (badge.goldAccent) goldColor else StreamCompostColor
    val containerColor = if (badge.unlocked) {
        activeAccent.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = if (badge.unlocked) {
        activeAccent.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier.testTag(badge.tag),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (badge.unlocked) activeAccent.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = badge.titleEn,
                        tint = if (badge.unlocked) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Icon(
                    imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (badge.unlocked) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            val isTamil = LocalAppLanguage.current.code == "ta"
            Text(
                text = if (isTamil) badge.titleTa else badge.titleEn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (badge.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            LinearProgressIndicator(
                progress = { badge.progressFraction },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = if (badge.unlocked) activeAccent else MaterialTheme.colorScheme.outline,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Text(
                text = if (badge.unlocked) "${badge.progressLabel} ✓" else badge.progressLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Medium,
                color = if (badge.unlocked) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpotFixProofCard(
    report: WasteReport,
    onShareWhatsApp: () -> Unit
) {
    val issue = ReportIssueType.fromRaw(report.issueType)
    Card(
        modifier = Modifier.fillMaxWidth().testTag("spot_fix_card_${report.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val isTamil = LocalAppLanguage.current.code == "ta"
                    Text(
                        text = if (isTamil) issue.titleTa else issue.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = report.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = StreamCompostColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = lStr(R.string.status_cleaned),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StreamCompostColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpotPhotoPane(
                    label = lStr(R.string.spot_before),
                    photoUri = report.beforePhotoUri,
                    placeholderColor = MaterialTheme.colorScheme.errorContainer,
                    placeholderIcon = Icons.Rounded.CleaningServices,
                    modifier = Modifier.weight(1f)
                )
                SpotPhotoPane(
                    label = lStr(R.string.spot_after),
                    photoUri = report.afterPhotoUri,
                    placeholderColor = StreamCompostColor.copy(alpha = 0.14f),
                    placeholderIcon = Icons.Rounded.Verified,
                    modifier = Modifier.weight(1f)
                )
            }

            FilledTonalButton(
                onClick = onShareWhatsApp,
                contentPadding = SmallButtonDefaults.ContentPadding
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = lStr(R.string.action_share_whatsapp),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SpotPhotoPane(
    label: String,
    photoUri: String,
    placeholderColor: Color,
    placeholderIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
        if (photoUri.isNotBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(placeholderColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = placeholderIcon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
