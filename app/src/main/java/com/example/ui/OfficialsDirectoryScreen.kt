package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.OfficialMailLogItem
import com.example.data.local.SuperAppExtendedStore
import com.example.model.OfficialContact
import com.example.model.OfficialLevel
import com.example.model.TamilNaduOfficialsSeed
import com.example.ui.i18n.LocalAppResources
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialsDirectoryScreen(
    currentUserId: String,
    isAdmin: Boolean,
    submittedByName: String,
    communityOfficialsState: UiState<List<OfficialContact>>,
    onAddOfficial: (
        district: String,
        level: OfficialLevel,
        designation: String,
        officerName: String,
        localBodyName: String,
        phone: String,
        email: String,
        officeAddress: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteOfficial: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }
    val extState by SuperAppExtendedStore.state.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedDistrict by rememberSaveable { mutableStateOf("ALL") }
    var selectedLevel by rememberSaveable { mutableStateOf<String?>(null) }
    var showDistrictMenu by remember { mutableStateOf(false) }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var mailTarget by remember { mutableStateOf<OfficialContact?>(null) }
    var showSentMailsDialog by rememberSaveable { mutableStateOf(false) }

    val communityContacts = (communityOfficialsState as? UiState.Success)?.data.orEmpty()
    val mergedContacts = remember(communityContacts) {
        (communityContacts + TamilNaduOfficialsSeed.allBuiltIn).sortedWith(
            compareBy<OfficialContact> { OfficialLevel.fromRaw(it.level).rank }
                .thenBy { it.district }
                .thenByDescending { it.verified }
        )
    }

    val filtered = remember(mergedContacts, searchQuery, selectedDistrict, selectedLevel) {
        val q = searchQuery.trim().lowercase()
        mergedContacts.filter { c ->
            val matchDistrict = selectedDistrict == "ALL" ||
                c.district.equals(selectedDistrict, ignoreCase = true) ||
                c.district.equals("All Districts", ignoreCase = true)
            val matchLevel = selectedLevel == null || c.level == selectedLevel
            val matchQuery = q.isBlank() ||
                c.district.lowercase().contains(q) ||
                c.designation.lowercase().contains(q) ||
                c.officerName.lowercase().contains(q) ||
                c.localBodyName.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.email.lowercase().contains(q)
            matchDistrict && matchLevel && matchQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("officials_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = lStr(R.string.officials_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showSentMailsDialog = true },
                        modifier = Modifier.testTag("officials_sent_mail_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (extState.sentMails.isNotEmpty()) {
                                    Badge { Text("${extState.sentMails.size}") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Sent Official Mails"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .longPressHelp(lStr(R.string.help_lp_add_official))
                    .testTag("officials_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = lStr(R.string.officials_add_btn))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(lStr(R.string.officials_search_hint), maxLines = 1) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("officials_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    FilterChip(
                        selected = selectedDistrict != "ALL",
                        onClick = { showDistrictMenu = true },
                        label = {
                            Text(
                                text = if (selectedDistrict == "ALL") lStr(R.string.officials_all_districts) else selectedDistrict,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("officials_district_picker")
                    )
                    DropdownMenu(
                        expanded = showDistrictMenu,
                        onDismissRequest = { showDistrictMenu = false },
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(lStr(R.string.officials_all_districts)) },
                            onClick = {
                                selectedDistrict = "ALL"
                                showDistrictMenu = false
                            }
                        )
                        TamilNaduOfficialsSeed.allDistricts.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d) },
                                onClick = {
                                    selectedDistrict = d
                                    showDistrictMenu = false
                                }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = selectedLevel == null,
                    onClick = { selectedLevel = null },
                    label = { Text(lStr(R.string.admin_rewards_filter_all), maxLines = 1) }
                )
                OfficialLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl.id,
                        onClick = { selectedLevel = lvl.id },
                        label = { Text(lStr(lvl.labelRes), maxLines = 1) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lStr(R.string.officials_hierarchy_banner),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { contact ->
                    OfficialContactCard(
                        contact = contact,
                        canDelete = !contact.isBuiltIn && (isAdmin || contact.submittedBy == currentUserId),
                        onComposeMail = { mailTarget = contact },
                        onDelete = { onDeleteOfficial(contact.id) }
                    )
                }
                if (filtered.isEmpty()) {
                    item("empty") {
                        Text(
                            text = lStr(R.string.officials_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddOfficialContactSheet(
            defaultDistrict = if (selectedDistrict == "ALL") "Chennai" else selectedDistrict,
            onDismiss = { showAddSheet = false },
            onSubmit = { district, level, designation, name, localBody, phone, email, address ->
                onAddOfficial(district, level, designation, name, localBody, phone, email, address) {
                    showAddSheet = false
                }
            }
        )
    }

    mailTarget?.let { target ->
        InAppOfficialMailDialog(
            contact = target,
            senderName = submittedByName,
            onDismiss = { mailTarget = null },
            onSend = { subject, body ->
                SuperAppExtendedStore.logOfficialMail(
                    context = context,
                    recipientName = target.officerName.ifBlank { target.designation },
                    email = target.email,
                    designation = "${target.designation} (${target.district})",
                    subject = subject,
                    body = body
                )
                Toast.makeText(context, "Mail saved & dispatched to ${target.designation}", Toast.LENGTH_SHORT).show()
                mailTarget = null
            }
        )
    }

    if (showSentMailsDialog) {
        SentOfficialMailsDialog(
            mails = extState.sentMails,
            onDismiss = { showSentMailsDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficialContactCard(
    contact: OfficialContact,
    canDelete: Boolean,
    onComposeMail: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val openInAppBrowser = LocalInAppBrowser.current
    val appRes = LocalAppResources.current
    val level = OfficialLevel.fromRaw(contact.level)
    val levelColor = when (level) {
        OfficialLevel.PANCHAYAT_WARD -> Color(0xFF15803D)
        OfficialLevel.LOCAL_BODY -> Color(0xFF0284C7)
        OfficialLevel.DISTRICT_COLLECTOR -> Color(0xFF7C3AED)
        OfficialLevel.STATE_SECRETARY -> Color(0xFFB91C1C)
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = levelColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = lStr(level.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = levelColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = contact.district,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (contact.verified) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = lStr(R.string.official_verified_label),
                        tint = Color(0xFF15803D),
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = lStr(R.string.official_community_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.designation,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (contact.officerName.isNotBlank()) {
                        Text(
                            text = contact.officerName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (contact.localBodyName.isNotBlank()) {
                        Text(
                            text = contact.localBodyName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = lStr(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (contact.officeAddress.isNotBlank()) {
                Text(
                    text = contact.officeAddress,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (contact.phone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone.replace(" ", "")}"))
                                )
                            }
                        },
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .longPressHelp(lStr(R.string.help_lp_emergency_dial, contact.phone))
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(contact.phone, maxLines = 1)
                    }
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Phone", contact.phone))
                            Toast.makeText(context, appRes.getString(R.string.official_phone_copied), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.longPressHelp(lStr(R.string.official_copy_phone_hint))
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = lStr(R.string.official_copy_phone_hint), modifier = Modifier.size(18.dp))
                    }
                }
                if (contact.email.isNotBlank()) {
                    OutlinedButton(
                        onClick = onComposeMail,
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier
                            .heightIn(min = SmallButtonDefaults.MinHeight)
                            .testTag("official_mail_btn_${contact.id}")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("In-App Mail", maxLines = 1)
                    }
                }
                if (contact.portalUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            openInAppBrowser(contact.portalUrl, contact.designation)
                        },
                        contentPadding = SmallButtonDefaults.CompactPadding,
                        modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lStr(R.string.official_portal_btn), maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddOfficialContactSheet(
    defaultDistrict: String,
    onDismiss: () -> Unit,
    onSubmit: (
        district: String,
        level: OfficialLevel,
        designation: String,
        officerName: String,
        localBodyName: String,
        phone: String,
        email: String,
        officeAddress: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var district by rememberSaveable { mutableStateOf(defaultDistrict) }
    var showDistrictDropdown by remember { mutableStateOf(false) }
    var level by rememberSaveable { mutableStateOf(OfficialLevel.PANCHAYAT_WARD) }
    var designation by rememberSaveable { mutableStateOf("") }
    var officerName by rememberSaveable { mutableStateOf("") }
    var localBody by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val requiredMsg = lStr(R.string.official_form_required_error)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = lStr(R.string.officials_add_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Box {
                OutlinedButton(
                    onClick = { showDistrictDropdown = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${lStr(R.string.official_district_label)}: $district", maxLines = 1)
                }
                DropdownMenu(
                    expanded = showDistrictDropdown,
                    onDismissRequest = { showDistrictDropdown = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    TamilNaduOfficialsSeed.allDistricts.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d) },
                            onClick = {
                                district = d
                                showDistrictDropdown = false
                            }
                        )
                    }
                }
            }

            Text(
                text = lStr(R.string.official_level_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OfficialLevel.entries.forEach { item ->
                    FilterChip(
                        selected = level == item,
                        onClick = { level = item },
                        label = { Text(lStr(item.labelRes), maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it; formError = null },
                label = { Text(lStr(R.string.official_designation_label)) },
                placeholder = { Text(lStr(R.string.official_designation_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_official_designation")
            )
            OutlinedTextField(
                value = officerName,
                onValueChange = { officerName = it },
                label = { Text(lStr(R.string.official_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = localBody,
                onValueChange = { localBody = it },
                label = { Text(lStr(R.string.official_local_body_label)) },
                placeholder = { Text(lStr(R.string.official_local_body_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; formError = null },
                label = { Text(lStr(R.string.official_phone_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_official_phone")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(lStr(R.string.official_email_input_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(lStr(R.string.official_address_label)) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (formError != null) {
                Text(
                    text = formError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier.heightIn(min = SmallButtonDefaults.MinHeight)
                ) {
                    Text(lStr(R.string.action_cancel), maxLines = 1)
                }
                Button(
                    onClick = {
                        if (designation.trim().length < 2 || phone.trim().length < 3) {
                            formError = requiredMsg
                        } else {
                            onSubmit(district, level, designation, officerName, localBody, phone, email, address)
                        }
                    },
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = SmallButtonDefaults.MinHeight)
                        .testTag("add_official_submit_button")
                ) {
                    Text(lStr(R.string.officials_save_btn), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InAppOfficialMailDialog(
    contact: OfficialContact,
    senderName: String,
    onDismiss: () -> Unit,
    onSend: (subject: String, body: String) -> Unit
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf("Civic Waste & Environment Request — ${contact.district}") }
    var body by remember {
        mutableStateOf(
            "Respected ${contact.officerName.ifBlank { contact.designation }},\n\n" +
                "I am writing as a resident of ${contact.district} regarding civic sanitation/environmental action.\n\n" +
                "Location / Details: \n\nRegards,\n$senderName"
        )
    }

    val templates = remember(contact.district) {
        listOf(
            "Dumping" to "Urgent: Roadside Waste Dumping in ${contact.district}",
            "Pollution" to "Pollution Alert: Open Burning / Air & Water Quality in ${contact.district}",
            "Overflow Bin" to "Request to Clear Overflowing Public Dustbin",
            "Tree Drive" to "Proposal for Community Tree Planting Drive"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Mail Official In-App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "To: ${contact.designation}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = contact.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text("Quick Templates", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    templates.forEach { (label, subj) ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { subject = subj },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("official_mail_subject_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth().testTag("official_mail_body_input")
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contact.email}")).apply {
                                putExtra(Intent.EXTRA_SUBJECT, subject)
                                putExtra(Intent.EXTRA_TEXT, body)
                            }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Also Open in Email App")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(subject, body) },
                enabled = subject.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp).testTag("official_mail_send_confirm")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send In-App")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(lStr(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun SentOfficialMailsDialog(
    mails: List<OfficialMailLogItem>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Sent Official Mails (${mails.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        },
        text = {
            if (mails.isEmpty()) {
                Text(
                    "No official mails sent yet. Tap \"In-App Mail\" on any postholder to compose and track your correspondence.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    mails.forEach { mail ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(mail.subject, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "To: ${mail.designation} • ${mail.recipientEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    dateFmt.format(Date(mail.createdAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    mail.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}
