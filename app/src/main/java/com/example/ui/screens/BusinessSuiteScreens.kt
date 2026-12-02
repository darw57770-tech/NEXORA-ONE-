package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.data.model.BusinessRecord
import com.example.data.model.BusinessWorkspace
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceListing
import com.example.data.model.OrderRecord
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.RevenueVsExpenseChart
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.SandboxAmber
import com.example.ui.theme.SandboxAmberContainer
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer

@Composable
fun BusinessDashboardScreen(
    myBusinesses: List<BusinessWorkspace>,
    selectedBusinessId: String?,
    myListings: List<MarketplaceListing>,
    sellerOrders: List<OrderRecord>,
    businessRecords: List<BusinessRecord>,
    onSelectBusiness: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    val activeBiz = myBusinesses.firstOrNull { it.id == selectedBusinessId } ?: myBusinesses.firstOrNull()
    val revenue = remember(sellerOrders, businessRecords) {
        sellerOrders.filter { it.paymentStatus == "SANDBOX_VERIFIED" }.sumOf { it.totalAmount } +
            businessRecords.filter { it.recordType == "INVOICE" && it.status == "PAID" }.sumOf { it.amount }
    }
    val expenses = remember(businessRecords) {
        businessRecords.filter { it.recordType == "EXPENSE" }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navBusiness, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = { onNavigate("business_register") }) {
                    Text("+ ${strings.registerBusiness}")
                }
            }
        }

        if (myBusinesses.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("No business workspace registered yet", style = MaterialTheme.typography.titleMedium)
                        Text("Register your shop, enterprise, contracting firm, or service agency to unlock private CRM, inventory, and P&L tools.")
                        Button(onClick = { onNavigate("business_register") }) { Text(strings.registerBusiness) }
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(myBusinesses, key = { it.id }) { biz ->
                        FilterChip(
                            selected = biz.id == activeBiz?.id,
                            onClick = { onSelectBusiness(biz.id) },
                            label = { Text(biz.name) }
                        )
                    }
                }
            }

            activeBiz?.let { biz ->
                item {
                    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(biz.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                if (biz.verificationStatus == "VERIFIED") {
                                    VerifiedBadge(strings.verifiedBadge)
                                } else {
                                    StatusPill(biz.verificationStatus, SandboxAmberContainer, SandboxAmber)
                                }
                            }
                            Text("${biz.businessType} • ${biz.category} • ${biz.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Plan: ${biz.subscriptionTier} Workspace", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.profitAndLoss, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        RevenueVsExpenseChart(revenue = revenue, expenses = expenses)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${strings.netProfit}: ₹${(revenue - expenses).toLong()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Listings: ${myListings.size} • Orders: ${sellerOrders.size}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate("inventory") }, modifier = Modifier.weight(1f)) { Text(strings.inventory) }
                        Button(onClick = { onNavigate("crm_ops") }, modifier = Modifier.weight(1f)) { Text(strings.crmAndOps) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onNavigate("reports_invoices") }, modifier = Modifier.weight(1f)) { Text(strings.financialReports) }
                        OutlinedButton(onClick = { onNavigate("orders") }, modifier = Modifier.weight(1f)) { Text(strings.orderHistory) }
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessRegistrationScreen(
    isBusy: Boolean,
    onRegister: (name: String, type: String, category: String, city: String, desc: String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Srinagar") }
    var desc by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("RETAIL_SHOP") }
    var selectedCategory by remember { mutableStateOf(MarketplaceCategory.LOCAL_PRODUCTS.key) }

    val types = listOf("RETAIL_SHOP", "CONTRACTOR", "SERVICE_PROVIDER", "WHOLESALE", "ENTERPRISE")
    val categories = MarketplaceCategory.entries.filter { it != MarketplaceCategory.ALL }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.registerBusiness, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "New businesses start as PENDING until verified by an Administrator.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business / Shop Name") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Text("Business Type", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(types) { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.replace("_", " ")) })
                }
            }
        }
        item {
            Text("Primary Category", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { c ->
                    FilterChip(selected = selectedCategory == c.key, onClick = { selectedCategory = c.key }, label = { Text(c.enLabel) })
                }
            }
        }
        item {
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Region") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Business Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = { if (name.isNotBlank() && desc.isNotBlank()) onRegister(name, selectedType, selectedCategory, city, desc) },
                enabled = !isBusy && name.isNotBlank() && desc.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_business_reg")
            ) {
                Text(strings.registerBusiness)
            }
        }
    }
}

