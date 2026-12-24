package com.example.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RewardItemType
import com.example.model.RewardRedemption
import com.example.model.RewardRedemptionStatus
import com.example.model.RewardWalletMath
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.UpiPaymentHelper
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminRewardFilter { PENDING, ALL, FULFILLED }

private data class PendingRedemptionAction(
    val redemption: RewardRedemption,
    val nextStatus: RewardRedemptionStatus
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRewardsScreen(
    redemptionsState: UiState<List<RewardRedemption>>,
    onUpdateStatus: (redemptionId: String, status: RewardRedemptionStatus, adminNote: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf(AdminRewardFilter.PENDING) }
    var pendingAction by remember { mutableStateOf<PendingRedemptionAction?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = filter == AdminRewardFilter.PENDING,
                onClick = { filter = AdminRewardFilter.PENDING },
                label = { Text(lStr(R.string.admin_rewards_filter_pending), maxLines = 1) },
                modifier = Modifier.testTag("admin_rewards_filter_pending")
            )
            FilterChip(
                selected = filter == AdminRewardFilter.ALL,
                onClick = { filter = AdminRewardFilter.ALL },
                label = { Text(lStr(R.string.admin_rewards_filter_all), maxLines = 1) },
                modifier = Modifier.testTag("admin_rewards_filter_all")
            )
            FilterChip(
                selected = filter == AdminRewardFilter.FULFILLED,
                onClick = { filter = AdminRewardFilter.FULFILLED },
                label = { Text(lStr(R.string.admin_rewards_filter_fulfilled), maxLines = 1) },
                modifier = Modifier.testTag("admin_rewards_filter_fulfilled")
            )
        }

        when (redemptionsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Text(
                    text = redemptionsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            is UiState.Success -> {
                val all = redemptionsState.data
                val filtered = remember(all, filter) {
                    when (filter) {
                        AdminRewardFilter.PENDING -> all.filter {
                            val s = RewardRedemptionStatus.fromRaw(it.status)
                            s == RewardRedemptionStatus.PENDING || s == RewardRedemptionStatus.APPROVED
                        }
                        AdminRewardFilter.ALL -> all
                        AdminRewardFilter.FULFILLED -> all.filter {
                            RewardRedemptionStatus.fromRaw(it.status) == RewardRedemptionStatus.FULFILLED
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lStr(R.string.admin_rewards_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            AdminRedemptionCard(
                                item = item,
                                onAction = { nextStatus ->
                                    pendingAction = PendingRedemptionAction(item, nextStatus)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        var note by rememberSaveable(action.redemption.id, action.nextStatus.id) {
            mutableStateOf(action.redemption.adminNote)
        }
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = {
                Text(
                    text = lStr(action.nextStatus.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${action.redemption.userName} • ${action.redemption.rewardTitle} (${action.redemption.pointsCost} pts)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(lStr(R.string.admin_rewards_note_label)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(action.redemption.id, action.nextStatus, note.trim())
                        pendingAction = null
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.admin_rewards_confirm_btn), maxLines = 1)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingAction = null },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_cancel), maxLines = 1)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminRedemptionCard(
    item: RewardRedemption,
    onAction: (RewardRedemptionStatus) -> Unit
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val status = RewardRedemptionStatus.fromRaw(item.status)
    val dateStr = remember(item.createdAt) {
        item.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(it)
        }.orEmpty()
    }
    val badgeBg = when (status) {
        RewardRedemptionStatus.PENDING -> Color(0xFFFEF3C7)
        RewardRedemptionStatus.APPROVED -> Color(0xFFDBEAFE)
        RewardRedemptionStatus.FULFILLED -> Color(0xFFDCFCE7)
        RewardRedemptionStatus.REJECTED -> Color(0xFFFEE2E2)
    }
    val badgeFg = when (status) {
        RewardRedemptionStatus.PENDING -> Color(0xFF92400E)
        RewardRedemptionStatus.APPROVED -> Color(0xFF1E40AF)
        RewardRedemptionStatus.FULFILLED -> Color(0xFF166534)
        RewardRedemptionStatus.REJECTED -> Color(0xFF991B1B)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.rewardTitle.ifBlank { lStr(RewardItemType.fromRaw(item.rewardType).titleRes) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(item.userName.ifBlank { "Citizen" })
                            if (item.wardOrStreet.isNotBlank()) append(" • ${item.wardOrStreet}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = lStr(status.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = buildString {
                    append(lStr(R.string.rewards_pts_cost, item.pointsCost))
                    if (dateStr.isNotBlank()) append(" • $dateStr")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.upiId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .longPressHelp(lStr(R.string.admin_rewards_copy_upi_hint))
                        .clickable {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("UPI ID", item.upiId))
                            Toast.makeText(
                                context,
                                appRes.getString(R.string.admin_rewards_upi_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = lStr(R.string.rewards_upi_value, item.upiId),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = lStr(R.string.admin_rewards_copy_upi_hint),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (item.adminNote.isNotBlank()) {
                Text(
                    text = lStr(R.string.rewards_admin_note, item.adminNote),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (status == RewardRedemptionStatus.PENDING || status == RewardRedemptionStatus.APPROVED) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.upiId.isNotBlank()) {
                        val payoutRs = if (RewardItemType.fromRaw(item.rewardType) == RewardItemType.UPI_CASHBACK) {
                            50
                        } else {
                            RewardWalletMath.approxRupees(item.pointsCost).toInt().coerceAtLeast(1)
                        }
                        val noteText = appRes.getString(R.string.admin_rewards_gpay_note, item.rewardTitle)
                        val noAppMsg = appRes.getString(R.string.upi_no_app_installed)
                        Button(
                            onClick = {
                                UpiPaymentHelper.launchUpiPayment(
                                    context = context,
                                    upiId = item.upiId,
                                    payeeName = item.userName.ifBlank { "NammaKuppai Citizen" },
                                    amountRupees = payoutRs,
                                    note = noteText,
                                    noAppMessage = noAppMsg
                                )
                            },
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            colors = ButtonDefaults.buttonColors(containerColor = AdminNavyPrimary, contentColor = Color.White),
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_admin_pay_gpay))
                                .testTag("admin_reward_gpay_${item.id}")
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.admin_rewards_pay_gpay_btn, payoutRs),
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (status == RewardRedemptionStatus.PENDING) {
                        OutlinedButton(
                            onClick = { onAction(RewardRedemptionStatus.APPROVED) },
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .testTag("admin_reward_approve_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(lStr(R.string.admin_rewards_approve_btn), maxLines = 2, textAlign = TextAlign.Center)
                        }
                    }
                    Button(
                        onClick = { onAction(RewardRedemptionStatus.FULFILLED) },
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps, contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .testTag("admin_reward_fulfill_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Paid, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lStr(R.string.admin_rewards_mark_paid_btn), maxLines = 2, textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { onAction(RewardRedemptionStatus.REJECTED) },
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AdminCrimsonUrgent),
                        border = BorderStroke(1.dp, AdminCrimsonUrgent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .testTag("admin_reward_reject_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lStr(R.string.admin_rewards_reject_btn), maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
