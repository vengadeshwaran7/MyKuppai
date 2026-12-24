package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

private val PROTEST_CHECKLIST_ITEMS = listOf(
    "permits" to "Local police / municipality peaceful assembly intimation & NOC",
    "placards" to "Biodegradable cardboard placards & bold cause banners",
    "water" to "Reusable steel water flasks & ORS hydration kits",
    "firstaid" to "First-aid box, whistle & emergency contact cards",
    "megaphone" to "Battery megaphone / acoustic speaker (within dB limits)",
    "bags" to "Post-protest litter cleanup bags (Leave Zero Trace)",
    "livestream" to "Citizen media & live social broadcast coordination"
)

private val PRESET_HASHTAGS = listOf(
    "#SaveOurEarth",
    "#CleanIndia",
    "#ZeroWasteTN",
    "#BeatPlasticPollution",
    "#FridaysForFuture",
    "#ClimateJustice",
    "#StopOpenBurning"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EnvironmentalProtestScreen(
    onBack: () -> Unit,
    onOpenInAppEmail: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val openUrl = LocalInAppBrowser.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var narrativeText by rememberSaveable {
        mutableStateOf(
            "Citizens demand zero landfill burning, strict 4-bin waste segregation, and real accountability from polluters today!"
        )
    }
    var selectedHashtags by remember {
        mutableStateOf(listOf("#ZeroWasteTN", "#CleanIndia", "#ClimateJustice"))
    }
    var customTagInput by rememberSaveable { mutableStateOf("") }

    var showOrganizeDialog by remember { mutableStateOf(false) }
    var showCreatePetitionDialog by remember { mutableStateOf(false) }
    var showCreateCampaignDialog by remember { mutableStateOf(false) }
    var solutionTargetProblemId by remember { mutableStateOf<String?>(null) }
    var expandedChecklistId by remember { mutableStateOf<String?>(null) }
    var problemScopeFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, DOMESTIC, INTERNATIONAL

    val fullSocialPost = remember(narrativeText, selectedHashtags) {
        buildString {
            append(narrativeText.trim())
            if (selectedHashtags.isNotEmpty()) {
                append("\n\n")
                append(selectedHashtags.joinToString(" "))
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("protest_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.protest_hub_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.protest_hub_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onOpenInAppEmail != null) {
                    IconButton(onClick = onOpenInAppEmail, modifier = Modifier.testTag("protest_open_email_btn")) {
                        Icon(Icons.Rounded.Email, contentDescription = lStr(R.string.in_app_email_title), tint = Color(0xFF104926))
                    }
                }
            }

            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, modifier = Modifier.testTag("protest_tab_organize"), text = { Text(lStr(R.string.protest_tab_organize)) })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, modifier = Modifier.testTag("protest_tab_problems"), text = { Text(lStr(R.string.protest_tab_problems)) })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, modifier = Modifier.testTag("protest_tab_petitions"), text = { Text(lStr(R.string.protest_tab_petitions)) })
                Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, modifier = Modifier.testTag("protest_tab_campaigns"), text = { Text(lStr(R.string.protest_tab_campaigns)) })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("protest_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        // 1-Click Online Protest (Auto Narrative Setting)
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF104926).copy(alpha = 0.08f)),
                                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("protest_online_card")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = Color(0xFF104926))
                                        Text(lStr(R.string.protest_online_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    }
                                    OutlinedTextField(
                                        value = narrativeText,
                                        onValueChange = { narrativeText = it },
                                        label = { Text("Auto-Narrative Message") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("protest_narrative_input")
                                    )
                                    Text("Hashtags (tap to include):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (PRESET_HASHTAGS + selectedHashtags).distinct().forEach { tag ->
                                            val chosen = selectedHashtags.contains(tag)
                                            FilterChip(
                                                selected = chosen,
                                                onClick = {
                                                    selectedHashtags = if (chosen) selectedHashtags - tag else selectedHashtags + tag
                                                },
                                                label = { Text(tag) }
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = customTagInput,
                                            onValueChange = { customTagInput = it },
                                            label = { Text("Add custom #hashtag") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("protest_custom_hashtag_input")
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val clean = customTagInput.trim().let { if (it.startsWith("#")) it else "#$it" }
                                                if (clean.length > 1 && !selectedHashtags.contains(clean)) {
                                                    selectedHashtags = selectedHashtags + clean
                                                    customTagInput = ""
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("protest_add_hashtag_btn")
                                        ) { Text("Add") }
                                    }
                                }
                            }
                        }

                        item {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val tweetUrl = "https://twitter.com/intent/tweet?text=${Uri.encode(fullSocialPost)}"
                                            openUrl(tweetUrl, "X (Twitter) 1-Click Protest")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111827)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("protest_tweet_x_btn")
                                    ) { Text(lStr(R.string.protest_launch_x), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    Button(
                                        onClick = {
                                            copyToClipboard("FB Protest", fullSocialPost)
                                            val fbUrl = "https://www.facebook.com/sharer/sharer.php?u=${Uri.encode("https://sbmurban.org/")}&quote=${Uri.encode(fullSocialPost)}"
                                            openUrl(fbUrl, "Facebook 1-Click Protest")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("protest_post_fb_btn")
                                    ) { Text(lStr(R.string.protest_launch_fb), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard("IG Protest", fullSocialPost)
                                            scope.launch { snackbarHostState.showSnackbar("Narrative & hashtags copied! Ready to paste in Instagram.") }
                                            openUrl("https://www.instagram.com/", "Instagram Protest")
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("protest_post_ig_btn")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(lStr(R.string.protest_launch_ig), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = {
                                            copyToClipboard("Eco Protest", fullSocialPost)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Environmental Protest Narrative")
                                                putExtra(Intent.EXTRA_TEXT, fullSocialPost)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Broadcast Online Protest")) }
                                            scope.launch { snackbarHostState.showSnackbar("Narrative copied & social share sheet opened!") }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("protest_post_all_btn")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(lStr(R.string.protest_launch_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        // Organize Protest CTA
                        item {
                            Button(
                                onClick = { showOrganizeDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("protest_organize_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(lStr(R.string.protest_organize_btn), fontWeight = FontWeight.Bold)
                            }
                        }

                        items(state.protests, key = { it.id }) { p ->
                            val checklistExpanded = expandedChecklistId == p.id
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (p.joined) Color(0xFF059669) else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("protest_card_${p.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = Color(0xFFB91C1C))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                            Text("${p.cityOrCountry} • ${p.dateTimeLabel}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                        }
                                    }
                                    Text("Cause: ${p.cause} • Organized by ${p.organizer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(p.narrativeText, style = MaterialTheme.typography.bodySmall)
                                    if (p.hashtags.isNotEmpty()) {
                                        Text(p.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = Color(0xFF047857), fontWeight = FontWeight.Bold)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { SuperAppExtendedStore.toggleJoinProtest(context, p.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (p.joined) Color(0xFF104926) else Color(0xFF059669)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("protest_join_${p.id}")
                                        ) {
                                            Text(if (p.joined) "Joined (${p.participantsCount})" else "Unite (${p.participantsCount})")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                narrativeText = p.narrativeText
                                                if (p.hashtags.isNotEmpty()) selectedHashtags = p.hashtags
                                                scope.launch { snackbarHostState.showSnackbar("Loaded narrative & hashtags into 1-Click Poster above!") }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Load Narrative") }
                                    }
                                    OutlinedButton(
                                        onClick = { expandedChecklistId = if (checklistExpanded) null else p.id },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("protest_checklist_toggle_${p.id}")
                                    ) {
                                        Text("${lStr(R.string.protest_checklist_heading)} (${p.checklistDoneKeys.size}/${PROTEST_CHECKLIST_ITEMS.size})")
                                    }
                                    if (checklistExpanded) {
                                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                PROTEST_CHECKLIST_ITEMS.forEach { (key, label) ->
                                                    val checked = p.checklistDoneKeys.contains(key)
                                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                        Checkbox(
                                                            checked = checked,
                                                            onCheckedChange = { SuperAppExtendedStore.toggleProtestChecklistItem(context, p.id, key) }
                                                        )
                                                        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Country-wise Environmental Problems & Protests + Propose Solutions
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("ALL" to "All Countries", "DOMESTIC" to "Domestic (India)", "INTERNATIONAL" to "International").forEach { (code, label) ->
                                    FilterChip(
                                        selected = problemScopeFilter == code,
                                        onClick = { problemScopeFilter = code },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        val filteredProblems = state.countryProblems.filter {
                            problemScopeFilter == "ALL" || it.scope == problemScopeFilter
                        }
                        items(filteredProblems, key = { it.id }) { cp ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("country_problem_${cp.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF104926))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cp.country, style = MaterialTheme.typography.labelMedium, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                                            Text(cp.problemTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Surface(color = Color(0xFFDC2626).copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                                            Text(cp.protestStatus, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB91C1C), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                    Text(cp.description, style = MaterialTheme.typography.bodySmall)
                                    Text("${cp.protestorsCount} citizens protesting • ${cp.proposedSolutions.size} community solutions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    cp.proposedSolutions.forEachIndexed { idx, sol ->
                                        Surface(color = Color(0xFF059669).copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                                                Text("Solution ${idx + 1}: $sol", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { SuperAppExtendedStore.upvoteCountryProblem(context, cp.id) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("problem_upvote_${cp.id}")
                                        ) {
                                            Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (cp.upvoted) "Backed (${cp.upvotes})" else "Support (${cp.upvotes})")
                                        }
                                        Button(
                                            onClick = { solutionTargetProblemId = cp.id },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("problem_propose_sol_${cp.id}")
                                        ) {
                                            Text("Propose Solution")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Petitions
                        item {
                            Button(
                                onClick = { showCreatePetitionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("petition_create_btn")
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("+ Start New Petition", fontWeight = FontWeight.Bold)
                            }
                        }
                        items(state.petitions, key = { it.id }) { pt ->
                            val pct = (pt.signaturesCount.toFloat() / pt.targetSignatures.coerceAtLeast(1)).coerceIn(0f, 1f)
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth().testTag("petition_card_${pt.id}")) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(pt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text("To: ${pt.targetAuthority}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                                    Text(pt.summary, style = MaterialTheme.typography.bodySmall)
                                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Color(0xFF059669))
                                    Text("${pt.signaturesCount} / ${pt.targetSignatures} signatures", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Button(
                                        onClick = { SuperAppExtendedStore.signPetition(context, pt.id) },
                                        enabled = !pt.signedByMe,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("petition_sign_${pt.id}")
                                    ) {
                                        if (pt.signedByMe) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Signed & Verified ✓")
                                        } else {
                                            Text("1-Tap Sign Petition")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Campaign Management
                        item {
                            Button(
                                onClick = { showCreateCampaignDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("campaign_create_btn")
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("+ Launch Campaign", fontWeight = FontWeight.Bold)
                            }
                        }
                        items(state.campaigns, key = { it.id }) { cmp ->
                            val pct = (cmp.currentCount.toFloat() / cmp.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFF104926).copy(alpha = 0.25f)), modifier = Modifier.fillMaxWidth().testTag("campaign_card_${cmp.id}")) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(cmp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text(cmp.goalDescription, style = MaterialTheme.typography.bodySmall)
                                    Surface(color = Color(0xFF64E39B).copy(alpha = 0.22f), shape = RoundedCornerShape(8.dp)) {
                                        Text(cmp.milestoneSummary, style = MaterialTheme.typography.labelSmall, color = Color(0xFF104926), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(8.dp), color = Color(0xFF104926))
                                    Text("${cmp.currentCount} / ${cmp.targetCount} milestone target", style = MaterialTheme.typography.labelSmall)
                                    Button(
                                        onClick = { SuperAppExtendedStore.toggleJoinCampaign(context, cmp.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (cmp.joined) Color(0xFF104926) else Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("campaign_join_${cmp.id}")
                                    ) {
                                        Text(if (cmp.joined) "Participating in Campaign ✓" else "Join Campaign Team")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (showOrganizeDialog) {
        var title by remember { mutableStateOf("") }
        var cause by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var dt by remember { mutableStateOf("") }
        var nar by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOrganizeDialog = false },
            title = { Text("Organize Environmental Protest", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Protest Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cause, onValueChange = { cause = it }, label = { Text("Core Environmental Cause") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Country") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dt, onValueChange = { dt = it }, label = { Text("Date, Time & Meeting Point") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nar, onValueChange = { nar = it }, label = { Text("Social Media Narrative") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        SuperAppExtendedStore.createProtest(
                            context = context,
                            title = title,
                            cause = cause,
                            cityOrCountry = city,
                            dateTimeLabel = dt,
                            organizer = "NammaKuppai Citizen Organizer",
                            narrativeText = nar.ifBlank { "Join us for $title — clean air, zero waste, climate action!" },
                            hashtags = selectedHashtags
                        )
                        showOrganizeDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Publish Protest") }
            },
            dismissButton = { TextButton(onClick = { showOrganizeDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }

    solutionTargetProblemId?.let { pid ->
        var solutionInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { solutionTargetProblemId = null },
            title = { Text("Propose Actionable Solution", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = solutionInput,
                    onValueChange = { solutionInput = it },
                    label = { Text("Engineering, policy, or citizen solution") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("propose_solution_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = solutionInput.isNotBlank(),
                    onClick = {
                        SuperAppExtendedStore.proposeCountrySolution(context, pid, solutionInput)
                        solutionTargetProblemId = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("propose_solution_submit")
                ) { Text("Submit Solution") }
            },
            dismissButton = { TextButton(onClick = { solutionTargetProblemId = null }) { Text(lStr(R.string.action_cancel)) } }
        )
    }

    if (showCreatePetitionDialog) {
        var title by remember { mutableStateOf("") }
        var auth by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePetitionDialog = false },
            title = { Text("Start Environmental Petition", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Petition Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = auth, onValueChange = { auth = it }, label = { Text("Target Ministry / Authority") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Demands Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        SuperAppExtendedStore.createPetition(context, title, auth, summary.ifBlank { title }, 1000)
                        showCreatePetitionDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Launch Petition") }
            },
            dismissButton = { TextButton(onClick = { showCreatePetitionDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }

    if (showCreateCampaignDialog) {
        var title by remember { mutableStateOf("") }
        var goal by remember { mutableStateOf("") }
        var milestone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCampaignDialog = false },
            title = { Text("Launch Eco Campaign", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Measurable Goal") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = milestone, onValueChange = { milestone = it }, label = { Text("Phase 1 Milestone") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        SuperAppExtendedStore.createCampaign(context, title, goal.ifBlank { title }, 500, milestone)
                        showCreateCampaignDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Create Campaign") }
            },
            dismissButton = { TextButton(onClick = { showCreateCampaignDialog = false }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
