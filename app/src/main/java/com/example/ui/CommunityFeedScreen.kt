package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.VoiceNotePlayer
import com.example.audio.VoiceNoteRecorder
import com.example.audio.VoiceNoteUtils
import com.example.audio.VoiceRecorderControl
import com.example.media.CivicMediaHelper
import com.example.model.CivicStanding
import com.example.model.CommunityComment
import com.example.model.CommunityPost
import com.example.model.CommunityTag
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.lStr
import com.google.firebase.Timestamp
import java.net.URLEncoder
import java.util.Date
import kotlinx.coroutines.launch

private enum class CommunitySubTab {
    FEED, MY_WARD, LEADERBOARD
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommunityFeedScreen(
    currentUserId: String,
    isSupervisor: Boolean,
    postsState: UiState<List<CommunityPost>>,
    activeComments: List<CommunityComment>,
    leaderboardState: UiState<List<CivicStanding>>,
    onSelectPostForComments: (String?) -> Unit,
    onCreatePost: (
        tag: CommunityTag,
        caption: String,
        photoData: String,
        beforePhotoData: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        customWardOrStreet: String,
        authorRole: String,
        authorPhotoUrl: String,
        onDone: () -> Unit
    ) -> Unit,
    onToggleAppreciate: (postId: String) -> Unit,
    onAddComment: (
        postId: String,
        text: String,
        voiceNoteData: String,
        voiceNoteDurationSec: Int,
        onDone: () -> Unit
    ) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onOpenLeaderboard: () -> Unit,
    userDisplayName: String = "",
    userPhotoUrl: String = "",
    userWard: String = "",
    onOpenMessages: () -> Unit = {},
    onSharePost: (postId: String) -> Unit = {},
    onReportPost: (postId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val isDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()

    val feedBackdrop = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF0F2F5)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White

    var subTab by rememberSaveable { mutableStateOf(CommunitySubTab.FEED) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Composer state
    var selectedTag by rememberSaveable { mutableStateOf(CommunityTag.CLEANUP_DRIVE) }
    var caption by rememberSaveable { mutableStateOf("") }
    var customWard by rememberSaveable { mutableStateOf(userWard) }
    var showLocationDialog by rememberSaveable { mutableStateOf(false) }
    var showVoiceComposer by rememberSaveable { mutableStateOf(false) }
    var photoUriPreview by rememberSaveable { mutableStateOf("") }
    var photoData by rememberSaveable { mutableStateOf("") }
    var voiceData by rememberSaveable { mutableStateOf("") }
    var voiceDurationSec by rememberSaveable { mutableIntStateOf(0) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isPosting by remember { mutableStateOf(false) }
    var pendingCameraPath by rememberSaveable { mutableStateOf("") }

    var commentingPost by remember { mutableStateOf<CommunityPost?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved && pendingCameraPath.isNotBlank()) {
            val captured = pendingCameraPath
            isCompressingPhoto = true
            scope.launch {
                photoUriPreview = captured
                photoData = CivicMediaHelper.compressPhotoToDataUri(context, captured)
                isCompressingPhoto = false
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressingPhoto = true
            scope.launch {
                val saved = CivicMediaHelper.persistImageToAppStorage(context, uri)
                photoUriPreview = saved
                photoData = CivicMediaHelper.compressPhotoToDataUri(context, saved.ifBlank { uri.toString() })
                isCompressingPhoto = false
            }
        }
    }

    val realPosts = (postsState as? UiState.Success)?.data.orEmpty()

    val filteredPosts = remember(realPosts, subTab, searchQuery, userWard) {
        val q = searchQuery.trim().lowercase()
        realPosts.filter { post ->
            val wardMatches = subTab != CommunitySubTab.MY_WARD ||
                userWard.isBlank() ||
                post.wardOrStreet.contains(userWard.split(",").first().trim(), ignoreCase = true) ||
                post.tag == CommunityTag.ANNOUNCEMENT.id
            val queryMatches = q.isEmpty() ||
                post.caption.lowercase().contains(q) ||
                post.wardOrStreet.lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                CommunityTag.fromRaw(post.tag).labelEn.lowercase().contains(q) ||
                CommunityTag.fromRaw(post.tag).labelTa.lowercase().contains(q)
            wardMatches && queryMatches
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(feedBackdrop),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Compact Sub-Header with Search + Quick Jump to Walkie-Talkie / Messages
            Surface(
                color = cardBg,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showSearchBar = !showSearchBar
                                    if (!showSearchBar) searchQuery = ""
                                }
                                .longPressHelp(lStr(R.string.help_lp_community_search))
                                .testTag("community_search_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = lStr(R.string.community_search_hint),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = searchQuery.ifBlank { lStr(R.string.community_search_hint) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (searchQuery.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { onOpenMessages() }
                                .longPressHelp(lStr(R.string.help_lp_open_walkie_chat))
                                .testTag("community_jump_chat_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = lStr(R.string.chat_screen_title),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = lStr(R.string.community_walkie_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (showSearchBar) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = lStr(R.string.community_search_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("community_search_input")
                        )
                    }

                    // Horizontal Pill Sub-Tab Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CommunitySubTabPill(
                            label = lStr(R.string.community_subtab_feed),
                            selected = subTab == CommunitySubTab.FEED,
                            onClick = { subTab = CommunitySubTab.FEED },
                            modifier = Modifier.weight(1f).testTag("community_subtab_feed")
                        )
                        CommunitySubTabPill(
                            label = lStr(R.string.community_subtab_my_ward),
                            selected = subTab == CommunitySubTab.MY_WARD,
                            onClick = { subTab = CommunitySubTab.MY_WARD },
                            modifier = Modifier.weight(1f).testTag("community_subtab_ward")
                        )
                        CommunitySubTabPill(
                            label = lStr(R.string.community_subtab_leaderboard),
                            selected = subTab == CommunitySubTab.LEADERBOARD,
                            onClick = { subTab = CommunitySubTab.LEADERBOARD },
                            modifier = Modifier.weight(1f).testTag("community_subtab_leaderboard")
                        )
                    }
                }
            }

            if (subTab == CommunitySubTab.LEADERBOARD) {
                InlineCommunityLeaderboard(
                    leaderboardState = leaderboardState,
                    currentUserId = currentUserId,
                    cardBg = cardBg,
                    onOpenFullHub = onOpenLeaderboard,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Facebook-Style "Create Post" Composer Card
                    item {
                        Card(
                            shape = RoundedCornerShape(0.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("community_create_post_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    UserAvatarCircle(
                                        name = userDisplayName.ifBlank { "Citizen" },
                                        photoUrl = userPhotoUrl,
                                        sizeDp = 42
                                    )
                                    OutlinedTextField(
                                        value = caption,
                                        onValueChange = { if (it.length <= 500) caption = it },
                                        placeholder = {
                                            Text(
                                                text = lStr(R.string.community_composer_placeholder),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        shape = RoundedCornerShape(24.dp),
                                        maxLines = 4,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("community_caption_input")
                                    )
                                }

                                // Optional Category Tags
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CommunityTag.composerOptions.forEach { tag ->
                                        FilterChip(
                                            selected = selectedTag == tag,
                                            onClick = { selectedTag = tag },
                                            label = {
                                                Text(
                                                    text = if (language == AppLanguage.TAMIL) tag.labelTa else tag.labelEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            modifier = Modifier.testTag("community_tag_${tag.id}")
                                        )
                                    }
                                }

                                // Active location chip if set
                                if (customWard.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = customWard,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Photo Preview
                                val previewModel = remember(photoData, photoUriPreview) {
                                    CivicMediaHelper.decodePhotoModel(photoData, photoUriPreview)
                                }
                                if (previewModel != null) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        AsyncImage(
                                            model = previewModel,
                                            contentDescription = lStr(R.string.community_create_title),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        IconButton(
                                            onClick = {
                                                photoUriPreview = ""
                                                photoData = ""
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = lStr(R.string.photo_remove), tint = Color.White)
                                        }
                                    }
                                } else if (isCompressingPhoto) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    }
                                }

                                // Inline Voice Recorder in Composer
                                if (showVoiceComposer || voiceData.isNotBlank()) {
                                    VoiceRecorderControl(
                                        voiceNoteData = voiceData,
                                        voiceNoteDurationSec = voiceDurationSec,
                                        onVoiceRecorded = { data, dur ->
                                            voiceData = data
                                            voiceDurationSec = dur
                                        },
                                        onClearVoice = {
                                            voiceData = ""
                                            voiceDurationSec = 0
                                            showVoiceComposer = false
                                        }
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                                // 3-Button Facebook Action Row: Photo | Location | Voice Note
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ComposerActionItem(
                                        icon = Icons.Rounded.PhotoLibrary,
                                        iconTint = Color(0xFF15803D),
                                        label = lStr(R.string.community_action_photo),
                                        onClick = {
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("community_gallery_button")
                                    )
                                    ComposerActionItem(
                                        icon = Icons.Rounded.AddAPhoto,
                                        iconTint = Color(0xFF0284C7),
                                        label = lStr(R.string.community_action_camera),
                                        onClick = {
                                            val (contentUri, path) = CivicMediaHelper.createCameraPhotoTarget(context)
                                            pendingCameraPath = path
                                            cameraLauncher.launch(contentUri)
                                        },
                                        modifier = Modifier.weight(1f).testTag("community_camera_button")
                                    )
                                    ComposerActionItem(
                                        icon = Icons.Rounded.LocationOn,
                                        iconTint = Color(0xFFDC2626),
                                        label = lStr(R.string.community_action_location),
                                        onClick = { showLocationDialog = true },
                                        modifier = Modifier.weight(1f).testTag("community_location_button")
                                    )
                                    ComposerActionItem(
                                        icon = Icons.Rounded.Mic,
                                        iconTint = Color(0xFFD97706),
                                        label = lStr(R.string.community_action_voice),
                                        onClick = { showVoiceComposer = !showVoiceComposer },
                                        modifier = Modifier.weight(1f).testTag("community_voice_button")
                                    )
                                }

                                val canPost = !isPosting && (caption.isNotBlank() || photoData.isNotBlank() || voiceData.isNotBlank())
                                if (canPost || isPosting) {
                                    Button(
                                        onClick = {
                                            if (isPosting) return@Button
                                            isPosting = true
                                            val role = if (isSupervisor) "Admin" else "Citizen"
                                            onCreatePost(
                                                selectedTag,
                                                caption.trim(),
                                                photoData,
                                                "",
                                                voiceData,
                                                voiceDurationSec,
                                                customWard.ifBlank { userWard },
                                                role,
                                                userPhotoUrl
                                            ) {
                                                caption = ""
                                                photoData = ""
                                                photoUriPreview = ""
                                                voiceData = ""
                                                voiceDurationSec = 0
                                                showVoiceComposer = false
                                                isPosting = false
                                            }
                                        },
                                        enabled = canPost,
                                        contentPadding = SmallButtonDefaults.ContentPadding,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = SmallButtonDefaults.MinHeight)
                                            .longPressHelp(lStr(R.string.help_lp_community_post))
                                            .testTag("community_post_button")
                                    ) {
                                        if (isPosting) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                        } else {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = lStr(R.string.community_post_pts_btn),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (postsState is UiState.Loading && realPosts.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    if (filteredPosts.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = lStr(R.string.community_empty_feed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            val isLiked = currentUserId in post.likedBy
                            FacebookStylePostCard(
                                post = post,
                                isLiked = isLiked,
                                likesCount = post.likesCount,
                                canDelete = isSupervisor || post.authorId == currentUserId,
                                cardBg = cardBg,
                                isTamil = language == AppLanguage.TAMIL,
                                onToggleLike = { onToggleAppreciate(post.id) },
                                onOpenComments = {
                                    commentingPost = post
                                    onSelectPostForComments(post.id)
                                },
                                onShare = {
                                    sharePostExternally(context, post)
                                    onSharePost(post.id)
                                },
                                onCopyLink = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(
                                            "NammaKuppai Post",
                                            "${post.authorName} (${post.wardOrStreet}): ${post.caption}"
                                        )
                                    )
                                    Toast.makeText(context, context.getString(R.string.community_link_copied), Toast.LENGTH_SHORT).show()
                                },
                                onReport = { onReportPost(post.id) },
                                onDelete = { onDeletePost(post.id) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showLocationDialog) {
        var tempWard by remember(customWard) { mutableStateOf(customWard) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text(lStr(R.string.community_location_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempWard,
                    onValueChange = { if (it.length <= 120) tempWard = it },
                    label = { Text(lStr(R.string.community_location_input_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    customWard = tempWard.trim()
                    showLocationDialog = false
                }) {
                    Text(lStr(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text(lStr(R.string.action_cancel))
                }
            }
        )
    }

    commentingPost?.let { post ->
        CommunityCommentsSheet(
            post = post,
            comments = activeComments,
            onDismiss = {
                commentingPost = null
                onSelectPostForComments(null)
            },
            onSendComment = { text, vData, vDur, onDone ->
                onAddComment(post.id, text, vData, vDur, onDone)
            }
        )
    }
}

@Composable
private fun CommunitySubTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComposerActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FacebookStylePostCard(
    post: CommunityPost,
    isLiked: Boolean,
    likesCount: Long,
    canDelete: Boolean,
    cardBg: Color,
    isTamil: Boolean,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit
) {
    var expandedText by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showBeforePhoto by remember { mutableStateOf(false) }

    val tag = CommunityTag.fromRaw(post.tag)
    val tagColor = when (tag) {
        CommunityTag.CLEANUP_DRIVE, CommunityTag.CLEAN_STREET -> Color(0xFF15803D)
        CommunityTag.OVERFLOWING_BIN -> Color(0xFFDC2626)
        CommunityTag.RECYCLING_TIP, CommunityTag.SEGREGATION -> Color(0xFF0284C7)
        CommunityTag.ANNOUNCEMENT -> Color(0xFF7C3AED)
        CommunityTag.COMPOSTING -> Color(0xFF0F766E)
    }
    val tagIcon = when (tag) {
        CommunityTag.OVERFLOWING_BIN -> Icons.Rounded.Warning
        CommunityTag.ANNOUNCEMENT -> Icons.Rounded.Campaign
        else -> Icons.Rounded.Recycling
    }

    Card(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatarCircle(
                    name = post.authorName.ifBlank { "Citizen" },
                    photoUrl = post.authorPhotoUrl,
                    sizeDp = 42
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = post.authorName.ifBlank { "NammaKuppai Citizen" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val isAdminRole = post.authorRole.equals("Admin", ignoreCase = true)
                        if (isAdminRole) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Admin",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isAdminRole) Color(0xFF0284C7).copy(alpha = 0.14f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = when (post.authorRole) {
                                    "Admin" -> lStr(R.string.wt_role_admin)
                                    "Volunteer" -> lStr(R.string.community_role_volunteer)
                                    else -> lStr(R.string.wt_role_citizen)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isAdminRole) Color(0xFF0284C7) else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatRelativeTime(post.createdAt, isTamil),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (post.wardOrStreet.isNotBlank()) {
                            Text(
                                text = "• ${post.wardOrStreet.replace("\n", " ").trim()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("community_post_menu_${post.id}")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = lStr(R.string.menu_more_options))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(lStr(R.string.community_menu_copy_link)) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onCopyLink()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(lStr(R.string.chat_action_report)) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuOpen = false
                                onReport()
                            }
                        )
                        if (canDelete) {
                            DropdownMenuItem(
                                text = { Text(lStr(R.string.action_delete)) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Category Chip + Caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = tagColor.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(tagIcon, contentDescription = null, tint = tagColor, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (isTamil) tag.labelTa else tag.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tagColor
                        )
                    }
                }

                if (post.caption.isNotBlank()) {
                    val isLong = post.caption.length > 130
                    Text(
                        text = if (!isLong || expandedText) post.caption else "${post.caption.take(130)}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isLong) {
                        Text(
                            text = lStr(if (expandedText) R.string.community_see_less else R.string.community_see_more),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { expandedText = !expandedText }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Full-width Photo (with optional Before/After toggle)
            val activePhotoData = if (showBeforePhoto && post.beforePhotoData.isNotBlank()) post.beforePhotoData else post.photoData
            val photoModel = remember(activePhotoData) {
                CivicMediaHelper.decodePhotoModel(activePhotoData, "")
            }
            if (photoModel != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 280.dp)
                    )
                    if (post.beforePhotoData.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clickable { showBeforePhoto = !showBeforePhoto }
                        ) {
                            Text(
                                text = lStr(if (showBeforePhoto) R.string.community_photo_after else R.string.community_photo_before),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Inline Mini Audio Player for Voice Posts
            if (post.voiceNoteData.isNotBlank()) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    VoiceNotePlayer(
                        voiceNoteData = post.voiceNoteData,
                        durationSec = post.voiceNoteDurationSec.toInt().coerceAtLeast(1)
                    )
                }
            }

            // Engagement Counts Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (likesCount > 0L) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                        Text(
                            text = "$likesCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = lStr(R.string.community_comments_count, post.commentsCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (post.sharesCount > 0L) {
                        Text(
                            text = lStr(R.string.community_shares_count, post.sharesCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // 3 Equal Action Buttons: Like | Comment | Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FeedActionButton(
                    icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                    label = lStr(R.string.community_like_btn),
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    bold = isLiked,
                    onClick = onToggleLike,
                    modifier = Modifier
                        .weight(1f)
                        .longPressHelp(lStr(R.string.help_lp_community_like))
                        .testTag("community_like_${post.id}")
                )
                FeedActionButton(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = lStr(R.string.community_comment_btn),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    bold = false,
                    onClick = onOpenComments,
                    modifier = Modifier
                        .weight(1f)
                        .longPressHelp(lStr(R.string.help_lp_community_comment))
                        .testTag("community_comment_${post.id}")
                )
                FeedActionButton(
                    icon = Icons.Rounded.Share,
                    label = lStr(R.string.community_share_btn),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    bold = false,
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .longPressHelp(lStr(R.string.help_lp_community_share))
                        .testTag("community_share_${post.id}")
                )
            }
        }
    }
}

@Composable
private fun FeedActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bold: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UserAvatarCircle(
    name: String,
    photoUrl: String,
    sizeDp: Int
) {
    val initials = remember(name) {
        name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "M" }
    }
    val bgPalette = listOf(Color(0xFF15803D), Color(0xFF0284C7), Color(0xFF0F766E), Color(0xFF7C3AED), Color(0xFFC2410C))
    val bgColor = bgPalette[(name.hashCode().and(Int.MAX_VALUE)) % bgPalette.size]

    if (photoUrl.isNotBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(bgColor)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun InlineCommunityLeaderboard(
    leaderboardState: UiState<List<CivicStanding>>,
    currentUserId: String,
    cardBg: Color,
    onOpenFullHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val standings = ((leaderboardState as? UiState.Success)?.data.orEmpty())
        .sortedByDescending { it.ecoPoints }
    val streetGroups = remember(standings) {
        standings.groupBy { it.streetName.trim().ifBlank { "My Ward" } }
            .map { (street, members) -> Triple(street, members.sumOf { it.ecoPoints }, members.size) }
            .sortedByDescending { it.second }
    }
    val maxPts = streetGroups.firstOrNull()?.second?.coerceAtLeast(1L) ?: 1L

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFD97706))
                            Text(
                                text = lStr(R.string.community_leaderboard_heading),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenFullHub,
                            contentPadding = SmallButtonDefaults.CompactPadding,
                            modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                        ) {
                            Text(lStr(R.string.community_full_hub_btn), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (streetGroups.isEmpty()) {
                        Text(
                            text = lStr(R.string.community_leaderboard_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        streetGroups.take(10).forEachIndexed { idx, (street, pts, count) ->
                            val frac = (pts.toFloat() / maxPts.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1}  $street ($count)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$pts pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = if (idx == 0) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (standings.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = lStr(R.string.community_top_citizens_heading),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        standings.take(10).forEachIndexed { idx, person ->
                            val isMe = person.userId == currentUserId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx < 3) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                UserAvatarCircle(name = person.displayName.ifBlank { "Citizen" }, photoUrl = "", sizeDp = 30)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.displayName.ifBlank { "NammaKuppai Citizen" },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (person.streetName.isNotBlank()) {
                                        Text(
                                            text = person.streetName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = "${person.ecoPoints} pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CommunityCommentsSheet(
    post: CommunityPost,
    comments: List<CommunityComment>,
    onDismiss: () -> Unit,
    onSendComment: (text: String, voiceData: String, voiceDur: Int, onDone: () -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var replyVoiceData by remember { mutableStateOf("") }
    var replyVoiceDur by remember { mutableIntStateOf(0) }
    var showVoiceReply by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    val praiseChips = listOf(
        lStr(R.string.community_praise_1),
        lStr(R.string.community_praise_2),
        lStr(R.string.community_praise_3)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = lStr(R.string.community_comments_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${post.authorName}: ${post.caption}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider()

            if (comments.isEmpty()) {
                Text(
                    text = lStr(R.string.community_no_comments_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(comments, key = { it.id.ifBlank { "${it.authorId}_${it.text}" } }) { c ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = c.authorName.ifBlank { "Citizen" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (c.text.isNotBlank()) {
                                    Text(text = c.text, style = MaterialTheme.typography.bodySmall)
                                }
                                if (c.voiceNoteData.isNotBlank()) {
                                    VoiceNotePlayer(
                                        voiceNoteData = c.voiceNoteData,
                                        durationSec = c.voiceNoteDurationSec.toInt().coerceAtLeast(1)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick praise chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                praiseChips.forEach { chip ->
                    FilterChip(
                        selected = false,
                        onClick = { commentText = chip },
                        label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (showVoiceReply || replyVoiceData.isNotBlank()) {
                VoiceRecorderControl(
                    voiceNoteData = replyVoiceData,
                    voiceNoteDurationSec = replyVoiceDur,
                    onVoiceRecorded = { d, dur ->
                        replyVoiceData = d
                        replyVoiceDur = dur
                    },
                    onClearVoice = {
                        replyVoiceData = ""
                        replyVoiceDur = 0
                        showVoiceReply = false
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { showVoiceReply = !showVoiceReply },
                    modifier = Modifier.testTag("community_comment_voice_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = lStr(R.string.community_action_voice),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 280) commentText = it },
                    placeholder = { Text(lStr(R.string.community_comment_hint), style = MaterialTheme.typography.bodySmall) },
                    maxLines = 2,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("community_comment_input")
                )
                Button(
                    onClick = {
                        if (isSending || (commentText.isBlank() && replyVoiceData.isBlank())) return@Button
                        isSending = true
                        onSendComment(commentText.trim(), replyVoiceData, replyVoiceDur) {
                            commentText = ""
                            replyVoiceData = ""
                            replyVoiceDur = 0
                            showVoiceReply = false
                            isSending = false
                        }
                    },
                    enabled = !isSending && (commentText.isNotBlank() || replyVoiceData.isNotBlank()),
                    contentPadding = SmallButtonDefaults.CompactPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.community_send_comment), style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private fun sharePostExternally(context: Context, post: CommunityPost) {
    val shareText = buildString {
        appendLine("NammaKuppai Community Update")
        appendLine("${post.authorName} (${post.wardOrStreet})")
        appendLine(post.caption)
        append("Join NammaKuppai to keep Tamil Nadu clean!")
    }
    val waIntent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("https://wa.me/?text=${URLEncoder.encode(shareText, "UTF-8")}")
    }
    val chooser = Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        },
        context.getString(R.string.community_share_btn)
    ).apply {
        putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(waIntent))
    }
    runCatching { context.startActivity(chooser) }
}

private fun formatRelativeTime(timestamp: Timestamp?, isTamil: Boolean): String {
    if (timestamp == null) return if (isTamil) "இப்போது" else "Just now"
    val diffSec = ((Date().time - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> if (isTamil) "இப்போது" else "Just now"
        diffSec < 3600L -> {
            val mins = diffSec / 60L
            if (isTamil) "$mins நி. முன்பு" else "${mins}m ago"
        }
        diffSec < 86400L -> {
            val hrs = diffSec / 3600L
            if (isTamil) "$hrs ம. முன்பு" else "${hrs}h ago"
        }
        else -> {
            val days = diffSec / 86400L
            if (isTamil) "$days நா. முன்பு" else "${days}d ago"
        }
    }
}
