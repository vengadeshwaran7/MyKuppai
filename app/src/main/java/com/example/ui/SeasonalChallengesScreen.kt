package com.example.ui

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.CivicMediaHelper
import com.example.model.DispatchReport
import com.example.model.PublicDustbin
import com.example.model.ReportIssueType
import com.example.model.ReportStatus
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamHazardColor
import com.example.ui.theme.StreamRecyclingColor

private const val CHALLENGE_PREFS = "nammakuppai_challenges"
private const val CHALLENGE_KEY = "done_challenge_ids"

private data class LocalChallengeItem(
    val id: String,
    val titleRes: Int,
    val descRes: Int
)

@Composable
fun SeasonalChallengesScreen(
    wardLabel: String,
    reports: List<DispatchReport>,
    dustbins: List<PublicDustbin>,
    totalEcoPoints: Long,
    onReportMonsoonRisk: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(CHALLENGE_PREFS, Context.MODE_PRIVATE) }
    var completedIds by remember {
        mutableStateOf(prefs.getStringSet(CHALLENGE_KEY, emptySet())?.toSet().orEmpty())
    }

    val openDrainCount = remember(reports) {
        reports.count {
            ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED &&
                (ReportIssueType.fromRaw(it.issueType) == ReportIssueType.DRAIN_BLOCKAGE ||
                    ReportIssueType.fromRaw(it.issueType) == ReportIssueType.WATER_LEAK)
        }
    }
    val openBurningCount = remember(reports) {
        reports.count {
            ReportStatus.fromRaw(it.status).normalized() != ReportStatus.CLEANED &&
                ReportIssueType.fromRaw(it.issueType) == ReportIssueType.GARBAGE_BURNING
        }
    }

    val challenges = remember {
        listOf(
            LocalChallengeItem("ch_plastic_free", R.string.challenge_1_title, R.string.challenge_1_desc),
            LocalChallengeItem("ch_drain_walk", R.string.challenge_2_title, R.string.challenge_2_desc),
            LocalChallengeItem("ch_campus_drive", R.string.challenge_3_title, R.string.challenge_3_desc)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("seasonal_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.seasonal_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = lStr(R.string.seasonal_screen_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Monsoon & Mosquito Risk Watch (real live Firestore counts)
                item(key = "monsoon_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = StreamRecyclingColor.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, StreamRecyclingColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = StreamRecyclingColor)
                                Text(
                                    text = lStr(R.string.monsoon_watch_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = lStr(R.string.monsoon_watch_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricMiniTile(
                                    label = lStr(R.string.monsoon_stat_drains),
                                    value = "$openDrainCount",
                                    accent = StreamRecyclingColor,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricMiniTile(
                                    label = lStr(R.string.monsoon_stat_burning),
                                    value = "$openBurningCount",
                                    accent = StreamHazardColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = onReportMonsoonRisk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("monsoon_report_btn")
                            ) {
                                Text(lStr(R.string.monsoon_report_cta), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Export Monthly Ward PDF Report
                item(key = "pdf_export_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = StreamHazardColor)
                                Text(
                                    text = lStr(R.string.pdf_report_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = lStr(R.string.pdf_report_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    val ok = WardPdfReportGenerator.generateAndShareMonthlyReport(
                                        context = context,
                                        wardLabel = wardLabel,
                                        reports = reports,
                                        dustbins = dustbins,
                                        totalEcoPoints = totalEcoPoints
                                    )
                                    if (!ok) {
                                        Toast.makeText(context, context.getString(R.string.pdf_report_error), Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("export_ward_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(lStr(R.string.pdf_report_btn), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // RWA / School / NSS Weekly Cleanup Challenges
                item(key = "challenges_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = StreamCompostColor)
                        Text(
                            text = lStr(R.string.challenges_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                items(challenges, key = { it.id }) { item ->
                    val done = item.id in completedIds
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (done) StreamCompostColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (done) StreamCompostColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = if (done) completedIds - item.id else completedIds + item.id
                                    completedIds = next
                                    prefs.edit().putStringSet(CHALLENGE_KEY, next).apply()
                                },
                                modifier = Modifier.testTag("challenge_toggle_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = lStr(item.titleRes),
                                    tint = if (done) StreamCompostColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = lStr(item.titleRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lStr(item.descRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val shareText = "${lStr(item.titleRes)} — ${lStr(item.descRes)} ($wardLabel) #NammaKuppai"
                            IconButton(
                                onClick = { CivicMediaHelper.shareCivicTextToWhatsApp(context, shareText) }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = lStr(R.string.action_share_whatsapp), tint = StreamCompostColor)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun MetricMiniTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
