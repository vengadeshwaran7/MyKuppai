package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Co2
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BigBusiness
import com.example.model.BusinessSector
import com.example.model.ComplianceStatus
import com.example.model.CreditListingStatus
import com.example.model.CreditListingType
import com.example.model.GreenCreditConstants
import com.example.model.GreenCreditListing
import com.example.model.GreenCreditMath
import com.example.model.GreenCreditTrade
import com.example.model.NeighborhoodZone
import com.example.ui.i18n.lStr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MarketFilter(val labelRes: Int) {
    ALL(R.string.gc_filter_all),
    SELL_OFFERS(R.string.gc_filter_sell),
    BUY_ORDERS(R.string.gc_filter_buy),
    MINE(R.string.gc_filter_mine)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GreenCreditsScreen(
    userId: String,
    userName: String,
    zone: NeighborhoodZone,
    totalEcoPoints: Int,
    listings: List<GreenCreditListing>,
    myTrades: List<GreenCreditTrade>,
    allBusinesses: List<BigBusiness>,
    onCreateSellListing: (amount: Int, priceInr: Double, note: String) -> Unit,
    onAcceptListing: (GreenCreditListing) -> Unit,
    onCancelListing: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf(MarketFilter.ALL) }
    var showSellDialog by rememberSaveable { mutableStateOf(false) }
    var confirmTradeListing by remember { mutableStateOf<GreenCreditListing?>(null) }

    val availableCredits = remember(totalEcoPoints, userId, listings, myTrades) {
        GreenCreditMath.computeAvailableCredits(totalEcoPoints, userId, listings, myTrades)
    }
    val earnedCredits = remember(totalEcoPoints) {
        GreenCreditMath.earnedCreditsFromEcoPoints(totalEcoPoints)
    }
    val avgPriceInr = remember(myTrades) {
        GreenCreditMath.averageTradePriceInr(myTrades)
    }
    val co2EstimateKg = availableCredits * GreenCreditConstants.CO2_KG_PER_CREDIT_ESTIMATE
    val openListingsCount = remember(listings) {
        listings.count { it.status == CreditListingStatus.OPEN.id }
    }
    val lockedCredits = remember(listings, userId) {
        listings.filter {
            it.sellerId == userId &&
                it.listingType == CreditListingType.SELL.id &&
                it.status == CreditListingStatus.OPEN.id
        }.sumOf { it.creditsAmount }
    }

    val filteredListings = remember(listings, filter, userId) {
        listings.filter { item ->
            when (filter) {
                MarketFilter.ALL -> item.status == CreditListingStatus.OPEN.id
                MarketFilter.SELL_OFFERS ->
                    item.status == CreditListingStatus.OPEN.id && item.listingType == CreditListingType.SELL.id
                MarketFilter.BUY_ORDERS ->
                    item.status == CreditListingStatus.OPEN.id && item.listingType == CreditListingType.BUY.id
                MarketFilter.MINE -> item.sellerId == userId
            }
        }
    }

    val activeBusinesses = remember(allBusinesses) {
        allBusinesses.filter { it.active }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = lStr(R.string.gc_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = lStr(R.string.gc_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("gc_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = lStr(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Eco-finance balance hero card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lStr(R.string.gc_available_balance),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$availableCredits",
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "GC",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Text(
                                    text = lStr(
                                        R.string.gc_conversion_hint,
                                        GreenCreditConstants.ECO_POINTS_PER_CREDIT,
                                        earnedCredits
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Eco,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Co2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = lStr(R.string.gc_co2_est_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", co2EstimateKg)} kg",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CurrencyRupee,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = lStr(R.string.gc_avg_rate_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                    Text(
                                        text = if (avgPriceInr > 0.0) {
                                            "₹${String.format(Locale.US, "%.1f", avgPriceInr)}/GC"
                                        } else {
                                            lStr(R.string.gc_no_trades_yet_short)
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { showSellDialog = true },
                                enabled = availableCredits > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimary,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gc_sell_credits_btn")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = lStr(R.string.gc_list_for_sale),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (lockedCredits > 0) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = lStr(R.string.gc_locked_badge, lockedCredits),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedSubTab) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    text = {
                        Text(
                            text = lStr(R.string.gc_tab_exchange, openListingsCount),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("gc_tab_exchange")
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    text = {
                        Text(
                            text = lStr(R.string.gc_tab_trades, myTrades.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("gc_tab_trades")
                )
                Tab(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    text = {
                        Text(
                            text = lStr(R.string.gc_tab_buyers, activeBusinesses.size),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("gc_tab_buyers")
                )
            }

            when (selectedSubTab) {
                0 -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(MarketFilter.entries) { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(lStr(f.labelRes)) }
                            )
                        }
                    }
                    if (filteredListings.isEmpty()) {
                        EmptyEcoState(
                            icon = Icons.Rounded.SwapHoriz,
                            title = lStr(R.string.gc_empty_listings_title),
                            subtitle = lStr(R.string.gc_empty_listings_desc)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredListings, key = { it.id }) { listing ->
                                CreditListingCard(
                                    listing = listing,
                                    currentUserId = userId,
                                    availableCredits = availableCredits,
                                    onAction = { confirmTradeListing = listing },
                                    onCancel = { onCancelListing(listing.id) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (myTrades.isEmpty()) {
                        EmptyEcoState(
                            icon = Icons.Rounded.History,
                            title = lStr(R.string.gc_empty_trades_title),
                            subtitle = lStr(R.string.gc_empty_trades_desc)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(myTrades, key = { it.id }) { trade ->
                                TradeHistoryCard(trade = trade, currentUserId = userId)
                            }
                        }
                    }
                }

                else -> {
                    if (activeBusinesses.isEmpty()) {
                        EmptyEcoState(
                            icon = Icons.Rounded.Business,
                            title = lStr(R.string.gc_empty_buyers_title),
                            subtitle = lStr(R.string.gc_empty_buyers_desc)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeBusinesses, key = { it.id }) { biz ->
                                CorporateBuyerCard(biz = biz)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSellDialog) {
        SellCreditsDialog(
            maxCredits = availableCredits,
            defaultPrice = if (avgPriceInr > 0.0) avgPriceInr else 0.0,
            onDismiss = { showSellDialog = false },
            onSubmit = { amount, price, note ->
                showSellDialog = false
                onCreateSellListing(amount, price, note)
            }
        )
    }

    confirmTradeListing?.let { listing ->
        val isSellOffer = CreditListingType.fromRaw(listing.listingType) == CreditListingType.SELL
        AlertDialog(
            onDismissRequest = { confirmTradeListing = null },
            title = {
                Text(
                    text = lStr(if (isSellOffer) R.string.gc_confirm_buy_title else R.string.gc_confirm_sell_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = lStr(
                        if (isSellOffer) R.string.gc_confirm_buy_body else R.string.gc_confirm_sell_body,
                        listing.creditsAmount,
                        String.format(Locale.US, "%.2f", listing.totalPriceInr),
                        listing.businessName.ifBlank { listing.sellerName }
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = listing
                        confirmTradeListing = null
                        onAcceptListing(target)
                    },
                    modifier = Modifier.testTag("gc_confirm_trade_btn")
                ) {
                    Text(lStr(if (isSellOffer) R.string.gc_buy_now else R.string.gc_sell_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTradeListing = null }) {
                    Text(lStr(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CreditListingCard(
    listing: GreenCreditListing,
    currentUserId: String,
    availableCredits: Int,
    onAction: () -> Unit,
    onCancel: () -> Unit
) {
    val isMine = listing.sellerId == currentUserId
    val isSellOffer = CreditListingType.fromRaw(listing.listingType) == CreditListingType.SELL
    val isOpen = listing.status == CreditListingStatus.OPEN.id
    val zone = NeighborhoodZone.fromRaw(listing.zoneId)

    val badgeColor = when {
        !isOpen -> MaterialTheme.colorScheme.surfaceVariant
        isSellOffer -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeTextColor = when {
        !isOpen -> MaterialTheme.colorScheme.onSurfaceVariant
        isSellOffer -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val canFill = isOpen && !isMine && (isSellOffer || availableCredits >= listing.creditsAmount)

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeColor) {
                    Text(
                        text = when {
                            !isOpen -> listing.status
                            isSellOffer -> lStr(R.string.gc_badge_sell_offer)
                            else -> lStr(R.string.gc_badge_buy_order)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${listing.creditsAmount} GC",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (listing.sellerIsBusiness || listing.businessName.isNotBlank()) {
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = listing.businessName.ifBlank { listing.sellerName },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = lStr(
                    R.string.gc_listing_meta,
                    String.format(Locale.US, "%.2f", listing.pricePerCreditInr),
                    String.format(Locale.US, "%.2f", listing.totalPriceInr),
                    lStr(zone.labelRes)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (listing.note.isNotBlank()) {
                Text(
                    text = listing.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isMine) {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(lStr(R.string.action_cancel))
                        }
                    } else {
                        Button(
                            onClick = onAction,
                            enabled = canFill,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = when {
                                    isSellOffer -> lStr(R.string.gc_buy_now)
                                    availableCredits >= listing.creditsAmount -> lStr(R.string.gc_sell_now)
                                    else -> lStr(R.string.gc_insufficient_credits)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeHistoryCard(trade: GreenCreditTrade, currentUserId: String) {
    val isBuyer = trade.buyerId == currentUserId
    val counterparty = if (isBuyer) trade.sellerName else trade.businessName.ifBlank { trade.buyerName }
    val dateLabel = remember(trade.createdAt) {
        trade.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(it)
        }.orEmpty()
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isBuyer) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = if (isBuyer) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBuyer) {
                        lStr(R.string.gc_trade_bought_from, counterparty)
                    } else {
                        lStr(R.string.gc_trade_sold_to, counterparty)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(
                        if (trade.tradeKind == "CORPORATE_OFFSET") lStr(R.string.gc_kind_corporate) else lStr(R.string.gc_kind_p2p),
                        trade.status.replace("_", " "),
                        dateLabel
                    ).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isBuyer) "+" else "-"}${trade.creditsAmount} GC",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isBuyer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Text(
                    text = "₹${String.format(Locale.US, "%.2f", trade.totalPriceInr)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CorporateBuyerCard(biz: BigBusiness) {
    val sector = BusinessSector.fromRaw(biz.sector)
    val zone = NeighborhoodZone.fromRaw(biz.zoneId)
    val compliance = ComplianceStatus.fromRaw(biz.complianceStatus)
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
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = sectorIcon(sector),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = biz.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${lStr(sector.labelRes)} • ${lStr(zone.labelRes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (compliance == ComplianceStatus.COMPLIANT) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = lStr(compliance.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (biz.creditsTarget > 0) {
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
                            text = "${biz.greenCreditsHeld} / ${biz.creditsTarget} GC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            } else {
                Text(
                    text = lStr(R.string.gc_biz_held_only, biz.greenCreditsHeld),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SellCreditsDialog(
    maxCredits: Int,
    defaultPrice: Double,
    onDismiss: () -> Unit,
    onSubmit: (amount: Int, priceInr: Double, note: String) -> Unit
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    var priceText by rememberSaveable {
        mutableStateOf(if (defaultPrice > 0.0) String.format(Locale.US, "%.2f", defaultPrice) else "")
    }
    var note by rememberSaveable { mutableStateOf("") }

    val amount = amountText.toIntOrNull() ?: 0
    val price = priceText.toDoubleOrNull() ?: 0.0
    val total = amount * price
    val valid = amount in 1..maxCredits && price in 0.0..10_000.0 && priceText.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lStr(R.string.gc_list_for_sale), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lStr(R.string.gc_sell_available_hint, maxCredits),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text(lStr(R.string.gc_credits_amount_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { v ->
                        priceText = v.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text(lStr(R.string.gc_price_per_credit_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text(lStr(R.string.gc_note_label)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (amount > 0 && priceText.isNotBlank()) {
                    Text(
                        text = lStr(R.string.gc_total_value_label, String.format(Locale.US, "%.2f", total)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(amount, price, note) },
                enabled = valid,
                modifier = Modifier.testTag("gc_submit_sell_btn")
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
private fun EmptyEcoState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}

internal fun sectorIcon(sector: BusinessSector): ImageVector = when (sector) {
    BusinessSector.IT_PARK -> Icons.Rounded.Business
    BusinessSector.HOSPITAL -> Icons.Rounded.LocalHospital
    BusinessSector.HOTEL -> Icons.Rounded.Hotel
    BusinessSector.MALL_RETAIL -> Icons.Rounded.Storefront
    BusinessSector.APARTMENT_COMPLEX -> Icons.Rounded.Apartment
    BusinessSector.MANUFACTURING -> Icons.Rounded.Factory
    BusinessSector.UNIVERSITY -> Icons.Rounded.School
    BusinessSector.OTHER -> Icons.Rounded.Business
}
