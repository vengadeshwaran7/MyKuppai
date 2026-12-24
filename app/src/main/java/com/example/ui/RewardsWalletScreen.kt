package com.example.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.NeighborhoodZone
import com.example.model.RewardItemType
import com.example.model.RewardRedemption
import com.example.model.RewardRedemptionStatus
import com.example.model.RewardWalletMath
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsWalletScreen(
    citizenName: String,
    wardOrStreet: String,
    zone: NeighborhoodZone,
    totalEarnedPoints: Long,
    redemptionsState: UiState<List<RewardRedemption>>,
    onRedeem: (
        rewardType: RewardItemType,
        rewardTitle: String,
        availableBalance: Long,
        upiId: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val redemptions = (redemptionsState as? UiState.Success)?.data.orEmpty()
    val reservedOrSpent = remember(redemptions) {
        redemptions
            .filter { RewardRedemptionStatus.fromRaw(it.status) != RewardRedemptionStatus.REJECTED }
            .sumOf { it.pointsCost }
    }
    val availableBalance = (totalEarnedPoints - reservedOrSpent).coerceAtLeast(0L)
    val approxValueRs = RewardWalletMath.approxRupees(availableBalance)
    val nextTier = RewardWalletMath.nextTierPoints(availableBalance)
    val tierProgressTarget = if (nextTier > 0L) (availableBalance.toFloat() / nextTier.toFloat()).coerceIn(0f, 1f) else 1f
    val animatedTierProgress by animateFloatAsState(
        targetValue = tierProgressTarget,
        animationSpec = tween(durationMillis = 550),
        label = "wallet_tier_progress"
    )

    val certUnlocked = totalEarnedPoints >= RewardWalletMath.CERTIFICATE_UNLOCK_POINTS
    val certProgress = (totalEarnedPoints.toFloat() / RewardWalletMath.CERTIFICATE_UNLOCK_POINTS.toFloat()).coerceIn(0f, 1f)

    var showCertificateDialog by rememberSaveable { mutableStateOf(false) }
    var pendingRewardDialog by remember { mutableStateOf<RewardItemType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("rewards_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = lStr(R.string.rewards_hub_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item("wallet_summary") {
                WalletSummaryCard(
                    availablePoints = availableBalance,
                    approxRupees = approxValueRs,
                    lifetimeEarned = totalEarnedPoints,
                    nextTierPoints = nextTier,
                    progress = animatedTierProgress
                )
            }

            item("certificate_card") {
                CertificateClaimCard(
                    unlocked = certUnlocked,
                    lifetimePoints = totalEarnedPoints,
                    progress = certProgress,
                    onOpenCertificate = { showCertificateDialog = true }
                )
            }

            item("store_header") {
                Text(
                    text = lStr(R.string.rewards_store_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(RewardItemType.entries, key = { it.id }) { reward ->
                RewardStoreItemCard(
                    reward = reward,
                    canAfford = availableBalance >= reward.pointsCost,
                    onClickRedeem = {
                        if (availableBalance < reward.pointsCost) {
                            Toast.makeText(
                                context,
                                appRes.getString(R.string.reward_not_enough_pts),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            pendingRewardDialog = reward
                        }
                    }
                )
            }

            item("history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = lStr(R.string.rewards_history_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (redemptionsState) {
                is UiState.Loading -> {
                    item("history_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item("history_error") {
                        Text(
                            text = redemptionsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    if (redemptions.isEmpty()) {
                        item("history_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lStr(R.string.rewards_history_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(redemptions, key = { it.id }) { item ->
                            RedemptionHistoryRow(item = item)
                        }
                    }
                }
            }

            item("bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCertificateDialog) {
        val dateText = remember {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        }
        SwachhCertificateDialog(
            citizenName = citizenName.ifBlank { lStr(R.string.rewards_default_citizen) },
            wardOrStreet = wardOrStreet.ifBlank { lStr(zone.labelRes) },
            ecoPoints = totalEarnedPoints,
            dateText = dateText,
            onDismiss = { showCertificateDialog = false }
        )
    }

    pendingRewardDialog?.let { reward ->
        RedeemRewardDialog(
            reward = reward,
            onDismiss = { pendingRewardDialog = null },
            onConfirm = { upiId ->
                val title = appRes.getString(reward.titleRes)
                onRedeem(reward, title, availableBalance, upiId) {
                    pendingRewardDialog = null
                }
            }
        )
    }
}

@Composable
private fun WalletSummaryCard(
    availablePoints: Long,
    approxRupees: Long,
    lifetimeEarned: Long,
    nextTierPoints: Long,
    progress: Float
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary
        )
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .longPressHelp(lStr(R.string.help_lp_rewards_wallet))
            .testTag("rewards_wallet_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = lStr(R.string.rewards_wallet_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = lStr(R.string.rewards_lifetime_pts, lifetimeEarned),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "$availablePoints",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = lStr(R.string.rewards_available_pts_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = lStr(R.string.rewards_approx_value, approxRupees),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.28f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = lStr(R.string.rewards_tier_progress, availablePoints, nextTierPoints),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun CertificateClaimCard(
    unlocked: Boolean,
    lifetimePoints: Long,
    progress: Float,
    onOpenCertificate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .longPressHelp(lStr(R.string.help_lp_rewards_certificate))
            .testTag("rewards_certificate_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (unlocked) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lStr(R.string.cert_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (unlocked) lStr(R.string.cert_card_unlocked_sub)
                        else lStr(R.string.cert_card_locked_sub, lifetimePoints, RewardWalletMath.CERTIFICATE_UNLOCK_POINTS),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!unlocked) {
                LinearProgressIndicator(
                    progress = { progress },
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            } else {
                Button(
                    onClick = onOpenCertificate,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.help_lp_rewards_certificate))
                        .testTag("claim_certificate_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(SmallButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.cert_claim_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardStoreItemCard(
    reward: RewardItemType,
    canAfford: Boolean,
    onClickRedeem: () -> Unit
) {
    val icon: ImageVector = when (reward) {
        RewardItemType.SAPLING_BAG -> Icons.Rounded.Eco
        RewardItemType.GROCERY_COUPON -> Icons.Rounded.LocalGroceryStore
        RewardItemType.UPI_CASHBACK -> Icons.Rounded.CurrencyRupee
    }
    val helpText = when (reward) {
        RewardItemType.SAPLING_BAG -> lStr(R.string.help_lp_reward_sapling)
        RewardItemType.GROCERY_COUPON -> lStr(R.string.help_lp_reward_grocery)
        RewardItemType.UPI_CASHBACK -> lStr(R.string.help_lp_reward_upi)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .longPressHelp(helpText)
            .testTag("reward_card_${reward.id.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = lStr(reward.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lStr(reward.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = lStr(R.string.rewards_pts_cost, reward.pointsCost),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (canAfford) {
                Button(
                    onClick = onClickRedeem,
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(helpText)
                        .testTag("redeem_btn_${reward.id.lowercase()}")
                ) {
                    Text(
                        text = lStr(R.string.rewards_redeem_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onClickRedeem,
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(helpText)
                        .testTag("redeem_btn_${reward.id.lowercase()}")
                ) {
                    Text(
                        text = lStr(R.string.rewards_locked_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RedemptionHistoryRow(item: RewardRedemption) {
    val status = RewardRedemptionStatus.fromRaw(item.status)
    val badgeBg = when (status) {
        RewardRedemptionStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
        RewardRedemptionStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
        RewardRedemptionStatus.FULFILLED -> Color(0xFFDCFCE7)
        RewardRedemptionStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeFg = when (status) {
        RewardRedemptionStatus.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
        RewardRedemptionStatus.APPROVED -> MaterialTheme.colorScheme.onPrimaryContainer
        RewardRedemptionStatus.FULFILLED -> Color(0xFF166534)
        RewardRedemptionStatus.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
    }
    val dateText = remember(item.createdAt) {
        item.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM", Locale.getDefault()).format(it)
        }.orEmpty()
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.rewardTitle.ifBlank { lStr(RewardItemType.fromRaw(item.rewardType).titleRes) },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = lStr(status.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = buildString {
                    append(lStr(R.string.rewards_pts_cost, item.pointsCost))
                    if (dateText.isNotBlank()) append(" • $dateText")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (item.upiId.isNotBlank()) {
                Text(
                    text = lStr(R.string.rewards_upi_value, item.upiId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (item.adminNote.isNotBlank()) {
                Text(
                    text = lStr(R.string.rewards_admin_note, item.adminNote),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RedeemRewardDialog(
    reward: RewardItemType,
    onDismiss: () -> Unit,
    onConfirm: (upiId: String) -> Unit
) {
    var upiInput by rememberSaveable(reward.id) { mutableStateOf("") }
    var upiError by remember { mutableStateOf<String?>(null) }
    val invalidUpiMsg = lStr(R.string.rewards_upi_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lStr(reward.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lStr(R.string.rewards_confirm_cost, reward.pointsCost),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = lStr(reward.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (reward.requiresUpi) {
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = {
                            upiInput = it
                            upiError = null
                        },
                        label = { Text(lStr(R.string.rewards_upi_input_label)) },
                        placeholder = { Text(lStr(R.string.rewards_upi_input_hint)) },
                        singleLine = true,
                        isError = upiError != null,
                        supportingText = upiError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_id_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = upiInput.trim()
                    if (reward.requiresUpi && (!trimmed.contains("@") || trimmed.length < 5)) {
                        upiError = invalidUpiMsg
                    } else {
                        onConfirm(trimmed)
                    }
                },
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .testTag("confirm_redeem_button")
            ) {
                Text(
                    text = lStr(R.string.rewards_submit_request_btn),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
            ) {
                Text(lStr(R.string.action_cancel), maxLines = 1)
            }
        }
    )
}

@Composable
private fun SwachhCertificateDialog(
    citizenName: String,
    wardOrStreet: String,
    ecoPoints: Long,
    dateText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }

    val certTitle = lStr(R.string.cert_doc_title)
    val certSubtitle = lStr(R.string.cert_doc_subtitle)
    val certAwardedTo = lStr(R.string.cert_awarded_to)
    val certBody = lStr(R.string.cert_body_text, ecoPoints, wardOrStreet)
    val certDateLabel = lStr(R.string.cert_date_label, dateText)
    val certFooter = lStr(R.string.cert_footer_label)
    val shareCaption = lStr(R.string.cert_share_text, citizenName, ecoPoints, wardOrStreet)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Visual Certificate Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF6FBF7))
                        .border(2.dp, Color(0xFF15803D), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = certTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF14532D),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = certSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF166534),
                            textAlign = TextAlign.Center
                        )
                        HorizontalDivider(
                            color = Color(0xFF15803D).copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Text(
                            text = certAwardedTo,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155)
                        )
                        Text(
                            text = citizenName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = certBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF15803D),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = certDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF14532D)
                            )
                        }
                        Text(
                            text = certFooter,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            scope.launch {
                                val saved = saveCertificateToGallery(
                                    context = context,
                                    title = certTitle,
                                    subtitle = certSubtitle,
                                    awardedTo = certAwardedTo,
                                    citizenName = citizenName,
                                    body = certBody,
                                    dateLabel = certDateLabel,
                                    footer = certFooter
                                )
                                isWorking = false
                                Toast.makeText(
                                    context,
                                    appRes.getString(
                                        if (saved) R.string.cert_saved_msg else R.string.cert_save_failed
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_cert_download))
                            .testTag("cert_download_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.cert_save_btn),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            scope.launch {
                                val uri = writeCertificateToCache(
                                    context = context,
                                    title = certTitle,
                                    subtitle = certSubtitle,
                                    awardedTo = certAwardedTo,
                                    citizenName = citizenName,
                                    body = certBody,
                                    dateLabel = certDateLabel,
                                    footer = certFooter
                                )
                                isWorking = false
                                shareCertificateOnWhatsApp(context, uri, shareCaption)
                            }
                        },
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_cert_share))
                            .testTag("cert_whatsapp_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(SmallButtonDefaults.IconSize))
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.cert_share_whatsapp_btn),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_close), maxLines = 1)
                }
            }
        }
    }
}

private fun renderCertificateBitmap(
    title: String,
    subtitle: String,
    awardedTo: String,
    citizenName: String,
    body: String,
    dateLabel: String,
    footer: String
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Soft green gradient background
    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            AndroidColor.parseColor("#ECFDF5"),
            AndroidColor.parseColor("#F8FAFC"),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Outer & inner decorative borders
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 14f
        color = AndroidColor.parseColor("#15803D")
    }
    canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 36f, 36f, borderPaint)

    val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = AndroidColor.parseColor("#86EFAC")
    }
    canvas.drawRoundRect(RectF(76f, 76f, width - 76f, height - 76f), 28f, 28f, innerBorder)

    // Top seal circle
    val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#15803D")
    }
    canvas.drawCircle(width / 2f, 230f, 74f, sealPaint)
    val starText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 72f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("★", width / 2f, 255f, starText)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#14532D")
        textSize = 62f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(title, width / 2f, 410f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#166534")
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(subtitle, width / 2f, 470f, subPaint)

    val dividerPaint = Paint().apply {
        color = AndroidColor.parseColor("#86EFAC")
        strokeWidth = 4f
    }
    canvas.drawLine(160f, 530f, width - 160f, 530f, dividerPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#475569")
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(awardedTo, width / 2f, 620f, labelPaint)

    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#0F172A")
        textSize = 74f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(citizenName.take(28), width / 2f, 730f, namePaint)

    // Simple word-wrap for body text
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#334155")
        textSize = 38f
        textAlign = Paint.Align.CENTER
    }
    val words = body.split(" ")
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (w in words) {
        val candidate = if (current.isEmpty()) w else "$current $w"
        if (bodyPaint.measureText(candidate) > width - 220f && current.isNotEmpty()) {
            lines.add(current.toString())
            current = StringBuilder(w)
        } else {
            current = StringBuilder(candidate)
        }
    }
    if (current.isNotEmpty()) lines.add(current.toString())
    var y = 845f
    for (line in lines.take(4)) {
        canvas.drawText(line, width / 2f, y, bodyPaint)
        y += 56f
    }

    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#14532D")
        textSize = 38f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(dateLabel, width / 2f, 1110f, datePaint)

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#64748B")
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(footer, width / 2f, 1190f, footerPaint)

    return bitmap
}

private suspend fun saveCertificateToGallery(
    context: Context,
    title: String,
    subtitle: String,
    awardedTo: String,
    citizenName: String,
    body: String,
    dateLabel: String,
    footer: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = renderCertificateBitmap(title, subtitle, awardedTo, citizenName, body, dateLabel, footer)
        val fileName = "NammaKuppai_Swachh_Certificate_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NammaKuppai")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }
    }.getOrDefault(false)
}

private suspend fun writeCertificateToCache(
    context: Context,
    title: String,
    subtitle: String,
    awardedTo: String,
    citizenName: String,
    body: String,
    dateLabel: String,
    footer: String
): Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = renderCertificateBitmap(title, subtitle, awardedTo, citizenName, body, dateLabel, footer)
        val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val file = File(dir, "swachh_certificate.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}

private fun shareCertificateOnWhatsApp(context: Context, imageUri: Uri?, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        if (imageUri != null) {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
        }
        putExtra(Intent.EXTRA_TEXT, text)
        setPackage("com.whatsapp")
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            if (imageUri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(fallback, text))
        }
    }
}
