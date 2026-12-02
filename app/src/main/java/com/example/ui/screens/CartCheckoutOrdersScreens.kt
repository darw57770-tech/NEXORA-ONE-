package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingRecord
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.OrderRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.OrderProgressStepper
import com.example.ui.components.SandboxModeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.SandboxAmber
import com.example.ui.theme.SandboxAmberContainer
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer

@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    addresses: List<DeliveryAddress>,
    onUpdateQuantity: (String, Long) -> Unit,
    onAddAddress: (String, String, String, String, String, String) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onProceedToCheckout: () -> Unit
) {
    val strings = LocalNexoraStrings.current
    var showAddAddress by remember { mutableStateOf(false) }
    val subtotal = remember(cartItems) { cartItems.sumOf { it.price * it.quantity } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (cartItems.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.emptyCart,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(cartItems, key = { it.id }) { item ->
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.sellerName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("₹${(item.price * item.quantity).toLong()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQuantity(item.id, item.quantity - 1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                            }
                            Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { onUpdateQuantity(item.id, item.quantity + 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase")
                            }
                        }
                    }
                }
            }
        }

        // Saved Addresses Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.savedAddresses, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showAddAddress = true }) {
                    Text("+ Add Address")
                }
            }
        }

        items(addresses, key = { it.id }) { addr ->
            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.titleSmall)
                        Text("${addr.street}, ${addr.city} ${addr.pincode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteAddress(addr.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete address")
                    }
                }
            }
        }

        if (cartItems.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.subtotal, style = MaterialTheme.typography.titleMedium)
                            Text("₹${subtotal.toLong()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onProceedToCheckout,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("proceed_checkout_button")
                        ) {
                            Text(strings.checkout)
                        }
                    }
                }
            }
        }
    }

    if (showAddAddress) {
        var label by remember { mutableStateOf("Home") }
        var recipient by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var street by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Srinagar") }
        var pincode by remember { mutableStateOf("190001") }
        AlertDialog(
            onDismissRequest = { showAddAddress = false },
            title = { Text(strings.savedAddresses) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home/Shop)") })
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") })
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / Locality") })
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") })
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("Pincode") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (street.isNotBlank() && city.isNotBlank()) {
                        onAddAddress(label, recipient.ifBlank { "Customer" }, phone, street, city, pincode)
                        showAddAddress = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddAddress = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CheckoutScreen(
    profile: UserProfile?,
    cartItems: List<CartItem>,
    addresses: List<DeliveryAddress>,
    isBusy: Boolean,
    onPlaceSandboxOrder: (buyerName: String, city: String, address: String, method: String, simulateFailure: Boolean) -> Unit
) {
    val strings = LocalNexoraStrings.current
    val firstAddr = addresses.firstOrNull()
    var buyerName by remember(profile) { mutableStateOf(profile?.displayName ?: "Customer") }
    var city by remember(firstAddr, profile) { mutableStateOf(firstAddr?.city ?: profile?.city ?: "Srinagar") }
    var addressLine by remember(firstAddr) {
        mutableStateOf(
            if (firstAddr != null) "${firstAddr.street}, ${firstAddr.city} ${firstAddr.pincode}"
            else "Residency Road, Srinagar 190001"
        )
    }
    var paymentMethod by remember { mutableStateOf("UPI") }
    var simulateFailure by remember { mutableStateOf(false) }
    val total = remember(cartItems) { cartItems.sumOf { it.price * it.quantity } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SandboxModeBanner() }

        item {
            Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Delivery Details", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = buyerName, onValueChange = { buyerName = it }, label = { Text("Recipient Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = addressLine, onValueChange = { addressLine = it }, label = { Text("Delivery Address") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.paymentMethod, style = MaterialTheme.typography.titleMedium)
                    listOf("UPI" to strings.upi, "CARD" to strings.card, "NET_BANKING" to strings.netBanking).forEach { (key, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = paymentMethod == key, onClick = { paymentMethod = key })
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Text(
                        "Card details are never stored on-device or in Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Simulate Gateway Failure (Test)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = simulateFailure, onCheckedChange = { simulateFailure = it })
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.total, style = MaterialTheme.typography.titleMedium)
                        Text("₹${total.toLong()}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onPlaceSandboxOrder(buyerName, city, addressLine, paymentMethod, simulateFailure) },
                        enabled = !isBusy && cartItems.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("place_sandbox_order_btn")
                    ) {
                        Text(strings.placeSandboxOrder)
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentResultScreen(
    order: OrderRecord?,
    onViewOrders: () -> Unit,
    onBackHome: () -> Unit
) {
    val strings = LocalNexoraStrings.current
    val success = order?.paymentStatus == "SANDBOX_VERIFIED"

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = if (success) VerifiedEmerald else DangerRed,
            modifier = Modifier.height(68.dp).width(68.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        StatusPill(
            text = strings.sandboxBadge,
            containerColor = SandboxAmberContainer,
            contentColor = SandboxAmber
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (success) "Sandbox Payment Verified" else "Sandbox Payment Failed",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (order != null) {
            Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.digitalInvoice} #${order.id.take(10)}", style = MaterialTheme.typography.titleMedium)
                    Text("Items: ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall)
                    Text("Method: ${order.paymentMethod} • Status: ${order.paymentStatus}", style = MaterialTheme.typography.bodySmall)
                    Text("Transaction Ref: ${order.transactionRef}", style = MaterialTheme.typography.labelSmall)
                    Text("Idempotency Key: ${order.idempotencyKey}", style = MaterialTheme.typography.labelSmall)
                    Text("Total: ₹${order.totalAmount.toLong()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Button(onClick = onViewOrders, modifier = Modifier.fillMaxWidth()) { Text(strings.orderHistory) }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBackHome, modifier = Modifier.fillMaxWidth()) { Text(strings.navHome) }
    }
}

@Composable
fun OrdersScreen(
    activeRole: UserRole,
    buyerOrders: List<OrderRecord>,
    sellerOrders: List<OrderRecord>,
    deliveryOrders: List<OrderRecord>,
    onUpdateOrderStatus: (String, String) -> Unit,
    onRequestRefund: (String) -> Unit,
    onApproveRefund: (String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var tabIndex by remember { mutableIntStateOf(if (activeRole == UserRole.DELIVERY_PARTNER) 2 else if (activeRole.isBusinessSuiteRole) 1 else 0) }
    var invoiceOrder by remember { mutableStateOf<OrderRecord?>(null) }

    val displayedOrders = when (tabIndex) {
        1 -> sellerOrders
        2 -> deliveryOrders
        else -> buyerOrders
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Purchases (${buyerOrders.size})") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Seller (${sellerOrders.size})") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Delivery (${deliveryOrders.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (displayedOrders.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.emptyOrders, modifier = Modifier.padding(20.dp))
                    }
                }
            } else {
                items(displayedOrders, key = { it.id }) { order ->
                    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.businessName, style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = order.paymentStatus,
                                    containerColor = if (order.paymentStatus == "SANDBOX_VERIFIED") VerifiedEmeraldContainer else SandboxAmberContainer,
                                    contentColor = if (order.paymentStatus == "SANDBOX_VERIFIED") VerifiedEmerald else SandboxAmber
                                )
                            }
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                            Text("₹${order.totalAmount.toLong()} • ${order.paymentMethod} • ${order.deliveryCity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OrderProgressStepper(order.orderStatus)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { invoiceOrder = order }) {
                                    Icon(Icons.Filled.Receipt, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.digitalInvoice)
                                }
                                if (tabIndex == 0 && order.paymentStatus == "SANDBOX_VERIFIED") {
                                    OutlinedButton(onClick = { onRequestRefund(order.id) }) {
                                        Text(strings.requestRefund)
                                    }
                                }
                                if (tabIndex >= 1 && order.orderStatus !in listOf("DELIVERED", "CANCELLED")) {
                                    val next = when (order.orderStatus) {
                                        "PLACED" -> "CONFIRMED"
                                        "CONFIRMED" -> "PACKED"
                                        "PACKED" -> "OUT_FOR_DELIVERY"
                                        else -> "DELIVERED"
                                    }
                                    Button(onClick = { onUpdateOrderStatus(order.id, next) }) {
                                        Text("Mark $next")
                                    }
                                }
                                if (tabIndex == 1 && order.paymentStatus == "REFUND_REQUESTED") {
                                    Button(onClick = { onApproveRefund(order.id) }) {
                                        Text("Approve Sandbox Refund")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    invoiceOrder?.let { ord ->
        AlertDialog(
            onDismissRequest = { invoiceOrder = null },
            title = { Text("${strings.digitalInvoice} • ${strings.sandboxBadge}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Order ID: ${ord.id}")
                    Text("Seller: ${ord.businessName}")
                    Text("Buyer: ${ord.buyerName}")
                    Text("Delivery: ${ord.deliveryAddressSummary}")
                    Text("Items: ${ord.itemsSummary}")
                    Text("Method: ${ord.paymentMethod} (${ord.paymentStatus})")
                    Text("Ref: ${ord.transactionRef}")
                    Text("Total: ₹${ord.totalAmount.toLong()}", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { Button(onClick = { invoiceOrder = null }) { Text("Close") } }
        )
    }
}

@Composable
fun BookingsScreen(
    customerBookings: List<BookingRecord>,
    providerBookings: List<BookingRecord>,
    onUpdateBooking: (String, String, Double?) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var tab by remember { mutableIntStateOf(0) }
    val itemsList = if (tab == 0) customerBookings else providerBookings

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("My Requests (${customerBookings.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Provider Inbox (${providerBookings.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (itemsList.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Text("No appointments or quotation requests yet.", modifier = Modifier.padding(20.dp))
                    }
                }
            } else {
                items(itemsList, key = { it.id }) { booking ->
                    var quoteDialog by remember { mutableStateOf(false) }
                    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(booking.bookingType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                StatusPill(booking.status, SandboxAmberContainer, SandboxAmber)
                            }
                            Text(booking.listingTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${booking.businessName} • ${booking.scheduledSlot} • ${booking.city}", style = MaterialTheme.typography.bodySmall)
                            if (booking.notes.isNotBlank()) Text("Notes: ${booking.notes}", style = MaterialTheme.typography.bodySmall)
                            Text("Quote / Est: ₹${booking.quotedAmount.toLong()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                            if (booking.status !in listOf("COMPLETED", "CANCELLED")) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (tab == 0) {
                                        if (booking.status == "QUOTED") {
                                            Button(onClick = { onUpdateBooking(booking.id, "CONFIRMED", null) }) {
                                                Text("Accept Quote")
                                            }
                                        }
                                        OutlinedButton(onClick = { onUpdateBooking(booking.id, "CANCELLED", null) }) {
                                            Text(strings.cancel)
                                        }
                                    } else {
                                        if (booking.bookingType == "QUOTATION" && booking.status == "REQUESTED") {
                                            Button(onClick = { quoteDialog = true }) { Text("Send Quote") }
                                        } else if (booking.status != "COMPLETED") {
                                            Button(onClick = {
                                                val next = if (booking.status == "REQUESTED" || booking.status == "QUOTED") "CONFIRMED" else "COMPLETED"
                                                onUpdateBooking(booking.id, next, null)
                                            }) {
                                                Text(if (booking.status == "CONFIRMED") "Mark Completed" else "Confirm")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (quoteDialog) {
                        var amtText by remember { mutableStateOf("${booking.quotedAmount.toLong()}") }
                        AlertDialog(
                            onDismissRequest = { quoteDialog = false },
                            title = { Text("Send Quotation Estimate") },
                            text = {
                                OutlinedTextField(
                                    value = amtText,
                                    onValueChange = { amtText = it },
                                    label = { Text("Quoted Amount (₹)") }
                                )
                            },
                            confirmButton = {
                                Button(onClick = {
                                    val amt = amtText.toDoubleOrNull() ?: booking.quotedAmount
                                    onUpdateBooking(booking.id, "QUOTED", amt)
                                    quoteDialog = false
                                }) { Text(strings.submit) }
                            },
                            dismissButton = { TextButton(onClick = { quoteDialog = false }) { Text(strings.cancel) } }
                        )
                    }
                }
            }
        }
    }
}
