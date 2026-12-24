package com.example.ui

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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EmailPresetRecipient(val label: String, val name: String, val email: String, val designation: String)

private val PRESET_RECIPIENTS = listOf(
    EmailPresetRecipient("MoEFCC", "Ministry of Environment & Forest", "secy-moef@nic.in", "Union Ministry Desk"),
    EmailPresetRecipient("TNPCB", "TN Pollution Control Board", "grievance@tnpcb.gov.in", "Member Secretary"),
    EmailPresetRecipient("GCC Chennai", "Greater Chennai Corporation", "commissioner@chennaicorporation.gov.in", "Municipal Commissioner"),
    EmailPresetRecipient("UNEP", "UN Environment Programme", "unep-info@un.org", "Global Environment Desk")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InAppEmailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val state by SuperAppExtendedStore.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { SuperAppExtendedStore.ensureLoaded(context) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var toEmail by rememberSaveable { mutableStateOf("grievance@tnpcb.gov.in") }
    var recipientName by rememberSaveable { mutableStateOf("TN Pollution Control Board") }
    var designation by rememberSaveable { mutableStateOf("Member Secretary") }
    var ccEmail by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var lastSentReceipt by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("in_app_email_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.in_app_email_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.in_app_email_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, modifier = Modifier.testTag("email_tab_compose"), text = { Text("Compose Email") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, modifier = Modifier.testTag("email_tab_sent"), text = { Text("Sent Mails (${state.sentMails.size})") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    lastSentReceipt?.let { receipt ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF059669).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFF059669)),
                                modifier = Modifier.fillMaxWidth().testTag("email_sent_receipt_banner")
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF059669))
                                    Text(receipt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Quick Official Recipients:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PRESET_RECIPIENTS.forEach { preset ->
                                    FilterChip(
                                        selected = toEmail == preset.email,
                                        onClick = {
                                            toEmail = preset.email
                                            recipientName = preset.name
                                            designation = preset.designation
                                        },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("One-Tap Templates:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        subject = "Urgent: Open Waste Burning & Dumping Action Needed"
                                        body = "Respected Sir/Madam,\n\nWe wish to report open waste burning and unsegregated dumping in our ward. Kindly dispatch enforcement & clear the spot.\n\nSent via NammaKuppai Civic App."
                                    },
                                    label = { Text("Dumping / Burning") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        subject = "Citizen Charter: 4-Bin Door Segregation & GPS Tracking"
                                        body = "Respected Authority,\n\nOur ward residents request 4-type household dustbin distribution and public GPS tracking of Kuppai Vandi vehicles.\n\nRegards,\nNammaKuppai Citizens"
                                    },
                                    label = { Text("4-Bin & Van GPS") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        subject = "Environmental Protest Notice & Policy Demands"
                                        body = "Respected Official,\n\nThis letter submits our collective peaceful citizen petition protecting local wetlands, clean air, and worker safety.\n\nSincerely,\nNammaKuppai Coalition"
                                    },
                                    label = { Text("Protest & Petition") }
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF104926).copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = toEmail,
                                    onValueChange = { toEmail = it },
                                    label = { Text("To Email *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("email_to_input")
                                )
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("Recipient / Office Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = ccEmail,
                                    onValueChange = { ccEmail = it },
                                    label = { Text("CC Email (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = subject,
                                    onValueChange = { subject = it },
                                    label = { Text("Subject *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("email_subject_input")
                                )
                                OutlinedTextField(
                                    value = body,
                                    onValueChange = { body = it },
                                    label = { Text("Email Message *") },
                                    minLines = 5,
                                    modifier = Modifier.fillMaxWidth().testTag("email_body_input")
                                )
                                Button(
                                    onClick = {
                                        if (toEmail.isBlank() || subject.isBlank() || body.isBlank()) {
                                            scope.launch { snackbarHostState.showSnackbar("Enter recipient email, subject, and message.") }
                                        } else {
                                            SuperAppExtendedStore.logOfficialMail(
                                                context = context,
                                                recipientName = recipientName,
                                                email = toEmail,
                                                designation = designation,
                                                subject = subject,
                                                body = body,
                                                ccEmail = ccEmail
                                            )
                                            lastSentReceipt = "Email sent & archived inside NammaKuppai to $toEmail"
                                            subject = ""
                                            body = ""
                                            scope.launch { snackbarHostState.showSnackbar("Email sent in-app and saved to Sent Mails!") }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("email_send_in_app_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send Email In-App", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val mailtoUri = Uri.parse("mailto:${Uri.encode(toEmail)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
                                        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
                                            if (ccEmail.isNotBlank()) putExtra(Intent.EXTRA_CC, arrayOf(ccEmail.trim()))
                                        }
                                        val launched = runCatching { context.startActivity(intent) }.isSuccess
                                        if (!launched) {
                                            scope.launch { snackbarHostState.showSnackbar("No external email app found — use 'Send Email In-App' above!") }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Also Dispatch via Device Mail App")
                                }
                            }
                        }
                    }
                } else {
                    if (state.sentMails.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No emails sent yet. Compose an email to contact officials, ministries, or pollution boards right inside NammaKuppai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(state.sentMails, key = { it.id }) { mail ->
                            val dateStr = remember(mail.createdAtMillis) {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(mail.createdAtMillis))
                            }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().testTag("sent_mail_card_${mail.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = Color(0xFF059669))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mail.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("To: ${mail.recipientName} <${mail.recipientEmail}>", style = MaterialTheme.typography.labelSmall, color = Color(0xFF059669))
                                            if (mail.ccEmail.isNotBlank()) {
                                                Text("CC: ${mail.ccEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(onClick = { SuperAppExtendedStore.deleteOfficialMail(context, mail.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = lStr(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Text(mail.body, style = MaterialTheme.typography.bodySmall)
                                    Text("Sent inside app • $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}
