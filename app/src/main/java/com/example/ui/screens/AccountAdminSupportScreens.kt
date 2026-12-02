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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.AuditLog
import com.example.data.model.BusinessWorkspace
import com.example.data.model.FavoriteItem
import com.example.data.model.MarketplaceListing
import com.example.data.model.OfflineDraft
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.SandboxAmber
import com.example.ui.theme.SandboxAmberContainer
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer

@Composable
fun ProfileAndRolesScreen(
    profile: UserProfile?,
    favorites: List<FavoriteItem>,
    onSaveProfile: (name: String, phone: String, city: String, roles: List<String>, activeRole: String) -> Unit,
    onOpenListing: (String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var name by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
    var phone by remember(profile) { mutableStateOf(profile?.phone ?: "") }
    var city by remember(profile) { mutableStateOf(profile?.city ?: "Srinagar") }
    var selectedRoles by remember(profile) {
        mutableStateOf(profile?.roles?.toSet() ?: setOf(UserRole.CUSTOMER.key))
    }
    var activeRole by remember(profile) {
        mutableStateOf(profile?.activeRole ?: UserRole.CUSTOMER.key)
    }

    val nonAdminRoles = UserRole.entries.filter { it != UserRole.ADMIN }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.navProfile, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Primary City") }, modifier = Modifier.fillMaxWidth())
                    Text("Account Roles (Single account, multiple roles)", style = MaterialTheme.typography.titleSmall)
                    nonAdminRoles.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { role ->
                                val held = selectedRoles.contains(role.key)
                                FilterChip(
                                    selected = held,
                                    onClick = {
                                        val next = selectedRoles.toMutableSet()
                                        if (held && next.size > 1) next.remove(role.key) else next.add(role.key)
                                        selectedRoles = next
                                        if (!next.contains(activeRole)) activeRole = next.first()
                                    },
                                    label = { Text(role.label(strings)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onSaveProfile(name, phone, city, selectedRoles.toList(), activeRole) },
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_btn")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
        item {
            Text("${strings.favorites} (${favorites.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(favorites, key = { it.id }) { fav ->
            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fav.title, style = MaterialTheme.typography.titleSmall)
                        Text("${fav.sellerName} • ₹${fav.price.toLong()}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onOpenListing(fav.listingId) }) { Text("View") }
                }
            }
        }
    }
}

@Composable
fun SettingsPrivacyScreen(
    profile: UserProfile?,
    darkMode: Boolean,
    offlineMode: Boolean,
    offlineDrafts: List<OfflineDraft>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onUpdateConsent: (Boolean) -> Unit,
    onSaveOfflineDraft: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalNexoraStrings.current
    val lang = LocalAppLanguage.current
    var consent by remember(profile) { mutableStateOf(profile?.consentAccepted ?: true) }
    var showExportDialog by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text(strings.settings, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }

        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.selectLanguage} (Urdu activates full RTL)", style = MaterialTheme.typography.titleMedium)
                    LanguageSelectorRow(current = lang, onSelect = onSelectLanguage)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Navy Theme", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.offlineDraftMode, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = offlineMode, onCheckedChange = onToggleOfflineMode)
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Offline Drafts (${offlineDrafts.size} synced)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Quick Draft Note / Quote") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (draftTitle.isNotBlank()) {
                                onSaveOfflineDraft("NOTE", draftTitle, "Queued via Nexora offline sync")
                                draftTitle = ""
                            }
                        }
                    ) { Text("Save Draft & Sync") }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy & Data Governance", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consent, onCheckedChange = {
                            consent = it
                            onUpdateConsent(it)
                        })
                        Text(strings.privacyConsent, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { showExportDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.exportMyData)
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Text(strings.signOut)
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(strings.exportMyData) },
            text = {
                Text(
                    "UID: ${profile?.userId}\nName: ${profile?.displayName}\nEmail: ${profile?.email}\nCity: ${profile?.city}\nRoles: ${profile?.roles?.joinToString(", ")}\nLanguage: ${profile?.language}"
                )
            },
            confirmButton = { Button(onClick = { showExportDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
fun SupportCentreScreen(
    tickets: List<SupportTicket>,
    onSubmitTicket: (type: String, subject: String, desc: String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    var ticketType by remember { mutableStateOf("SUPPORT") }
    var subject by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(strings.supportCentre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }

        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Platform Integration Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "• Live on Android: Google Sign-In, Cloud Firestore RBAC & Tenant Isolation, Multilingual EN/HI/RTL Urdu, NEXORA AI (Firebase AI Logic), Offline Persistence.\n" +
                            "• Sandbox Test Mode: Razorpay-style UPI/Card/NetBanking checkout with idempotency & digital invoices (no live charges).\n" +
                            "• External Production Setup Needed: Razorpay Merchant Secret + Webhook backend, PostgreSQL/iOS/Web clients, FCM Push & SMTP Email relays.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Raise Complaint, Dispute, or Fraud Report", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SUPPORT", "COMPLAINT", "DISPUTE", "FRAUD_REPORT").forEach { t ->
                            FilterChip(selected = ticketType == t, onClick = { ticketType = t }, label = { Text(t.take(9)) })
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (subject.isNotBlank() && desc.isNotBlank()) {
                                onSubmitTicket(ticketType, subject, desc)
                                subject = ""
                                desc = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.submit) }
                }
            }
        }

        items(tickets, key = { it.id }) { t ->
            Surface(shape = RoundedCornerShape(14.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(t.ticketType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                        StatusPill(t.status, SandboxAmberContainer, SandboxAmber)
                    }
                    Text(t.subject, style = MaterialTheme.typography.titleSmall)
                    Text(t.description, style = MaterialTheme.typography.bodySmall)
                    if (t.resolutionNote.isNotBlank()) {
                        Text("Resolution: ${t.resolutionNote}", style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    businesses: List<BusinessWorkspace>,
    listings: List<MarketplaceListing>,
    tickets: List<SupportTicket>,
    users: List<UserProfile>,
    auditLogs: List<AuditLog>,
    onVerifyBusiness: (String, String) -> Unit,
    onModerateListing: (String, String) -> Unit,
    onResolveTicket: (String, String, String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Administrator Access Restricted", style = MaterialTheme.typography.titleLarge, color = DangerRed)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Ordinary user accounts cannot access the Administrator Panel.", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Businesses (${businesses.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Listings (${listings.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Tickets (${tickets.size})") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Logs (${auditLogs.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("${strings.adminPanel} • Users: ${users.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            when (tab) {
                0 -> items(businesses, key = { it.id }) { biz ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(biz.name, style = MaterialTheme.typography.titleSmall)
                                StatusPill(
                                    biz.verificationStatus,
                                    if (biz.verificationStatus == "VERIFIED") VerifiedEmeraldContainer else SandboxAmberContainer,
                                    if (biz.verificationStatus == "VERIFIED") VerifiedEmerald else SandboxAmber
                                )
                            }
                            Text("${biz.businessType} • ${biz.city}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onVerifyBusiness(biz.id, "VERIFIED") }) { Text("Verify Badge") }
                                OutlinedButton(onClick = { onVerifyBusiness(biz.id, "REJECTED") }) { Text("Reject") }
                            }
                        }
                    }
                }
                1 -> items(listings, key = { it.id }) { item ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                StatusPill(item.moderationStatus, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onModerateListing(item.id, "APPROVED") }) { Text("Approve") }
                                OutlinedButton(onClick = { onModerateListing(item.id, "REMOVED") }) { Text("Remove") }
                            }
                        }
                    }
                }
                2 -> items(tickets, key = { it.id }) { t ->
                    ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${t.ticketType}: ${t.subject}", style = MaterialTheme.typography.titleSmall)
                            Text(t.description, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onResolveTicket(t.id, "RESOLVED", "Resolved by Admin") }) { Text("Resolve") }
                                OutlinedButton(onClick = { onResolveTicket(t.id, "DISMISSED", "Dismissed after review") }) { Text("Dismiss") }
                            }
                        }
                    }
                }
                else -> items(auditLogs, key = { it.id }) { log ->
                    Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${log.action} • ${log.targetCollection}/${log.targetId.take(12)}", style = MaterialTheme.typography.labelMedium)
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
