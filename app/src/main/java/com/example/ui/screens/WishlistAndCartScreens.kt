package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.CouponRecord
import com.example.data.model.DeliveryAddress
import com.example.data.model.WishlistItem
import com.example.data.util.CommissionCalculator
import com.example.ui.components.CommissionBreakdownCard
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.GoldOutlineButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NetworkArtImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack

@Composable
fun WishlistScreen(
    items: List<WishlistItem>,
    onExploreClick: () -> Unit,
    onRemove: (WishlistItem) -> Unit,
    onOpenArtworkId: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Saved Wishlist", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("One-of-a-kind works you are considering", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (items.isEmpty()) {
            item {
                EmptyGalleryState(
                    title = "Your Wishlist is Empty",
                    subtitle = "Tap the heart icon on any original painting or sketch to save it for later.",
                    actionLabel = "Explore Artwork",
                    onAction = onExploreClick
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenArtworkId(item.artworkId) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        NetworkArtImage(
                            url = item.imageUrl,
                            contentDescription = item.title,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(item.artistName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(CommissionCalculator.formatInr(item.priceInr), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = LuxuryGold)
                        }
                        IconButton(onClick = { onRemove(item) }, modifier = Modifier.testTag("remove_wishlist_${item.id}")) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove from wishlist", tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    addresses: List<DeliveryAddress>,
    coupons: List<CouponRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdateQty: (String, Long) -> Unit,
    onRemove: (String) -> Unit,
    onSaveAddress: (DeliveryAddress) -> Unit,
    onPlaceOrder: (List<CartItem>, DeliveryAddress, CouponRecord?) -> Unit
) {
    BackHandler(onBack = onBack)
    var couponInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<CouponRecord?>(null) }
    var couponError by remember { mutableStateOf<String?>(null) }
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    var showAddAddress by remember { mutableStateOf(false) }

    val subtotal = cartItems.sumOf { it.priceInr * it.quantity }
    val shipping = cartItems.sumOf { it.shippingFeeInr }
    val breakdown = remember(subtotal, shipping, appliedCoupon) {
        CommissionCalculator.calculate(subtotal, shipping, taxPct = 0L, coupon = appliedCoupon)
    }
    val selectedAddress = addresses.firstOrNull { it.id == selectedAddressId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("cart_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                }
                Text("Cart & Checkout", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        if (cartItems.isEmpty()) {
            item {
                EmptyGalleryState(
                    title = "Your Cart is Empty",
                    subtitle = "Add original physical artwork from the marketplace to prepare courier checkout.",
                    actionLabel = "Continue Browsing",
                    onAction = onBack
                )
            }
        } else {
            items(cartItems, key = { it.id }) { item ->
                LuxuryCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NetworkArtImage(
                            url = item.imageUrl,
                            contentDescription = item.title,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("by ${item.artistName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CommissionCalculator.formatInr(item.priceInr) + " · Ship ${CommissionCalculator.formatInr(item.shippingFeeInr)}", style = MaterialTheme.typography.bodySmall, color = LuxuryGold)
                        }
                        IconButton(onClick = { onRemove(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove item", tint = CrimsonError)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { onUpdateQty(item.id, item.quantity - 1L) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease quantity", tint = ChampagneGold)
                        }
                        Text("${item.quantity}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { onUpdateQty(item.id, item.quantity + 1L) }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase quantity", tint = ChampagneGold)
                        }
                    }
                }
            }

            // Delivery address section
            item {
                SectionHeader("Delivery Address", "Indian courier shipping destination", "Add New") {
                    showAddAddress = true
                }
                if (addresses.isEmpty()) {
                    LuxuryCard {
                        Text("No delivery address saved yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        GoldOutlineButton("Add Delivery Address", onClick = { showAddAddress = true }, modifier = Modifier.fillMaxWidth(), testTag = "add_address_button")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        addresses.forEach { addr ->
                            Surface(
                                onClick = { selectedAddressId = addr.id },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selectedAddressId == addr.id) LuxuryGold else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                    RadioButton(
                                        selected = selectedAddressId == addr.id,
                                        onClick = { selectedAddressId = addr.id },
                                        colors = RadioButtonDefaults.colors(selectedColor = LuxuryGold)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(addr.fullName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Text("${addr.houseNumber}, ${addr.streetArea}, ${addr.city}, ${addr.state} - ${addr.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Mobile: ${addr.mobile}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Coupon section
            item {
                LuxuryCard {
                    Text("Apply Coupon", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = couponInput,
                            onValueChange = { couponInput = it.uppercase(); couponError = null },
                            placeholder = { Text("COUPON CODE") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GoldOutlineButton(
                            text = "Apply",
                            onClick = {
                                val match = coupons.firstOrNull { it.code.equals(couponInput.trim(), ignoreCase = true) }
                                if (match == null) {
                                    appliedCoupon = null
                                    couponError = "Invalid or inactive coupon code."
                                } else if (subtotal < match.minSubtotalInr) {
                                    appliedCoupon = null
                                    couponError = "Minimum subtotal ${CommissionCalculator.formatInr(match.minSubtotalInr)} required."
                                } else {
                                    appliedCoupon = match
                                    couponError = null
                                }
                            },
                            testTag = "apply_coupon_button"
                        )
                    }
                    if (couponError != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(couponError ?: "", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    }
                    if (appliedCoupon != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Applied ${appliedCoupon?.code} (${appliedCoupon?.discountPct}% off artwork subtotal)", style = MaterialTheme.typography.bodySmall, color = LuxuryGold)
                    }
                }
            }

            item {
                CommissionBreakdownCard(breakdown = breakdown)
            }

            item {
                IntegrationNoticeBanner(
                    title = "Razorpay Server-Side Verification Required",
                    body = stringResource(R.string.payment_gateway_notice)
                )
            }

            item {
                GoldPrimaryButton(
                    text = if (isBusy) "Creating Order..." else "Place Order · ${CommissionCalculator.formatInr(breakdown.totalInr)}",
                    enabled = !isBusy && selectedAddress != null,
                    onClick = { selectedAddress?.let { onPlaceOrder(cartItems, it, appliedCoupon) } },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "place_order_button"
                )
                if (selectedAddress == null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Please add or select a delivery address to proceed.", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                }
            }
        }
    }

    if (showAddAddress) {
        AddAddressDialog(
            onDismiss = { showAddAddress = false },
            onSave = { addr ->
                onSaveAddress(addr)
                showAddAddress = false
            }
        )
    }
}

@Composable
fun AddAddressDialog(onDismiss: () -> Unit, onSave: (DeliveryAddress) -> Unit) {
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var house by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var isDefault by remember { mutableStateOf(true) }

    val valid = fullName.trim().length >= 2 &&
        CommissionCalculator.isValidMobile(mobile) &&
        house.isNotBlank() &&
        street.trim().length >= 2 &&
        city.trim().length >= 2 &&
        state.trim().length >= 2 &&
        CommissionCalculator.isValidPinCode(pinCode)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Courier Delivery Address") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile Number*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(house, { house = it }, label = { Text("House / Flat No.*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(street, { street = it }, label = { Text("Street & Area*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(city, { city = it }, label = { Text("City*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(state, { state = it }, label = { Text("State*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(pinCode, { pinCode = it }, label = { Text("6-digit PIN Code*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(instructions, { instructions = it }, label = { Text("Delivery Instructions (optional)") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                        Text("Set as default delivery address")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        DeliveryAddress(
                            fullName = fullName,
                            mobile = mobile,
                            houseNumber = house,
                            streetArea = street,
                            city = city,
                            state = state,
                            pinCode = pinCode,
                            instructions = instructions,
                            defaultAddress = isDefault
                        )
                    )
                },
                enabled = valid
            ) { Text("Save", color = LuxuryGold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
