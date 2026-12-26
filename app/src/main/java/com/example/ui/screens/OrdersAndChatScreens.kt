package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.CommissionRequest
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ShippingRecord
import com.example.data.model.ShippingStatus
import com.example.data.model.safeEnum
import com.example.data.util.CommissionCalculator
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersScreen(
    isArtist: Boolean,
    orders: List<OrderRecord>,
    commissions: List<CommissionRequest>,
    shipments: List<ShippingRecord>,
    onOpenChat: (orderId: String, title: String, clientId: String, artistId: String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onSaveShipping: (OrderRecord, String, Double, String, String, String, String, String, ShippingStatus) -> Unit,
    onArtistRespondCommission: (String, OrderStatus, Long?, Long?) -> Unit,
    onClientRespondCommission: (String, OrderStatus, Long?) -> Unit,
    onSubmitReview: (OrderRecord, Long, String) -> Unit,
    onRequestRefund: (OrderRecord, String) -> Unit
) {
    var tab by remember { mutableStateOf("ORDERS") }
    var shippingDialogOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var reviewDialogOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var refundDialogOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var proposeDialogCommission by remember { mutableStateOf<CommissionRequest?>(null) }
    val shippingByOrder = shipments.associateBy { it.orderId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(if (isArtist) "Studio Orders" else "My Orders", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Track orders, custom commissions, chat & courier dispatch", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = tab == "ORDERS",
                    onClick = { tab = "ORDERS" },
                    label = { Text("Orders (${orders.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack),
                    modifier = Modifier.testTag("orders_tab_orders")
                )
                FilterChip(
                    selected = tab == "COMMISSIONS",
                    onClick = { tab = "COMMISSIONS" },
                    label = { Text("Commissions (${commissions.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = ObsidianBlack),
                    modifier = Modifier.testTag("orders_tab_commissions")
                )
            }
        }

        if (tab == "ORDERS") {
            if (orders.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No Orders Yet",
                        subtitle = if (isArtist) "Confirmed buyer orders for your physical originals will appear here."
                        else "Purchase original physical artwork from the marketplace to track courier delivery here."
                    )
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    val ship = shippingByOrder[order.id]
                    val statusEnum = safeEnum(order.status, OrderStatus.PAYMENT_PENDING)
                    LuxuryCard {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(order.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            StatusPill(statusEnum.label, order.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isArtist) "Buyer: ${order.clientName}" else "Artist: ${order.artistName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Total: ${CommissionCalculator.formatInr(order.totalInr)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = LuxuryGold)
                            Text("Payment: ${order.paymentStatus}", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        Text(
                            "Artwork: ${CommissionCalculator.formatInr(order.subtotalInr)} · Shipping: ${CommissionCalculator.formatInr(order.shippingFeeInr)} · Fee (10%): ${CommissionCalculator.formatInr(order.platformCommissionInr)} · Artist Share: ${CommissionCalculator.formatInr(order.artistShareInr)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (ship != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(color = GoldContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Courier: ${ship.courierCompany.ifBlank { "Pending" }} · ${safeEnum(ship.status, ShippingStatus.SHIPPING_PENDING).label}", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                                    if (ship.trackingId.isNotBlank()) {
                                        Text("Tracking ID: ${ship.trackingId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    if (ship.trackingUrl.isNotBlank()) {
                                        Text(ship.trackingUrl, style = MaterialTheme.typography.bodySmall, color = LuxuryGold)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GoldOutlineButton(
                                text = "Chat",
                                icon = Icons.Outlined.ChatBubbleOutline,
                                onClick = { onOpenChat(order.id, order.title, order.clientId, order.artistId) },
                                modifier = Modifier.weight(1f),
                                testTag = "order_chat_${order.id}"
                            )
                            if (isArtist) {
                                GoldPrimaryButton(
                                    text = "Shipping",
                                    icon = Icons.Outlined.LocalShipping,
                                    onClick = { shippingDialogOrder = order },
                                    modifier = Modifier.weight(1f),
                                    testTag = "order_shipping_${order.id}"
                                )
                            } else if (order.status in listOf("DELIVERED", "COMPLETED")) {
                                GoldPrimaryButton(
                                    text = "Review",
                                    icon = Icons.Outlined.RateReview,
                                    onClick = { reviewDialogOrder = order },
                                    modifier = Modifier.weight(1f),
                                    testTag = "order_review_${order.id}"
                                )
                            }
                        }
                        if (!isArtist && order.status !in listOf("CANCELLED", "COMPLETED")) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { refundDialogOrder = order }) {
                                    Text("Request Refund", color = ChampagneGold)
                                }
                                if (order.status == "PAYMENT_PENDING") {
                                    TextButton(onClick = { onUpdateOrderStatus(order.id, OrderStatus.CANCELLED) }) {
                                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (commissions.isEmpty()) {
                item {
                    EmptyGalleryState(
                        title = "No Custom Commissions",
                        subtitle = if (isArtist) "Custom portrait & painting requests from collectors will arrive here."
                        else "Send your first bespoke artwork brief to any artist studio."
                    )
                }
            } else {
                items(commissions, key = { it.id }) { req ->
                    val statusEnum = safeEnum(req.status, OrderStatus.PENDING)
                    LuxuryCard {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${req.category} · ${req.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (isArtist) "Client: ${req.clientName}" else "Artist: ${req.artistName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneGold
                                )
                            }
                            StatusPill(statusEnum.label, req.status)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(req.requirements, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Budget: ${CommissionCalculator.formatInr(req.budgetInr)}" +
                                (if (req.proposedPriceInr > 0L) " · Proposed: ${CommissionCalculator.formatInr(req.proposedPriceInr)}" else "") +
                                " · Revisions: ${req.revisionsUsed}/${req.maxRevisions}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuxuryGold
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GoldOutlineButton(
                                text = "Chat",
                                icon = Icons.Outlined.ChatBubbleOutline,
                                onClick = { onOpenChat(req.id, "${req.category} Commission", req.clientId, req.artistId) },
                                modifier = Modifier.weight(1f)
                            )
                            if (isArtist && req.status == "PENDING") {
                                GoldPrimaryButton(
                                    text = "Propose / Accept",
                                    onClick = { proposeDialogCommission = req },
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (isArtist && req.status in listOf("ACCEPTED", "IN_PROGRESS", "REVISION_REQUESTED")) {
                                GoldPrimaryButton(
                                    text = "Submit Artwork",
                                    onClick = { onArtistRespondCommission(req.id, OrderStatus.ARTWORK_SUBMITTED, null, null) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (!isArtist && req.status == "ARTWORK_SUBMITTED") {
                                GoldPrimaryButton(
                                    text = "Approve",
                                    onClick = { onClientRespondCommission(req.id, OrderStatus.APPROVED, null) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (!isArtist && req.status == "ARTWORK_SUBMITTED" && req.revisionsUsed < req.maxRevisions) {
                            TextButton(
                                onClick = { onClientRespondCommission(req.id, OrderStatus.REVISION_REQUESTED, req.revisionsUsed + 1L) },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Request Revision (${req.maxRevisions - req.revisionsUsed} left)", color = ChampagneGold)
                            }
                        }
                        if (isArtist && req.status == "PENDING") {
                            TextButton(
                                onClick = { onArtistRespondCommission(req.id, OrderStatus.CANCELLED, null, null) },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Reject Request", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    shippingDialogOrder?.let { order ->
        ManualShippingDialog(
            order = order,
            existing = shippingByOrder[order.id],
            onDismiss = { shippingDialogOrder = null },
            onSave = { pickup, weight, dims, courier, trackingId, trackingUrl, dispatchDate, status ->
                onSaveShipping(order, pickup, weight, dims, courier, trackingId, trackingUrl, dispatchDate, status)
                shippingDialogOrder = null
            }
        )
    }

    reviewDialogOrder?.let { order ->
        ReviewDialog(
            onDismiss = { reviewDialogOrder = null },
            onSubmit = { rating, comment ->
                onSubmitReview(order, rating, comment)
                reviewDialogOrder = null
            }
        )
    }

    refundDialogOrder?.let { order ->
        RefundDialog(
            onDismiss = { refundDialogOrder = null },
            onSubmit = { reason ->
                onRequestRefund(order, reason)
                refundDialogOrder = null
            }
        )
    }

    proposeDialogCommission?.let { req ->
        ProposePriceDialog(
            initialPrice = req.budgetInr,
            onDismiss = { proposeDialogCommission = null },
            onAccept = { price, shipFee ->
                onArtistRespondCommission(req.id, OrderStatus.PAYMENT_PENDING, price, shipFee)
                proposeDialogCommission = null
            }
        )
    }
}

@Composable
private fun ManualShippingDialog(
    order: OrderRecord,
    existing: ShippingRecord?,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, String, String, String, String, ShippingStatus) -> Unit
) {
    var pickup by remember { mutableStateOf(existing?.pickupAddress ?: "") }
    var weight by remember { mutableStateOf(existing?.packageWeightKg?.takeIf { it > 0 }?.toString() ?: "1.0") }
    var dims by remember { mutableStateOf(existing?.packageDimensionsCm ?: "") }
    var courier by remember { mutableStateOf(existing?.courierCompany ?: "") }
    var trackingId by remember { mutableStateOf(existing?.trackingId ?: "") }
    var trackingUrl by remember { mutableStateOf(existing?.trackingUrl ?: "") }
    var dispatchDate by remember { mutableStateOf(existing?.dispatchDate ?: "") }
    var status by remember { mutableStateOf(safeEnum(existing?.status, ShippingStatus.READY_FOR_PICKUP)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Courier Dispatch Details") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    IntegrationNoticeBanner(
                        title = "Manual Shipping Mode",
                        body = stringResource(R.string.courier_notice)
                    )
                }
                item { OutlinedTextField(pickup, { pickup = it }, label = { Text("Pickup Address") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(weight, { weight = it }, label = { Text("Package Weight (kg)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(dims, { dims = it }, label = { Text("Dimensions (L x W x H cm)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(courier, { courier = it }, label = { Text("Courier Company") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(trackingId, { trackingId = it }, label = { Text("Actual Tracking ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(trackingUrl, { trackingUrl = it }, label = { Text("Tracking URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(dispatchDate, { dispatchDate = it }, label = { Text("Dispatch Date") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Text("Status: ${status.label}", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { status = ShippingStatus.READY_FOR_PICKUP }) { Text("Ready") }
                        TextButton(onClick = { status = ShippingStatus.DISPATCHED }) { Text("Dispatched") }
                        TextButton(onClick = { status = ShippingStatus.DELIVERED }) { Text("Delivered") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(pickup, weight.toDoubleOrNull() ?: 1.0, dims, courier, trackingId, trackingUrl, dispatchDate, status)
            }) { Text("Save Shipment", color = LuxuryGold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReviewDialog(onDismiss: () -> Unit, onSubmit: (Long, String) -> Unit) {
    var rating by remember { mutableStateOf(5L) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verified Purchase Review") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    (1L..5L).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                Icons.Outlined.Star,
                                contentDescription = "$star star",
                                tint = if (star <= rating) LuxuryGold else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Your feedback on artwork & packaging") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(rating, comment) }, enabled = comment.trim().length >= 3) {
                Text("Publish", color = LuxuryGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RefundDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Order Refund") },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Reason for refund*") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(reason) }, enabled = reason.trim().length >= 5) {
                Text("Submit", color = LuxuryGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ProposePriceDialog(initialPrice: Long, onDismiss: () -> Unit, onAccept: (Long, Long) -> Unit) {
    var price by remember { mutableStateOf(initialPrice.toString()) }
    var ship by remember { mutableStateOf("400") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Accept & Quote Commission") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Artwork Quote (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ship, { ship = it.filter(Char::isDigit) }, label = { Text("Courier Shipping (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "Platform commission (10%) applies only to Artwork Quote. Shipping is excluded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            val p = price.toLongOrNull() ?: 0L
            val s = ship.toLongOrNull() ?: 0L
            TextButton(onClick = { onAccept(p, s) }, enabled = p >= 100L) {
                Text("Send Quote", color = LuxuryGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun OrderChatScreen(
    orderId: String,
    title: String,
    clientId: String,
    artistId: String,
    currentUserId: String,
    messagesFlow: Flow<UiState<List<ChatMessage>>>,
    onBack: () -> Unit,
    onSend: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val state by messagesFlow.collectAsState(initial = UiState.Loading)
    val messages = (state as? UiState.Success)?.data.orEmpty()
    var input by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .imePadding()
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Private order chat · Client & Artist only", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Start discussing framing, progress updates, or delivery preferences.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val mine = msg.senderId == currentUserId
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (mine) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            color = if (mine) GoldContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (mine) LuxuryGold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (!mine) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                }
                                if (msg.imageUrl.isNotBlank()) {
                                    NetworkArtImage(
                                        url = msg.imageUrl,
                                        contentDescription = "Shared image",
                                        modifier = Modifier.size(160.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                if (msg.text.isNotBlank()) {
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(
                                    text = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: "Sending...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Write a message...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val trimmed = input.trim()
                        if (trimmed.isNotEmpty()) {
                            onSend(trimmed, "")
                            input = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message", tint = LuxuryGold)
                }
            }
        }
    }
}
