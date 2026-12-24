package com.example.ui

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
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
import com.example.data.local.HouseholdBinAuditItem
import com.example.data.local.SuperAppExtendedStore
import com.example.ui.i18n.lStr
import kotlinx.coroutines.launch

private data class BinTypeSpec(
    val index: Int,
    val title: String,
    val tamilTitle: String,
    val color: Color,
    val priceInr: Int,
    val examples: String
)

private val FOUR_BIN_SPECS = listOf(
    BinTypeSpec(0, "Wet / Organic Bin", "பச்சை (ஈரக் குப்பை)", Color(0xFF15803D), 149, "Kitchen waste, peels, leftovers, flowers"),
    BinTypeSpec(1, "Dry / Recyclable Bin", "நீலம் (உலர் குப்பை)", Color(0xFF1D4ED8), 149, "Plastic, paper, cardboard, tins, glass"),
    BinTypeSpec(2, "Domestic Hazard Bin", "மஞ்சள் (அபாயக் குப்பை)", Color(0xFFD97706), 129, "Sanitary, diapers, expired meds, bandages"),
    BinTypeSpec(3, "E-Waste / Reject Bin", "சிவப்பு (மின்-கழிவு)", Color(0xFFB91C1C), 129, "Batteries, bulbs, cables, broken chargers")
)

