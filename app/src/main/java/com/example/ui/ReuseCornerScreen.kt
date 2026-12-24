package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.Whatsapp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.media.CivicMediaHelper
import com.example.model.NeighborhoodZone
import com.example.model.ReuseCategory
import com.example.model.ReuseItem
import com.example.model.ReuseStatus
import com.example.ui.i18n.lStr
import com.example.ui.theme.StreamCompostColor
import java.net.URLEncoder
import kotlinx.coroutines.launch

private fun reuseCategoryIcon(category: ReuseCategory): ImageVector = when (category) {
    ReuseCategory.BOOKS -> Icons.Rounded.MenuBook
    ReuseCategory.CLOTHES -> Icons.Rounded.Checkroom
    ReuseCategory.TOYS -> Icons.Rounded.Toys
    ReuseCategory.VESSELS -> Icons.Rounded.Kitchen
    ReuseCategory.OTHER -> Icons.Rounded.CardGiftcard
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReuseCornerScreen(
    currentUserId: String,
    isAdmin: Boolean,
    ownerName: String,
    wardOrStreet: String,
    zone: NeighborhoodZone,
    itemsState: UiState<List<ReuseItem>>,
    onCreateItem: (
        category: ReuseCategory,
        title: String,
        photoData: String,
        contactPhone: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateStatus: (itemId: String, status: ReuseStatus) -> Unit,
    onDeleteItem: (itemId: String) -> Unit,
    onOpenChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedCategory by rememberSaveable { mutableStateOf<ReuseCategory?>(null) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .longPressHelp(lStr(R.string.action_cancel))
                            .testTag("reuse_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_cancel)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lStr(R.string.reuse_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.reuse_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { showAddSheet = true },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.help_lp_reuse_add))
                        .testTag("reuse_add_item_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(SmallButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.width(SmallButtonDefaults.IconSpacing))
                    Text(
                        text = lStr(R.string.reuse_add_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = {
                                Text(
                                    text = lStr(R.string.filter_all),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.longPressHelp(lStr(R.string.help_lp_reuse_filter))
                        )
                    }
                    items(ReuseCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = reuseCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = lStr(cat.labelRes),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.longPressHelp(lStr(cat.labelRes))
                        )
                    }
                }
            }

            when (itemsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = itemsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val filtered = itemsState.data.filter { item ->
                        selectedCategory == null || ReuseCategory.fromRaw(item.category) == selectedCategory
                    }
                    if (filtered.isEmpty()) {
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = lStr(R.string.reuse_empty_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = lStr(R.string.reuse_empty_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
                            val isOwnerOrAdmin = isAdmin || item.ownerId == currentUserId
                            ReuseItemCard(
                                item = item,
                                isOwnerOrAdmin = isOwnerOrAdmin,
                                onPhotoClick = {
                                    if (item.photoData.isNotBlank()) previewPhoto = item.photoData
                                },
                                onCall = { phone ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                        )
                                    }
                                },
                                onWhatsApp = { phone, title ->
                                    val digits = phone.filter { it.isDigit() }
                                    val normalized = if (digits.length == 10) "91$digits" else digits
                                    val msg = URLEncoder.encode(
                                        "Hi, I saw your free item '$title' on NammaKuppai Reuse Corner. Is it still available?",
                                        "UTF-8"
                                    )
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://wa.me/$normalized?text=$msg")
                                            )
                                        )
                                    }
                                },
                                onOpenChat = onOpenChat,
                                onToggleGivenAway = {
                                    val next = if (ReuseStatus.fromRaw(item.status) == ReuseStatus.GIVEN_AWAY) {
                                        ReuseStatus.AVAILABLE
                                    } else {
                                        ReuseStatus.GIVEN_AWAY
                                    }
                                    onUpdateStatus(item.id, next)
                                },
                                onDelete = { onDeleteItem(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddReuseItemSheet(
            onDismiss = { showAddSheet = false },
            onSubmit = { cat, title, photo, phone ->
                onCreateItem(cat, title, photo, phone) {
                    showAddSheet = false
                }
            }
        )
    }

    previewPhoto?.let { encoded ->
        val bmp = remember(encoded) {
            runCatching {
                val rawB64 = encoded.substringAfter("base64,", encoded)
                val bytes = Base64.decode(rawB64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
        if (bmp != null) {
            Dialog(
                onDismissRequest = { previewPhoto = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.92f))
                        .clickable { previewPhoto = null },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = lStr(R.string.reuse_photo_label),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                    IconButton(
                        onClick = { previewPhoto = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = lStr(R.string.action_cancel),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReuseItemCard(
    item: ReuseItem,
    isOwnerOrAdmin: Boolean,
    onPhotoClick: () -> Unit,
    onCall: (String) -> Unit,
    onWhatsApp: (String, String) -> Unit,
    onOpenChat: () -> Unit,
    onToggleGivenAway: () -> Unit,
    onDelete: () -> Unit
) {
    val category = ReuseCategory.fromRaw(item.category)
    val isGivenAway = ReuseStatus.fromRaw(item.status) == ReuseStatus.GIVEN_AWAY
    val bitmap = remember(item.photoData) {
        if (item.photoData.isBlank()) null
        else runCatching {
            val rawB64 = item.photoData.substringAfter("base64,", item.photoData)
            val bytes = Base64.decode(rawB64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            width = 1.dp,
            color = if (isGivenAway) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .clickable(enabled = bitmap != null, onClick = onPhotoClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = reuseCategoryIcon(category),
                            contentDescription = lStr(category.labelRes),
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = lStr(category.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isGivenAway) {
                            Surface(
                                color = StreamCompostColor.copy(alpha = 0.16f),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = lStr(R.string.reuse_status_given),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StreamCompostColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = buildString {
                            append(item.ownerName)
                            if (item.wardOrStreet.isNotBlank()) {
                                append(" • ")
                                append(item.wardOrStreet)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isGivenAway) {
                    if (item.contactPhone.isNotBlank()) {
                        FilledTonalButton(
                            onClick = { onCall(item.contactPhone) },
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_reuse_call))
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.reuse_call_btn),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(
                            onClick = { onWhatsApp(item.contactPhone, item.title) },
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1B8A5A),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_reuse_whatsapp))
                        ) {
                            Icon(Icons.Rounded.Whatsapp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.reuse_whatsapp_btn),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onOpenChat,
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            modifier = Modifier
                                .heightIn(min = SmallButtonDefaults.MinHeight)
                                .longPressHelp(lStr(R.string.help_lp_reuse_chat))
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = lStr(R.string.reuse_message_btn),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (isOwnerOrAdmin) {
                    OutlinedButton(
                        onClick = onToggleGivenAway,
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_reuse_mark_given))
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lStr(
                                if (isGivenAway) R.string.reuse_mark_available_btn
                                else R.string.reuse_mark_given_btn
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.longPressHelp(lStr(R.string.chat_action_delete))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = lStr(R.string.chat_action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddReuseItemSheet(
    onDismiss: () -> Unit,
    onSubmit: (ReuseCategory, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember { mutableStateOf(ReuseCategory.BOOKS) }
    var title by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var photoData by remember { mutableStateOf("") }
    var isCompressing by remember { mutableStateOf(false) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            scope.launch {
                photoData = CivicMediaHelper.compressPhotoToDataUri(context, uri.toString())
                isCompressing = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && !path.isNullOrBlank()) {
            isCompressing = true
            scope.launch {
                photoData = CivicMediaHelper.compressPhotoToDataUri(context, path)
                isCompressing = false
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, path) = CivicMediaHelper.createCameraPhotoTarget(context)
            pendingCameraPath = path
            cameraLauncher.launch(contentUri)
        }
    }

    val previewBitmap = remember(photoData) {
        if (photoData.isBlank()) null
        else runCatching {
            val rawB64 = photoData.substringAfter("base64,", photoData)
            val bytes = Base64.decode(rawB64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lStr(R.string.reuse_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = lStr(R.string.reuse_category_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReuseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = reuseCategoryIcon(cat),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = lStr(cat.labelRes),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text(lStr(R.string.reuse_item_title_label)) },
                placeholder = { Text(lStr(R.string.reuse_item_title_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reuse_title_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(24) },
                label = { Text(lStr(R.string.reuse_phone_label)) },
                placeholder = { Text(lStr(R.string.reuse_phone_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = lStr(R.string.reuse_photo_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            val (contentUri, path) = CivicMediaHelper.createCameraPhotoTarget(context)
                            pendingCameraPath = path
                            cameraLauncher.launch(contentUri)
                        } else {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.dustbin_take_photo_btn))
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.dustbin_take_photo_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .longPressHelp(lStr(R.string.dustbin_pick_gallery_btn))
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lStr(R.string.dustbin_pick_gallery_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isCompressing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(lStr(R.string.photo_preparing), style = MaterialTheme.typography.bodySmall)
                }
            } else if (previewBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = lStr(R.string.reuse_photo_label),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { photoData = "" },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.action_cancel), tint = Color.White)
                    }
                }
            }

            Button(
                onClick = {
                    if (title.trim().length >= 2) {
                        onSubmit(selectedCategory, title.trim(), photoData, phone.trim())
                    }
                },
                enabled = title.trim().length >= 2 && !isCompressing,
                contentPadding = SmallButtonDefaults.ContentPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SmallButtonDefaults.MinHeight)
                    .longPressHelp(lStr(R.string.help_lp_reuse_post))
                    .testTag("reuse_submit_button")
            ) {
                Text(
                    text = lStr(R.string.reuse_post_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
