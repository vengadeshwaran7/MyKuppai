package com.example.admin

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ScrapBagSize
import com.example.model.ScrapVerificationRequest
import com.example.model.ScrapVerificationStatus
import com.example.ui.SmallButtonDefaults
import com.example.ui.UiState
import com.example.ui.i18n.lStr
import com.example.ui.longPressHelp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ScrapVerifFilter {
    PENDING, ALL, VERIFIED
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminScrapVerificationSheet(
    verificationsState: UiState<List<ScrapVerificationRequest>>,
    onReview: (request: ScrapVerificationRequest, approved: Boolean, adminNote: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by rememberSaveable { mutableStateOf(ScrapVerifFilter.PENDING) }
    var rejectTarget by remember { mutableStateOf<ScrapVerificationRequest?>(null) }
    var rejectNote by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = AdminNavyPrimary
                )
                Text(
                    text = lStr(R.string.admin_scrap_verif_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onDismiss,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_close), maxLines = 1)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == ScrapVerifFilter.PENDING,
                    onClick = { selectedFilter = ScrapVerifFilter.PENDING },
                    label = { Text(lStr(R.string.admin_scrap_filter_pending), maxLines = 1) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_scrap_filter_pending")
                )
                FilterChip(
                    selected = selectedFilter == ScrapVerifFilter.ALL,
                    onClick = { selectedFilter = ScrapVerifFilter.ALL },
                    label = { Text(lStr(R.string.admin_dustbins_filter_all), maxLines = 1) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_scrap_filter_all")
                )
                FilterChip(
                    selected = selectedFilter == ScrapVerifFilter.VERIFIED,
                    onClick = { selectedFilter = ScrapVerifFilter.VERIFIED },
                    label = { Text(lStr(R.string.admin_scrap_filter_verified), maxLines = 1) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_scrap_filter_verified")
                )
            }

            when (verificationsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = verificationsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
                is UiState.Success -> {
                    val filtered = remember(verificationsState.data, selectedFilter) {
                        when (selectedFilter) {
                            ScrapVerifFilter.PENDING -> verificationsState.data.filter {
                                ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.PENDING
                            }
                            ScrapVerifFilter.VERIFIED -> verificationsState.data.filter {
                                ScrapVerificationStatus.fromRaw(it.status) == ScrapVerificationStatus.VERIFIED
                            }
                            ScrapVerifFilter.ALL -> verificationsState.data
                        }
                    }

                    if (filtered.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lStr(R.string.admin_scrap_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { req ->
                                ScrapVerificationAdminCard(
                                    request = req,
                                    onApprove = { onReview(req, true, "") },
                                    onOpenReject = {
                                        rejectTarget = req
                                        rejectNote = ""
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val target = rejectTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = {
                Text(
                    text = lStr(R.string.admin_scrap_reject_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = rejectNote,
                        onValueChange = { rejectNote = it.take(200) },
                        label = { Text(lStr(R.string.admin_scrap_reject_note_label)) },
                        placeholder = { Text(lStr(R.string.admin_scrap_reject_note_hint)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReview(target, false, rejectNote.trim())
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminCrimsonUrgent,
                        contentColor = Color.White
                    ),
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(
                        text = lStr(R.string.admin_scrap_reject_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { rejectTarget = null },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_cancel), maxLines = 1)
                }
            }
        )
    }
}

@Composable
private fun ScrapVerificationAdminCard(
    request: ScrapVerificationRequest,
    onApprove: () -> Unit,
    onOpenReject: () -> Unit
) {
    val status = ScrapVerificationStatus.fromRaw(request.status)
    val photoBitmap: ImageBitmap? = remember(request.photoData) {
        decodeBase64DataUri(request.photoData)
    }
    val dateText = remember(request.createdAt) {
        request.createdAt?.toDate()?.let { d ->
            SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(d)
        }.orEmpty()
    }

    val (badgeBg, badgeFg, badgeIcon) = when (status) {
        ScrapVerificationStatus.PENDING -> Triple(
            Color(0xFFFEF3C7),
            Color(0xFF92400E),
            Icons.Rounded.HourglassTop
        )
        ScrapVerificationStatus.VERIFIED -> Triple(
            Color(0xFFDCFCE7),
            Color(0xFF166534),
            Icons.Rounded.CheckCircle
        )
        ScrapVerificationStatus.REJECTED -> Triple(
            Color(0xFFFEE2E2),
            Color(0xFF991B1B),
            Icons.Rounded.Close
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_scrap_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lStr(status.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }
                }
                if (dateText.isNotEmpty()) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = lStr(R.string.scrap_photo_proof_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Text(
                text = "${request.itemsSummary} • ${lStr(ScrapBagSize.fromRaw(request.bagSize).labelRes)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = request.userName.ifBlank { lStr(R.string.rewards_default_citizen) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (request.address.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = request.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (request.dealerName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = request.dealerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (request.adminNote.isNotBlank()) {
                Text(
                    text = lStr(R.string.scrap_verif_admin_note, request.adminNote),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (status == ScrapVerificationStatus.PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdminEmeraldOps,
                            contentColor = Color.White
                        ),
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.admin_scrap_verify_btn))
                            .testTag("admin_scrap_approve_${request.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(SmallButtonDefaults.IconSize)
                        )
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.admin_scrap_verify_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenReject,
                        contentPadding = SmallButtonDefaults.ContentPadding,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.admin_scrap_reject_btn))
                            .testTag("admin_scrap_reject_${request.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SmallButtonDefaults.IconSize),
                            tint = AdminCrimsonUrgent
                        )
                        Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                        Text(
                            text = lStr(R.string.admin_scrap_reject_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = AdminCrimsonUrgent,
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

internal fun decodeBase64DataUri(photoData: String): ImageBitmap? {
    if (photoData.isBlank()) return null
    return try {
        val base64Part = photoData.substringAfter("base64,", photoData).trim()
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