private data class PendingBinCheckout(
    val itemsSummary: String,
    val totalInr: Int,
    val defaultAddress: String,
    val auditIdToComplete: String?
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HouseholdFourBinScreen(
    defaultAddress: String,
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
    var houseLabel by rememberSaveable { mutableStateOf("") }
    var wardLabel by rememberSaveable { mutableStateOf(defaultAddress.ifBlank { "Ward 14 • Anna Nagar" }) }
    var residentName by rememberSaveable { mutableStateOf("") }
    var hasWet by rememberSaveable { mutableStateOf(true) }
    var hasDry by rememberSaveable { mutableStateOf(true) }
    var hasHazard by rememberSaveable { mutableStateOf(false) }
    var hasEwaste by rememberSaveable { mutableStateOf(false) }

    var checkoutTarget by remember { mutableStateOf<PendingBinCheckout?>(null) }

    val formMissingSpecs = remember(hasWet, hasDry, hasHazard, hasEwaste) {
        FOUR_BIN_SPECS.filter { spec ->
            when (spec.index) {
                0 -> !hasWet
                1 -> !hasDry
                2 -> !hasHazard
                else -> !hasEwaste
            }
        }
    }
    val formMissingPrice = formMissingSpecs.sumOf { it.priceInr }

    val dustbinOrders = remember(state.inAppOrders) {
        state.inAppOrders.filter { it.orderType == "DUSTBIN_KIT" }
    }

    fun missingBinsForAudit(audit: HouseholdBinAuditItem): List<BinTypeSpec> = FOUR_BIN_SPECS.filter { spec ->
        when (spec.index) {
            0 -> !audit.hasWetBin
            1 -> !audit.hasDryBin
            2 -> !audit.hasHazardBin
            else -> !audit.hasEwasteBin
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("household_bins_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.household_bins_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.household_bins_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, modifier = Modifier.testTag("bins_tab_check"), text = { Text("Door Check (${state.householdAudits.size})") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, modifier = Modifier.testTag("bins_tab_orders"), text = { Text("In-App Orders (${dustbinOrders.size})") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("household_bins_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    // 4 Required Household Dustbins Legend
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF104926).copy(alpha = 0.08f)),
                            border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Mandatory 4 Dustbins Per House (வீட்டுக்கு 4 வகை தொட்டிகள்)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                FOUR_BIN_SPECS.forEach { spec ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = spec.color, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${spec.title} • ${spec.tamilTitle}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = spec.color)
                                            Text(spec.examples, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("₹${spec.priceInr}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        checkoutTarget = PendingBinCheckout(
                                            itemsSummary = "Complete 4-Bin Combo Set (Wet + Dry + Hazard + E-Waste)",
                                            totalInr = 499,
                                            defaultAddress = wardLabel,
                                            auditIdToComplete = null
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("buy_complete_4bin_combo_btn")
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(lStr(R.string.household_bins_buy_kit), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Door-to-Door Check Composer
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().testTag("door_check_form_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF104926))
                                    Text("Check a House / Door-to-Door Audit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = houseLabel,
                                    onValueChange = { houseLabel = it },
                                    label = { Text("Door No. & Street *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("door_house_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = wardLabel,
                                        onValueChange = { wardLabel = it },
                                        label = { Text("Ward / Area") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = residentName,
                                        onValueChange = { residentName = it },
                                        label = { Text("Resident Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text("Tap bins available in this house:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(selected = hasWet, onClick = { hasWet = !hasWet }, label = { Text(if (hasWet) "✓ Wet (Green)" else "✕ Wet Missing") }, modifier = Modifier.testTag("toggle_form_wet"))
                                    FilterChip(selected = hasDry, onClick = { hasDry = !hasDry }, label = { Text(if (hasDry) "✓ Dry (Blue)" else "✕ Dry Missing") }, modifier = Modifier.testTag("toggle_form_dry"))
                                    FilterChip(selected = hasHazard, onClick = { hasHazard = !hasHazard }, label = { Text(if (hasHazard) "✓ Hazard (Yellow)" else "✕ Hazard Missing") }, modifier = Modifier.testTag("toggle_form_hazard"))
                                    FilterChip(selected = hasEwaste, onClick = { hasEwaste = !hasEwaste }, label = { Text(if (hasEwaste) "✓ E-Waste (Red)" else "✕ E-Waste Missing") }, modifier = Modifier.testTag("toggle_form_ewaste"))
                                }

                                Button(
                                    onClick = {
                                        SuperAppExtendedStore.recordHouseholdBinAudit(
                                            context = context,
                                            houseLabel = houseLabel,
                                            ward = wardLabel,
                                            residentName = residentName,
                                            hasWetBin = hasWet,
                                            hasDryBin = hasDry,
                                            hasHazardBin = hasHazard,
                                            hasEwasteBin = hasEwaste
                                        )
                                        houseLabel = ""
                                        residentName = ""
                                        scope.launch { snackbarHostState.showSnackbar("Door audit saved!") }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF104926)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_door_check_btn")
                                ) {
                                    Text("Save Door Check", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (formMissingSpecs.isNotEmpty()) {
                        item {
                            Button(
                                onClick = {
                                    val summary = formMissingSpecs.joinToString(" + ") { it.title }
                                    checkoutTarget = PendingBinCheckout(
                                        itemsSummary = summary,
                                        totalInr = formMissingPrice,
                                        defaultAddress = if (houseLabel.isNotBlank()) "$houseLabel, $wardLabel" else wardLabel,
                                        auditIdToComplete = null
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706), contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("one_tap_buy_missing_bins_btn")
                            ) {
                                Icon(Icons.Rounded.ShoppingBag, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("${lStr(R.string.household_bins_one_tap_buy)} (${formMissingSpecs.size} bins • ₹$formMissingPrice)", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // Audited Households List
                    item {
                        Text("Checked Households (${state.householdAudits.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    items(state.householdAudits, key = { it.id }) { audit ->
                        val missingSpecs = missingBinsForAudit(audit)
                        val missingTotal = missingSpecs.sumOf { it.priceInr }
                        val allFourPresent = missingSpecs.isEmpty()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (allFourPresent) Color(0xFF059669) else Color(0xFFD97706)),
                            modifier = Modifier.fillMaxWidth().testTag("household_audit_card_${audit.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(audit.houseLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                        Text("${audit.ward} • ${audit.residentName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        color = (if (allFourPresent) Color(0xFF059669) else Color(0xFFD97706)).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (allFourPresent) "4/4 Complete ✓" else "${audit.missingCount} Missing",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (allFourPresent) Color(0xFF059669) else Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val flags = listOf(audit.hasWetBin, audit.hasDryBin, audit.hasHazardBin, audit.hasEwasteBin)
                                    FOUR_BIN_SPECS.forEachIndexed { idx, spec ->
                                        val ok = flags[idx]
                                        FilterChip(
                                            selected = ok,
                                            onClick = { SuperAppExtendedStore.toggleHouseholdBinFlag(context, audit.id, idx) },
                                            label = { Text(if (ok) "✓ ${spec.title.substringBefore(" ")}" else "✕ ${spec.title.substringBefore(" ")}") }
                                        )
                                    }
                                }
                                if (missingSpecs.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            checkoutTarget = PendingBinCheckout(
                                                itemsSummary = "${missingSpecs.joinToString(" + ") { it.title }} for ${audit.houseLabel}",
                                                totalInr = missingTotal,
                                                defaultAddress = "${audit.houseLabel}, ${audit.ward}",
                                                auditIdToComplete = audit.id
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("audit_one_tap_buy_${audit.id}")
                                    ) {
                                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("1-Tap Buy ${missingSpecs.size} Missing Bins In-App (₹$missingTotal)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (dustbinOrders.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No dustbin orders placed yet. Use the 1-Tap Buy Missing Bins button in Door Check to equip houses instantly!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(dustbinOrders, key = { it.id }) { order ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("bin_order_card_${order.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF059669))
                                        Text("Order ${order.status} • ₹${order.totalInr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF059669))
                                    }
                                    Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Deliver to: ${order.deliveryAddress} • Payment: ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    checkoutTarget?.let { target ->
        var address by remember(target) { mutableStateOf(target.defaultAddress) }
        var paymentMethod by remember { mutableStateOf("UPI / GPay") }
        AlertDialog(
            onDismissRequest = { checkoutTarget = null },
            title = { Text("In-App Dustbin Checkout", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(target.itemsSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Total Payable: ₹${target.totalInr}", style = MaterialTheme.typography.titleMedium, color = Color(0xFF059669), fontWeight = FontWeight.ExtraBold)
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Delivery Door / Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Payment Mode:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI / GPay", "Pay on Delivery", "Eco-Points").forEach { pm ->
                            FilterChip(selected = paymentMethod == pm, onClick = { paymentMethod = pm }, label = { Text(pm) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SuperAppExtendedStore.placeInAppOrder(
                            context = context,
                            orderType = "DUSTBIN_KIT",
                            itemsSummary = target.itemsSummary,
                            totalInr = target.totalInr,
                            paymentMethod = paymentMethod,
                            deliveryAddress = address,
                            markAuditIdComplete = target.auditIdToComplete
                        )
                        checkoutTarget = null
                        activeTab = 1
                        scope.launch { snackbarHostState.showSnackbar("Dustbins purchased in-app! Order confirmed.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_bin_purchase_btn")
                ) { Text("Confirm In-App Purchase") }
            },
            dismissButton = { TextButton(onClick = { checkoutTarget = null }) { Text(lStr(R.string.action_cancel)) } }
        )
    }
}
