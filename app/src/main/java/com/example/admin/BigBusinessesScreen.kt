package com.example.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BigBusiness
import com.example.model.BusinessSector
import com.example.model.ComplianceStatus
import com.example.model.CreditListingStatus
import com.example.model.CreditListingType
import com.example.model.GreenCreditListing
import com.example.model.GreenCreditMath
import com.example.model.GreenCreditTrade
import com.example.model.NeighborhoodZone
import com.example.ui.i18n.lStr
import com.example.ui.sectorIcon
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BigBusinessesScreen(
    businesses: List<BigBusiness>,
    listings: List<GreenCreditListing>,
    trades: List<GreenCreditTrade>,
    onSaveBusiness: (
        existingId: String?,
        name: String,
        sector: BusinessSector,
        registrationCode: String,
        contactPerson: String,
        phone: String,
        email: String,
        zone: NeighborhoodZone,
        address: String,
        dailyWasteKg: Double,
        floorAreaSqm: Double,
        complianceStatus: ComplianceStatus,
        creditsTarget: Int,
        notes: String,
        active: Boolean
    ) -> Unit,
    onDeleteBusiness: (String) -> Unit,
    onPostCorporateBuyOrder: (business: BigBusiness, amount: Int, pricePerCreditInr: Double, note: String) -> Unit,
    onBuyListingForBusiness: (listing: GreenCreditListing, business: BigBusiness) -> Unit,
    onCancelListing: (String) -> Unit,
    onSettleTrade: (GreenCreditTrade) -> Unit,
    onRetireTrade: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSector by rememberSaveable { mutableStateOf<String?>(null) }

    var editingBusiness by remember { mutableStateOf<BigBusiness?>(null) }
    var showBusinessDialog by rememberSaveable { mutableStateOf(false) }
    var deletingBusiness by remember { mutableStateOf<BigBusiness?>(null) }
    var buyOrderBusiness by remember { mutableStateOf<BigBusiness?>(null) }
    var purchasingListing by remember { mutableStateOf<GreenCreditListing?>(null) }

    val totalBusinesses = businesses.size
    val bulkCount = remember(businesses) {
        businesses.count { GreenCreditMath.isBulkWasteGenerator(it.dailyWasteKg, it.floorAreaSqm) }
    }
    val totalDailyWasteKg = remember(businesses) { businesses.sumOf { it.dailyWasteKg } }
    val totalCreditsHeld = remember(businesses) { businesses.sumOf { it.greenCreditsHeld } }

    val filteredBusinesses = remember(businesses, searchQuery, selectedSector) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        businesses.filter { biz ->
            val matchSector = selectedSector == null || biz.sector == selectedSector
            val matchQuery = q.isBlank() ||
                biz.name.lowercase(Locale.getDefault()).contains(q) ||
                biz.registrationCode.lowercase(Locale.getDefault()).contains(q) ||
                biz.contactPerson.lowercase(Locale.getDefault()).contains(q)
            matchSector && matchQuery
        }
    }

    val openSellOffers = remember(listings) {
        listings.filter {
            it.status == CreditListingStatus.OPEN.id && it.listingType == CreditListingType.SELL.id
        }
    }
    val openBuyOrders = remember(listings) {
        listings.filter {
            it.status == CreditListingStatus.OPEN.id && it.listingType == CreditListingType.BUY.id
        }
    }
    val totalTradeVolume = remember(trades) { trades.sumOf { it.totalPriceInr } }
    val totalCreditsTraded = remember(trades) { trades.sumOf { it.creditsAmount } }
    val pendingTrades = remember(trades) { trades.filter { it.status == "PENDING_SETTLEMENT" } }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = subTab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text(lStr(R.string.biz_tab_registry, totalBusinesses), maxLines = 1) },
                modifier = Modifier.testTag("admin_biz_tab_registry")
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text(lStr(R.string.biz_tab_market, openSellOffers.size + pendingTrades.size), maxLines = 1) },
                modifier = Modifier.testTag("admin_biz_tab_market")
            )
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // Real-time KPI summary strip
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BizKpiCard(
                                label = lStr(R.string.biz_kpi_total),
                                value = "$totalBusinesses",
                                accent = AdminNavyPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            BizKpiCard(
                                label = lStr(R.string.biz_kpi_bulk),
                                value = "$bulkCount",
                                accent = AdminCrimsonUrgent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BizKpiCard(
                                label = lStr(R.string.biz_kpi_daily_waste),
                                value = "${String.format(Locale.US, "%.0f", totalDailyWasteKg)} kg",
                                accent = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            BizKpiCard(
                                label = lStr(R.string.biz_kpi_credits_held),
                                value = "$totalCreditsHeld GC",
                                accent = AdminEmeraldOps,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(lStr(R.string.biz_search_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                editingBusiness = null
                                showBusinessDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminNavyPrimary),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("admin_add_business_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(lStr(R.string.biz_add_short))
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSector == null,
                                onClick = { selectedSector = null },
                                label = { Text(lStr(R.string.gc_filter_all)) }
                            )
                        }
                        items(BusinessSector.entries) { sec ->
                            FilterChip(
                                selected = selectedSector == sec.id,
                                onClick = { selectedSector = if (selectedSector == sec.id) null else sec.id },
                                label = { Text(lStr(sec.labelRes)) }
                            )
                        }
                    }
                }

                if (filteredBusinesses.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.Business, contentDescription = null, tint = AdminNavyPrimary, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(lStr(R.string.biz_empty_title), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    lStr(R.string.biz_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredBusinesses, key = { it.id }) { biz ->
                        AdminBusinessCard(
                            biz = biz,
                            onEdit = {
                                editingBusiness = biz
                                showBusinessDialog = true
                            },
                            onDelete = { deletingBusiness = biz },
                            onPostBuyOrder = { buyOrderBusiness = biz }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BizKpiCard(
                            label = lStr(R.string.biz_market_traded_gc),
                            value = "$totalCreditsTraded GC",
                            accent = AdminEmeraldOps,
                            modifier = Modifier.weight(1f)
                        )
                        BizKpiCard(
                            label = lStr(R.string.biz_market_volume_inr),
                            value = "₹${String.format(Locale.US, "%.0f", totalTradeVolume)}",
                            accent = AdminNavyPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (pendingTrades.isNotEmpty()) {
                    item {
                        Text(
                            text = lStr(R.string.biz_pending_settlement_hdr, pendingTrades.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminCrimsonUrgent
                        )
                    }
                    items(pendingTrades, key = { it.id }) { trade ->
                        AdminTradeRow(
                            trade = trade,
                            onSettle = { onSettleTrade(trade) },
                            onRetire = { onRetireTrade(trade.id) }
                        )
                    }
                }

                item {
                    Text(
                        text = lStr(R.string.biz_citizen_sell_offers_hdr, openSellOffers.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (openSellOffers.isEmpty()) {
                    item {
                        Text(
                            text = lStr(R.string.biz_no_open_offers),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(openSellOffers, key = { it.id }) { offer ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(offer.sellerName, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${offer.creditsAmount} GC @ ₹${String.format(Locale.US, "%.2f", offer.pricePerCreditInr)} = ₹${String.format(Locale.US, "%.2f", offer.totalPriceInr)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { purchasingListing = offer },
                                    enabled = businesses.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(lStr(R.string.biz_buy_for_biz))
                                }
                            }
                        }
                    }
                }

                if (openBuyOrders.isNotEmpty()) {
                    item {
                        Text(
                            text = lStr(R.string.biz_open_buy_orders_hdr, openBuyOrders.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    items(openBuyOrders, key = { it.id }) { order ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.businessName.ifBlank { order.sellerName }, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${order.creditsAmount} GC @ ₹${String.format(Locale.US, "%.2f", order.pricePerCreditInr)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCancelListing(order.id) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(lStr(R.string.action_cancel))
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = lStr(R.string.biz_all_trades_hdr, trades.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                if (trades.isEmpty()) {
                    item {
                        Text(
                            text = lStr(R.string.gc_empty_trades_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(trades.filter { it.status != "PENDING_SETTLEMENT" }, key = { it.id }) { trade ->
                        AdminTradeRow(
                            trade = trade,
                            onSettle = { onSettleTrade(trade) },
                            onRetire = { onRetireTrade(trade.id) }
                        )
                    }
                }
            }
        }
    }

    if (showBusinessDialog) {
        BusinessEditorDialog(
            existing = editingBusiness,
            onDismiss = { showBusinessDialog = false },
            onSave = { name, sector, code, contact, phone, email, zone, addr, waste, area, status, target, notes, active ->
                showBusinessDialog = false
                onSaveBusiness(editingBusiness?.id, name, sector, code, contact, phone, email, zone, addr, waste, area, status, target, notes, active)
            }
        )
    }

    deletingBusiness?.let { biz ->
        AlertDialog(
            onDismissRequest = { deletingBusiness = null },
            title = { Text(lStr(R.string.biz_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(lStr(R.string.biz_delete_body, biz.name)) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = biz.id
                        deletingBusiness = null
                        onDeleteBusiness(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminCrimsonUrgent)
                ) {
                    Text(lStr(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBusiness = null }) { Text(lStr(R.string.action_cancel)) }
            }
        )
    }

    buyOrderBusiness?.let { biz ->
        PostBuyOrderDialog(
            business = biz,
            onDismiss = { buyOrderBusiness = null },
            onPost = { amount, price, note ->
                buyOrderBusiness = null
                onPostCorporateBuyOrder(biz, amount, price, note)
            }
        )
    }

    purchasingListing?.let { offer ->
        SelectBusinessForPurchaseDialog(
            offer = offer,
            businesses = businesses,
            onDismiss = { purchasingListing = null },
            onSelect = { biz ->
                purchasingListing = null
                onBuyListingForBusiness(offer, biz)
            }
        )
    }
}

@Composable
private fun BizKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminBusinessCard(
    biz: BigBusiness,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPostBuyOrder: () -> Unit
) {
    val sector = BusinessSector.fromRaw(biz.sector)
    val status = ComplianceStatus.fromRaw(biz.complianceStatus)
    val zone = NeighborhoodZone.fromRaw(biz.zoneId)
    val isBwg = GreenCreditMath.isBulkWasteGenerator(biz.dailyWasteKg, biz.floorAreaSqm)
    val progress = if (biz.creditsTarget > 0) {
        (biz.greenCreditsHeld.toFloat() / biz.creditsTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AdminNavyPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(sectorIcon(sector), contentDescription = null, tint = AdminNavyPrimary, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = biz.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (status == ComplianceStatus.COMPLIANT) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = AdminEmeraldOps, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = listOf(lStr(sector.labelRes), lStr(zone.labelRes), biz.registrationCode)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = lStr(R.string.action_edit), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = lStr(R.string.action_delete), tint = AdminCrimsonUrgent, modifier = Modifier.size(20.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (status) {
                        ComplianceStatus.COMPLIANT -> AdminEmeraldOps.copy(alpha = 0.14f)
                        ComplianceStatus.ACTION_REQUIRED, ComplianceStatus.SUSPENDED -> AdminCrimsonUrgent.copy(alpha = 0.14f)
                        else -> AdminNavyPrimary.copy(alpha = 0.12f)
                    }
                ) {
                    Text(
                        text = lStr(status.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (isBwg) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AdminCrimsonUrgent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = lStr(R.string.biz_bwg_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminCrimsonUrgent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = lStr(
                    R.string.biz_waste_summary,
                    String.format(Locale.US, "%.0f", biz.dailyWasteKg),
                    String.format(Locale.US, "%.0f", biz.floorAreaSqm)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = lStr(R.string.gc_biz_offset_progress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (biz.creditsTarget > 0) "${biz.greenCreditsHeld} / ${biz.creditsTarget} GC" else "${biz.greenCreditsHeld} GC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminEmeraldOps
                    )
                }
                if (biz.creditsTarget > 0) {
                    LinearProgressIndicator(
                        progress = { progress },
                        strokeCap = StrokeCap.Round,
                        color = AdminEmeraldOps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onPostBuyOrder,
                    colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Eco, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(lStr(R.string.biz_post_buy_order))
                }
            }
        }
    }
}

@Composable
private fun AdminTradeRow(
    trade: GreenCreditTrade,
    onSettle: () -> Unit,
    onRetire: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = AdminEmeraldOps)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${trade.sellerName} → ${trade.businessName.ifBlank { trade.buyerName }}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${trade.creditsAmount} GC • ₹${String.format(Locale.US, "%.2f", trade.totalPriceInr)} • ${trade.status.replace("_", " ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (trade.status == "PENDING_SETTLEMENT") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onSettle,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(lStr(R.string.biz_settle_credit))
                    }
                }
            } else if (trade.status == "COMPLETED" && trade.tradeKind == "CORPORATE_OFFSET") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onRetire, modifier = Modifier.height(48.dp)) {
                        Text(lStr(R.string.biz_retire_offset))
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessEditorDialog(
    existing: BigBusiness?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        sector: BusinessSector,
        registrationCode: String,
        contactPerson: String,
        phone: String,
        email: String,
        zone: NeighborhoodZone,
        address: String,
        dailyWasteKg: Double,
        floorAreaSqm: Double,
        complianceStatus: ComplianceStatus,
        creditsTarget: Int,
        notes: String,
        active: Boolean
    ) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var sector by rememberSaveable { mutableStateOf(BusinessSector.fromRaw(existing?.sector)) }
    var regCode by rememberSaveable { mutableStateOf(existing?.registrationCode.orEmpty()) }
    var contact by rememberSaveable { mutableStateOf(existing?.contactPerson.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(existing?.phone.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(existing?.email.orEmpty()) }
    var zone by rememberSaveable { mutableStateOf(NeighborhoodZone.fromRaw(existing?.zoneId)) }
    var address by rememberSaveable { mutableStateOf(existing?.address.orEmpty()) }
    var wasteKg by rememberSaveable { mutableStateOf(existing?.dailyWasteKg?.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var areaSqm by rememberSaveable { mutableStateOf(existing?.floorAreaSqm?.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var status by rememberSaveable { mutableStateOf(ComplianceStatus.fromRaw(existing?.complianceStatus)) }
    var target by rememberSaveable { mutableStateOf(existing?.creditsTarget?.takeIf { it > 0 }?.toString().orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = lStr(if (existing == null) R.string.biz_add_title else R.string.biz_edit_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(120) }, label = { Text(lStr(R.string.biz_field_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(lStr(R.string.biz_field_sector), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BusinessSector.entries) { s ->
                        FilterChip(selected = sector == s, onClick = { sector = s }, label = { Text(lStr(s.labelRes)) })
                    }
                }
                OutlinedTextField(value = regCode, onValueChange = { regCode = it.take(64) }, label = { Text(lStr(R.string.biz_field_reg_code)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it.take(80) }, label = { Text(lStr(R.string.biz_field_contact)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it.take(24) }, label = { Text(lStr(R.string.biz_field_phone)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it.take(120) }, label = { Text(lStr(R.string.biz_field_email)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(lStr(R.string.biz_field_zone), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(NeighborhoodZone.entries) { z ->
                        FilterChip(selected = zone == z, onClick = { zone = z }, label = { Text(lStr(z.labelRes)) })
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it.take(200) }, label = { Text(lStr(R.string.biz_field_address)) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wasteKg, onValueChange = { wasteKg = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(lStr(R.string.biz_field_waste_kg)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = areaSqm, onValueChange = { areaSqm = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(lStr(R.string.biz_field_area_sqm)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text(lStr(R.string.biz_field_compliance), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ComplianceStatus.entries) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(lStr(st.labelRes)) })
                    }
                }
                OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text(lStr(R.string.biz_field_credit_target)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it.take(400) }, label = { Text(lStr(R.string.gc_note_label)) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name, sector, regCode, contact, phone, email, zone, address,
                        wasteKg.toDoubleOrNull() ?: 0.0,
                        areaSqm.toDoubleOrNull() ?: 0.0,
                        status,
                        target.toIntOrNull() ?: 0,
                        notes,
                        existing?.active ?: true
                    )
                },
                enabled = name.trim().length >= 2,
                modifier = Modifier.testTag("admin_save_business_btn")
            ) {
                Text(lStr(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(lStr(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun PostBuyOrderDialog(
    business: BigBusiness,
    onDismiss: () -> Unit,
    onPost: (amount: Int, pricePerCreditInr: Double, note: String) -> Unit
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }

    val amount = amountText.toIntOrNull() ?: 0
    val price = priceText.toDoubleOrNull() ?: 0.0
    val valid = amount in 1..100_000 && price in 0.0..10_000.0 && priceText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lStr(R.string.biz_post_buy_order), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(business.name, fontWeight = FontWeight.SemiBold, color = AdminNavyPrimary)
                OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit) }, label = { Text(lStr(R.string.gc_credits_amount_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(lStr(R.string.gc_price_per_credit_label)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text(lStr(R.string.gc_note_label)) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onPost(amount, price, note) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = AdminEmeraldOps)
            ) {
                Text(lStr(R.string.gc_publish_listing))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(lStr(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun SelectBusinessForPurchaseDialog(
    offer: GreenCreditListing,
    businesses: List<BigBusiness>,
    onDismiss: () -> Unit,
    onSelect: (BigBusiness) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lStr(R.string.biz_choose_buyer_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${offer.creditsAmount} GC • ₹${String.format(Locale.US, "%.2f", offer.totalPriceInr)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                businesses.forEach { biz ->
                    Surface(
                        onClick = { onSelect(biz) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(biz.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${biz.greenCreditsHeld} GC", style = MaterialTheme.typography.labelSmall, color = AdminEmeraldOps, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(lStr(R.string.action_cancel)) }
        }
    )
}