@Composable
fun InventoryScreen(
    activeBusiness: BusinessWorkspace?,
    myListings: List<MarketplaceListing>,
    onCreateListing: (BusinessWorkspace, String, String, String, String, Double, Double, Long, String, String) -> Unit,
    onUpdateStockPrice: (String, Double, Long) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (activeBusiness != null) {
                FloatingActionButton(onClick = { showCreate = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add product or service")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(strings.inventory, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (activeBusiness == null) {
                    Text("Register a business first to manage inventory.", color = MaterialTheme.colorScheme.error)
                }
            }
            items(myListings, key = { it.id }) { item ->
                var editDialog by remember { mutableStateOf(false) }
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { editDialog = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("${item.category} • ${item.listingType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${item.price.toLong()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Stock: ${item.stock}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (editDialog) {
                    var priceTxt by remember { mutableStateOf("${item.price.toLong()}") }
                    var stockTxt by remember { mutableStateOf("${item.stock}") }
                    AlertDialog(
                        onDismissRequest = { editDialog = false },
                        title = { Text("Update Stock & Price") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = priceTxt, onValueChange = { priceTxt = it }, label = { Text("Price (₹)") })
                                OutlinedTextField(value = stockTxt, onValueChange = { stockTxt = it }, label = { Text("Stock Qty") })
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                onUpdateStockPrice(item.id, priceTxt.toDoubleOrNull() ?: item.price, stockTxt.toLongOrNull() ?: item.stock)
                                editDialog = false
                            }) { Text(strings.save) }
                        },
                        dismissButton = { TextButton(onClick = { editDialog = false }) { Text(strings.cancel) } }
                    )
                }
            }
        }
    }

    if (showCreate && activeBusiness != null) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("499") }
        var stock by remember { mutableStateOf("25") }
        var unit by remember { mutableStateOf("Unit") }
        var type by remember { mutableStateOf("PRODUCT") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Add Product / Service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = type == "PRODUCT", onClick = { type = "PRODUCT" }, label = { Text("Product") })
                        FilterChip(selected = type == "SERVICE", onClick = { type = "SERVICE" }, label = { Text("Service") })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (₹)") })
                    OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock") })
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit Label (e.g. Kg, Visit)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    val s = stock.toLongOrNull() ?: 1L
                    if (title.isNotBlank() && desc.isNotBlank()) {
                        onCreateListing(activeBusiness, title, desc, activeBusiness.category, type, p, p, s, activeBusiness.city, unit)
                        showCreate = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CrmAndOpsScreen(
    activeBusiness: BusinessWorkspace?,
    records: List<BusinessRecord>,
    onAddRecord: (businessId: String, type: String, title: String, subtitle: String, amount: Double, status: String) -> Unit,
    onUpdateStatus: (businessId: String, recordId: String, status: String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    val tabs = listOf("CUSTOMER", "SUPPLIER", "EMPLOYEE", "PROJECT")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    val currentType = tabs[selectedTab]
    val filtered = remember(records, currentType) { records.filter { it.recordType == currentType } }

    Scaffold(
        floatingActionButton = {
            if (activeBusiness != null) {
                FloatingActionButton(onClick = { showAdd = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add $currentType")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeBusiness == null) {
                    item { Text("Register a business first to access private workspace records.") }
                } else if (filtered.isEmpty()) {
                    item { Text("No $currentType records yet. Tap + to add one.") }
                } else {
                    items(filtered, key = { it.id }) { rec ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                    Text(rec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (rec.amount > 0) Text("₹${rec.amount.toLong()}", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(onClick = {
                                    val next = if (rec.status == "ACTIVE" || rec.status == "OPEN") "COMPLETED" else "ACTIVE"
                                    onUpdateStatus(activeBusiness.id, rec.id, next)
                                }) {
                                    Text(rec.status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd && activeBusiness != null) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add $currentType") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name / Title") })
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Role / Contact / Task") })
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Value / Budget (₹)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddRecord(activeBusiness.id, currentType, title, subtitle, amount.toDoubleOrNull() ?: 0.0, "ACTIVE")
                        showAdd = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ReportsAndInvoicesScreen(
    activeBusiness: BusinessWorkspace?,
    records: List<BusinessRecord>,
    sellerOrders: List<OrderRecord>,
    onAddFinancialRecord: (businessId: String, type: String, title: String, subtitle: String, amount: Double, status: String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var showAdd by remember { mutableStateOf<String?>(null) }
    val expenses = remember(records) { records.filter { it.recordType == "EXPENSE" } }
    val invoices = remember(records) { records.filter { it.recordType == "INVOICE" } }
    val totalRev = sellerOrders.filter { it.paymentStatus == "SANDBOX_VERIFIED" }.sumOf { it.totalAmount } +
        invoices.filter { it.status == "PAID" }.sumOf { it.amount }
    val totalExp = expenses.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.financialReports, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.profitAndLoss, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    RevenueVsExpenseChart(revenue = totalRev, expenses = totalExp)
                    Text("${strings.netProfit}: ₹${(totalRev - totalExp).toLong()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (activeBusiness != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showAdd = "EXPENSE" }, modifier = Modifier.weight(1f)) { Text("+ Log Expense") }
                    OutlinedButton(onClick = { showAdd = "INVOICE" }, modifier = Modifier.weight(1f)) { Text("+ Create Invoice") }
                }
            }
        }
        items(expenses + invoices, key = { it.id }) { rec ->
            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rec.recordType}: ${rec.title}", style = MaterialTheme.typography.titleSmall)
                        Text(rec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("₹${rec.amount.toLong()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                            text = rec.status,
                            containerColor = if (rec.status == "PAID") VerifiedEmeraldContainer else SandboxAmberContainer,
                            contentColor = if (rec.status == "PAID") VerifiedEmerald else SandboxAmber
                        )
                    }
                }
            }
        }
    }

    showAdd?.let { recType ->
        if (activeBusiness != null) {
            var title by remember { mutableStateOf("") }
            var sub by remember { mutableStateOf("") }
            var amt by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAdd = null },
                title = { Text("New $recType") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Party") })
                        OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Description") })
                        OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount (₹)") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val a = amt.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && a > 0) {
                            onAddFinancialRecord(activeBusiness.id, recType, title, sub, a, "PAID")
                            showAdd = null
                        }
                    }) { Text(strings.save) }
                },
                dismissButton = { TextButton(onClick = { showAdd = null }) { Text(strings.cancel) } }
            )
        }
    }
}
