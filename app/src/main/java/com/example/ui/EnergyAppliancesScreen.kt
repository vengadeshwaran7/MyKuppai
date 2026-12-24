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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.runtime.mutableStateMapOf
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

private data class EnergyApplianceSpec(
    val id: String,
    val name: String,
    val category: String,
    val ratingBadge: String,
    val oldWattage: String,
    val ecoWattage: String,
    val kwhSavedYear: Int,
    val rupeeSavedYear: Int,
    val co2SavedKgYear: Int,
    val priceInr: Int
)

private val ENERGY_APPLIANCES_CATALOG = listOf(
    EnergyApplianceSpec("app_bldc_fan", "BLDC 5-Star Ceiling Fan (Remote)", "Cooling", "BEE 5★ BLDC", "75W Old", "28W BLDC", 145, 1160, 104, 2499),
    EnergyApplianceSpec("app_led_pack", "Ultra-Efficient 9W LED Bulb (4-Pack)", "Lighting", "110 lm/W", "240W Incand.", "36W Total", 295, 2360, 211, 399),
    EnergyApplianceSpec("app_inverter_ac", "1.5 Ton 5-Star Dual-Inverter AC", "Cooling", "ISEER 5.2", "1850W Fixed", "980W Variable", 640, 5120, 458, 34990),
    EnergyApplianceSpec("app_solar_heater", "150L Evacuated-Tube Solar Geyser", "Solar", "Zero Grid", "2000W Rod", "0W Solar", 1100, 8800, 788, 18500),
    EnergyApplianceSpec("app_fridge", "260L 5-Star Digital Inverter Fridge", "Kitchen", "BEE 5★", "280 kWh/yr", "152 kWh/yr", 128, 1024, 92, 22490),
    EnergyApplianceSpec("app_induction", "2000W Eco-Timer Induction Cooktop", "Kitchen", "84% Thermal Eff", "LPG Gas", "Auto-Cutoff", 210, 2400, 185, 2199),
    EnergyApplianceSpec("app_solar_light", "Solar Motion Garden / Gate Floodlight", "Solar", "LiFePO4 3Y", "40W Grid", "0W Solar", 175, 1400, 125, 1199),
    EnergyApplianceSpec("app_smart_strip", "Smart Wi-Fi Standby-Killer Power Strip", "Lighting", "Auto Off", "45W Phantom", "1W Idle", 95, 760, 68, 1299)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EnergyAppliancesScreen(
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
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val cartQuantities = remember { mutableStateMapOf<String, Int>() }
    var directBuyItem by remember { mutableStateOf<EnergyApplianceSpec?>(null) }
    var showCartCheckout by remember { mutableStateOf(false) }

    val applianceOrders = remember(state.inAppOrders) {
        state.inAppOrders.filter { it.orderType == "APPLIANCE" }
    }

    val cartTotalInr = ENERGY_APPLIANCES_CATALOG.sumOf { (cartQuantities[it.id] ?: 0) * it.priceInr }
    val cartItemsCount = cartQuantities.values.sum()
    val cartAnnualBillSaved = ENERGY_APPLIANCES_CATALOG.sumOf { (cartQuantities[it.id] ?: 0) * it.rupeeSavedYear }
    val cartAnnualCo2Saved = ENERGY_APPLIANCES_CATALOG.sumOf { (cartQuantities[it.id] ?: 0) * it.co2SavedKgYear }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("energy_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = lStr(R.string.action_cancel))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lStr(R.string.energy_appliances_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(lStr(R.string.energy_appliances_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, modifier = Modifier.testTag("energy_tab_catalog"), text = { Text("Appliances (${ENERGY_APPLIANCES_CATALOG.size})") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, modifier = Modifier.testTag("energy_tab_orders"), text = { Text("My Purchases (${applianceOrders.size})") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF104926)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF64E39B))
                                    Text("Annual Household Savings Estimator", style = MaterialTheme.typography.titleSmall, color = Color(0xFF64E39B), fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = if (cartItemsCount > 0) "Cart saves ₹$cartAnnualBillSaved/yr • $cartAnnualCo2Saved kg CO₂/yr"
                                    else "Upgrade to BLDC & BEE 5-Star gear to cut electricity bills by up to 62%.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "Cooling", "Lighting", "Kitchen", "Solar").forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    val filtered = ENERGY_APPLIANCES_CATALOG.filter { selectedCategory == "All" || it.category == selectedCategory }
                    items(filtered, key = { it.id }) { app ->
                        val qty = cartQuantities[app.id] ?: 0
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().testTag("appliance_card_${app.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text("${app.oldWattage} → ${app.ecoWattage} • Saves ${app.kwhSavedYear} kWh/yr", style = MaterialTheme.typography.bodySmall, color = Color(0xFF059669), fontWeight = FontWeight.SemiBold)
                                    }
                                    Surface(color = Color(0xFF104926).copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                                        Text(app.ratingBadge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF104926), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Text("Bill Savings: ₹${app.rupeeSavedYear}/yr • CO₂ Cut: ${app.co2SavedKgYear} kg/yr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("₹${app.priceInr}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFF104926), modifier = Modifier.weight(1f))
                                    OutlinedButton(
                                        onClick = { cartQuantities[app.id] = qty + 1 },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("appliance_add_cart_${app.id}")
                                    ) {
                                        Text(if (qty > 0) "In Cart ($qty) +" else "+ Add to Cart")
                                    }
                                    Button(
                                        onClick = { directBuyItem = app },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("appliance_buy_${app.id}")
                                    ) {
                                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Buy In-App")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (applianceOrders.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("No appliance purchases yet. Select any 5-Star BLDC or Solar appliance to buy directly inside the app.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(applianceOrders, key = { it.id }) { order ->
                            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth().testTag("appliance_order_card_${order.id}")) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF059669))
                                        Text("Confirmed • ₹${order.totalInr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF059669))
                                    }
                                    Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${order.deliveryAddress} • ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (activeTab == 0 && cartItemsCount > 0) {
                Surface(shadowElevation = 8.dp, color = Color(0xFF104926), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("$cartItemsCount items • ₹$cartTotalInr", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text("Saves ₹$cartAnnualBillSaved/yr", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64E39B))
                        }
                        Button(
                            onClick = { showCartCheckout = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF64E39B), contentColor = Color(0xFF104926)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("energy_cart_checkout_btn")
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Checkout In-App", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    val activeCheckoutSummary: Pair<String, Int>? = when {
        directBuyItem != null -> (directBuyItem!!.name to directBuyItem!!.priceInr)
        showCartCheckout && cartItemsCount > 0 -> {
            val summary = ENERGY_APPLIANCES_CATALOG.mapNotNull { app ->
                val q = cartQuantities[app.id] ?: 0
                if (q > 0) "${q}x ${app.name}" else null
            }.joinToString(", ")
            summary to cartTotalInr
        }
        else -> null
    }

    activeCheckoutSummary?.let { (summary, total) ->
        var addr by remember { mutableStateOf(defaultAddress.ifBlank { "Anna Nagar, Chennai" }) }
        var pay by remember { mutableStateOf("UPI / GPay") }
        AlertDialog(
            onDismissRequest = {
                directBuyItem = null
                showCartCheckout = false
            },
            title = { Text("In-App Appliance Purchase", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Total: ₹$total", style = MaterialTheme.typography.titleMedium, color = Color(0xFF059669), fontWeight = FontWeight.ExtraBold)
                    OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("Delivery Address") }, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI / GPay", "No-Cost EMI", "Pay on Delivery").forEach { pm ->
                            FilterChip(selected = pay == pm, onClick = { pay = pm }, label = { Text(pm) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SuperAppExtendedStore.placeInAppOrder(
                            context = context,
                            orderType = "APPLIANCE",
                            itemsSummary = summary,
                            totalInr = total,
                            paymentMethod = pay,
                            deliveryAddress = addr
                        )
                        if (showCartCheckout) cartQuantities.clear()
                        directBuyItem = null
                        showCartCheckout = false
                        activeTab = 1
                        scope.launch { snackbarHostState.showSnackbar("Energy-saving order confirmed in-app!") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_appliance_purchase_btn")
                ) { Text("Confirm Order") }
            },
            dismissButton = {
                TextButton(onClick = {
                    directBuyItem = null
                    showCartCheckout = false
                }) { Text(lStr(R.string.action_cancel)) }
            }
        )
    }
}
