package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.data.local.LocalSuperAppStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.lStr

private val ForestGreen = Color(0xFF104926)
private val MintGreen = Color(0xFF64E39B)
private val EmeraldGreen = Color(0xFF059669)

/**
 * Role Entry / Switcher Screen with prominent Google Sign-In for Cloud Sync,
 * live calling & Supervisor access, plus 1-tap Citizen, Worker & Admin entry.
 */
@Composable
fun LoginScreen(
    currentLanguage: AppLanguage,
    onOpenLanguagePicker: () -> Unit,
    onReplayBranding: () -> Unit = {},
    onSelectCitizen: () -> Unit = {},
    onSelectWorker: (workerId: String) -> Unit = {},
    onSelectAdmin: () -> Unit = {},
    onAuthSuccess: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snap = remember { LocalSuperAppStore.ensureLoaded(context) }
    var showWorkerPinDialog by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ForestGreen.copy(alpha = 0.12f),
                        MaterialTheme.colorScheme.background,
                        MintGreen.copy(alpha = 0.08f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lStr(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ForestGreen
                )
                FilledTonalButton(
                    onClick = onOpenLanguagePicker,
                    contentPadding = SmallButtonDefaults.ContentPadding,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .longPressHelp(lStr(R.string.help_lp_language))
                        .testTag("login_language_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = lStr(R.string.choose_language),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(currentLanguage.badge, style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(ForestGreen)
                    .border(
                        width = 3.dp,
                        color = MintGreen,
                        shape = CircleShape
                    )
                    .clickable { onReplayBranding() }
                    .testTag("login_brand_emblem"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_splash_logo_1797566960069),
                    contentDescription = lStr(R.string.brand_splash_logo_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = lStr(R.string.role_entry_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = lStr(R.string.role_entry_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Prominent Google Sign-In Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_google_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = lStr(R.string.login_google_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = lStr(R.string.login_google_card_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (authError != null) {
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("login_google_error_text")
                        )
                    }
                    GoogleSignInButton(
                        onAuthSuccess = {
                            authError = null
                            onSelectCitizen()
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            authError = msg
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text(
                    text = lStr(R.string.login_or_direct_role),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            RoleEntryCard(
                icon = Icons.Rounded.Groups,
                accentColor = EmeraldGreen,
                title = lStr(R.string.role_citizen_title),
                subtitle = lStr(R.string.role_citizen_subtitle),
                badge = lStr(R.string.role_citizen_badge),
                testTag = "role_card_citizen",
                helpText = lStr(R.string.role_citizen_subtitle),
                onClick = {
                    onSelectCitizen()
                    onAuthSuccess()
                }
            )

            RoleEntryCard(
                icon = Icons.Rounded.CleaningServices,
                accentColor = Color(0xFF0F766E),
                title = lStr(R.string.role_worker_title),
                subtitle = lStr(R.string.role_worker_subtitle),
                badge = lStr(R.string.role_worker_badge),
                testTag = "role_card_worker",
                helpText = lStr(R.string.role_worker_subtitle),
                onClick = { showWorkerPinDialog = true }
            )

            RoleEntryCard(
                icon = Icons.Rounded.AdminPanelSettings,
                accentColor = ForestGreen,
                title = lStr(R.string.role_admin_title),
                subtitle = lStr(R.string.role_admin_subtitle),
                badge = lStr(R.string.role_admin_badge),
                testTag = "role_card_admin",
                helpText = lStr(R.string.role_admin_subtitle),
                onClick = onSelectAdmin
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lStr(R.string.role_no_signin_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showWorkerPinDialog) {
        var code by remember { mutableStateOf("NK-101") }
        var pin by remember { mutableStateOf("1234") }
        var pinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showWorkerPinDialog = false },
            icon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = EmeraldGreen) },
            title = { Text(lStr(R.string.worker_login_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = lStr(R.string.worker_login_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it; pinError = null },
                        label = { Text(lStr(R.string.worker_id_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worker_id_input")
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it; pinError = null },
                        label = { Text(lStr(R.string.worker_pin_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worker_pin_input")
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = lStr(R.string.worker_demo_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matched = LocalSuperAppStore.authenticateWorker(context, code, pin)
                        if (matched != null) {
                            showWorkerPinDialog = false
                            onSelectWorker(matched.id)
                        } else {
                            pinError = "Invalid Worker ID or PIN. Try NK-101 / 1234"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("worker_pin_submit_button")
                ) {
                    Text(lStr(R.string.worker_login_enter))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val fallback = snap.workers.firstOrNull()
                        showWorkerPinDialog = false
                        if (fallback != null) {
                            LocalSuperAppStore.setActiveWorker(context, fallback.id)
                            onSelectWorker(fallback.id)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(lStr(R.string.worker_quick_demo_btn))
                }
            }
        )
    }
}

@Composable
private fun RoleEntryCard(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String,
    badge: String,
    testTag: String,
    helpText: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .longPressHelp(helpText)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
