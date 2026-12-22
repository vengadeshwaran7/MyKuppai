package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compost
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.ReportOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.media.CivicMediaHelper
import com.example.model.CompostGuideCatalog
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamHazardColor
import com.example.ui.theme.StreamRecyclingColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private data class SegregationBinCardData(
    val tag: String,
    val shortNodeRes: Int,
    val binBadgeRes: Int,
    val titleRes: Int,
    val accentColor: Color,
    val icon: ImageVector,
    val exampleResList: List<Int>
)

/**
 * Strictly unilingual Rules & Guide screen:
 * - en: 100% pure English
 * - ta: 100% pure Tamil
 * - hi: 100% pure Hindi
 * Composting Guide is separated into its own prominent button/sheet requiring camera photo proof.
 */
@Composable
fun RulesGuideScreen(
    claimedCompostToday: Boolean = false,
    onClaimComposting: (photoData: String, note: String, onDone: () -> Unit) -> Unit = { _, _, done -> done() },
    onOpenSwachhWiki: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showCompostSheet by rememberSaveable { mutableStateOf(false) }

    val binCards = remember {
        listOf(
            SegregationBinCardData(
                tag = "rules_card_green",
                shortNodeRes = R.string.guide_node_green,
                binBadgeRes = R.string.guide_badge_green,
                titleRes = R.string.guide_title_green,
                accentColor = StreamCompostColor,
                icon = Icons.Rounded.Compost,
                exampleResList = listOf(
                    R.string.guide_green_ex1,
                    R.string.guide_green_ex2,
                    R.string.guide_green_ex3,
                    R.string.guide_green_ex4
                )
            ),
            SegregationBinCardData(
                tag = "rules_card_blue",
                shortNodeRes = R.string.guide_node_blue,
                binBadgeRes = R.string.guide_badge_blue,
                titleRes = R.string.guide_title_blue,
                accentColor = StreamRecyclingColor,
                icon = Icons.Rounded.Recycling,
                exampleResList = listOf(
                    R.string.guide_blue_ex1,
                    R.string.guide_blue_ex2,
                    R.string.guide_blue_ex3,
                    R.string.guide_blue_ex4
                )
            ),
            SegregationBinCardData(
                tag = "rules_card_red",
                shortNodeRes = R.string.guide_node_red,
                binBadgeRes = R.string.guide_badge_red,
                titleRes = R.string.guide_title_red,
                accentColor = StreamHazardColor,
                icon = Icons.Rounded.WarningAmber,
                exampleResList = listOf(
                    R.string.guide_red_ex1,
                    R.string.guide_red_ex2,
                    R.string.guide_red_ex3,
                    R.string.guide_red_ex4
                )
            ),
            SegregationBinCardData(
                tag = "rules_card_ewaste",
                shortNodeRes = R.string.guide_node_ewaste,
                binBadgeRes = R.string.guide_badge_ewaste,
                titleRes = R.string.guide_title_ewaste,
                accentColor = StreamEwasteColor,
                icon = Icons.Rounded.Devices,
                exampleResList = listOf(
                    R.string.guide_ewaste_ex1,
                    R.string.guide_ewaste_ex2,
                    R.string.guide_ewaste_ex3,
                    R.string.guide_ewaste_ex4
                )
            )
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "rules_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = lStr(R.string.guide_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = lStr(R.string.guide_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Dedicated separate Composting Guide button/card
            item(key = "compost_guide_launcher") {
                CompostingLauncherCard(
                    claimedToday = claimedCompostToday,
                    onOpenCompostGuide = { showCompostSheet = true }
                )
            }

            // Dedicated Swachh Wiki (Knowledge Hub) launcher card
            item(key = "swachh_wiki_launcher") {
                SwachhWikiLauncherCard(onOpenSwachhWiki = onOpenSwachhWiki)
            }

            item(key = "rules_mind_map") {
                WasteMindMapCard(
                    cards = binCards,
                    onNodeClick = { index ->
                        scope.launch {
                            listState.animateScrollToItem(index + 4)
                        }
                    }
                )
            }

            binCards.forEach { card ->
                item(key = card.tag) {
                    SegregationBinCard(data = card)
                }
            }

            item(key = "why_segregate_box") {
                WhySegregateRulesBox()
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }

    if (showCompostSheet) {
        CompostingGuideSheet(
            claimedToday = claimedCompostToday,
            onDismiss = { showCompostSheet = false },
            onSubmitVerifiedCompost = { photoData, note, onDone ->
                onClaimComposting(photoData, note) {
                    onDone()
                    showCompostSheet = false
                }
            }
        )
    }
}

@Composable
private fun CompostingLauncherCard(
    claimedToday: Boolean,
    onOpenCompostGuide: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCompostGuide)
            .longPressHelp(lStr(R.string.help_lp_compost_claim))
            .testTag("guide_compost_open_btn"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = StreamCompostColor.copy(alpha = 0.12f)),
        border = BorderStroke(1.5.dp, StreamCompostColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(StreamCompostColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Compost,
                    contentDescription = lStr(R.string.compost_guide_title),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = lStr(R.string.compost_guide_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (claimedToday) {
                        lStr(R.string.compost_claimed_today)
                    } else {
                        lStr(R.string.guide_compost_cta_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StreamCompostColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = CircleShape,
                color = StreamCompostColor,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SwachhWikiLauncherCard(
    onOpenSwachhWiki: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSwachhWiki)
            .testTag("guide_swachh_wiki_open_btn"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.11f)),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = lStr(R.string.wiki_title),
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = lStr(R.string.wiki_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = lStr(R.string.wiki_launcher_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = CircleShape,
                color = accent,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompostingGuideSheet(
    claimedToday: Boolean,
    onDismiss: () -> Unit,
    onSubmitVerifiedCompost: (photoData: String, note: String, onDone: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val scope = rememberCoroutineScope()

    var pendingCameraPath by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var capturedTimestamp by rememberSaveable { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved && pendingCameraPath.isNotBlank()) {
            val capturedPath = pendingCameraPath
            scope.launch {
                val bmp = CivicMediaHelper.decodeBitmapForAi(context, capturedPath)
                val encoded = CivicMediaHelper.compressPhotoToDataUri(context, capturedPath)
                if (!encoded.isNullOrBlank()) {
                    photoData = encoded
                    previewBitmap = bmp
                    capturedTimestamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                } else {
                    Toast.makeText(context, appRes.getString(R.string.compost_photo_required_msg), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, path) = CivicMediaHelper.createCameraPhotoTarget(context)
            pendingCameraPath = path
            cameraLauncher.launch(contentUri)
        } else {
            Toast.makeText(context, appRes.getString(R.string.camera_permission_needed_msg), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchProofCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val (contentUri, path) = CivicMediaHelper.createCameraPhotoTarget(context)
            pendingCameraPath = path
            cameraLauncher.launch(contentUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val stepIcons = listOf(
        Icons.Rounded.Eco,
        Icons.Rounded.Inventory2,
        Icons.Rounded.Autorenew,
        Icons.Rounded.LocalFlorist
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StreamCompostColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Compost, contentDescription = null, tint = Color.White)
                    }
                    Column {
                        Text(
                            text = lStr(R.string.compost_guide_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = lStr(R.string.compost_guide_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel))
                }
            }

            CompostGuideCatalog.steps.forEachIndexed { idx, step ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StreamCompostColor.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StreamCompostColor.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = stepIcons[idx % stepIcons.size],
                                    contentDescription = null,
                                    tint = StreamCompostColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lStr(step.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lStr(step.descRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Camera Proof Verification Section (mandatory before claiming +15 pts)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, StreamCompostColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = lStr(R.string.compost_verify_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lStr(R.string.compost_verify_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = lStr(R.string.compost_verify_heading),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        if (capturedTimestamp.isNotBlank()) {
                            Text(
                                text = capturedTimestamp,
                                style = MaterialTheme.typography.labelSmall,
                                color = StreamCompostColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { launchProofCamera() },
                        enabled = !claimedToday && !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("compost_camera_proof_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lStr(
                                if (photoData.isBlank()) R.string.compost_take_proof_photo
                                else R.string.compost_retake_proof_photo
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(160) },
                        label = { Text(lStr(R.string.compost_note_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            if (photoData.isBlank()) {
                                Toast.makeText(
                                    context,
                                    appRes.getString(R.string.compost_photo_required_msg),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            isSubmitting = true
                            onSubmitVerifiedCompost(photoData, note) {
                                isSubmitting = false
                            }
                        },
                        enabled = !claimedToday && !isSubmitting && photoData.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StreamCompostColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("compost_claim_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lStr(
                                if (claimedToday) R.string.compost_claimed_today
                                else R.string.compost_submit_verified_btn
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WasteMindMapCard(
    cards: List<SegregationBinCardData>,
    onNodeClick: (Int) -> Unit
) {
    val lineColors = remember(cards) { cards.map { it.accentColor } }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("waste_mind_map_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountTree,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = lStr(R.string.guide_mind_map_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lStr(R.string.guide_mind_map_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("mind_map_root_node")
            ) {
                Text(
                    text = lStr(R.string.guide_mind_map_root),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                val startX = size.width / 2f
                val startY = 0f
                val endY = size.height
                val count = lineColors.size.coerceAtLeast(1)
                val step = size.width / count

                lineColors.forEachIndexed { idx, color ->
                    val endX = step * idx + step / 2f
                    val path = Path().apply {
                        moveTo(startX, startY)
                        cubicTo(
                            startX,
                            size.height * 0.45f,
                            endX,
                            size.height * 0.55f,
                            endX,
                            endY
                        )
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = 0.78f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx(),
                        center = Offset(endX, endY - 3.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cards.forEachIndexed { index, card ->
                    val label = lStr(card.shortNodeRes)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onNodeClick(index) }
                            .testTag("mind_map_node_$index"),
                        shape = MaterialTheme.shapes.medium,
                        color = card.accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, card.accentColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = card.icon,
                                contentDescription = label,
                                tint = card.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegregationBinCard(data: SegregationBinCardData) {
    val badge = lStr(data.binBadgeRes)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(data.tag),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = data.accentColor.copy(alpha = 0.08f)
        ),
        border = BorderStroke(1.5.dp, data.accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(data.accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = badge,
                        tint = data.accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = data.accentColor
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = lStr(data.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                data.exampleResList.forEach { resId ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = data.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = lStr(resId),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhySegregateRulesBox() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("why_segregate_rules_box"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = lStr(R.string.guide_why_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            RuleInfoRow(
                icon = Icons.Rounded.VerifiedUser,
                text = lStr(R.string.guide_rule_1)
            )
            RuleInfoRow(
                icon = Icons.Rounded.ReportOff,
                text = lStr(R.string.guide_rule_2)
            )
            RuleInfoRow(
                icon = Icons.Rounded.Gavel,
                text = lStr(R.string.guide_rule_3)
            )
        }
    }
}

@Composable
private fun RuleInfoRow(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
