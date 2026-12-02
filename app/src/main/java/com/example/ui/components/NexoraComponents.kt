package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.SandboxAmber
import com.example.ui.theme.SandboxAmberContainer
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexoraTopBar(
    title: String,
    activeRole: UserRole,
    cartCount: Int,
    unreadNotifications: Int,
    canGoBack: Boolean,
    onBack: () -> Unit,
    onOpenRoleSwitcher: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCycleLanguage: () -> Unit
) {
    val strings = LocalNexoraStrings.current
    val lang = LocalAppLanguage.current

    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        navigationIcon = {
            if (canGoBack) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("nav_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable(onClick = onOpenRoleSwitcher)
                        .testTag("role_switcher_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = strings.switchRole,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = activeRole.label(strings),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        actions = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                modifier = Modifier
                    .clickable(onClick = onCycleLanguage)
                    .testTag("topbar_lang_toggle")
            ) {
                Text(
                    text = lang.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("topbar_notifications")) {
                BadgedBox(badge = {
                    if (unreadNotifications > 0) Badge { Text("$unreadNotifications") }
                }) {
                    Icon(Icons.Filled.Notifications, contentDescription = strings.notifications)
                }
            }
            IconButton(onClick = onOpenCart, modifier = Modifier.testTag("topbar_cart")) {
                BadgedBox(badge = {
                    if (cartCount > 0) Badge { Text("$cartCount") }
                }) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSwitcherBottomSheet(
    activeRole: UserRole,
    userRoles: List<UserRole>,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSelectRole: (UserRole) -> Unit
) {
    val strings = LocalNexoraStrings.current
    val availableRoles = buildList {
        UserRole.entries.forEach { role ->
            if (role != UserRole.ADMIN || isAdmin) add(role)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = strings.switchRole,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.activeWorkspace,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            availableRoles.forEach { role ->
                val isSelected = role == activeRole
                val isHeld = userRoles.contains(role) || (role == UserRole.ADMIN && isAdmin)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectRole(role)
                            onDismiss()
                        }
                        .testTag("switch_role_${role.key.lowercase()}"),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = role.label(strings),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = if (isHeld) "Enabled on this account" else "Tap to add & switch role",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun StatusPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun VerifiedBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = VerifiedEmeraldContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = text,
                tint = VerifiedEmerald,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = VerifiedEmerald
            )
        }
    }
}

@Composable
fun DemoDataBadge() {
    val strings = LocalNexoraStrings.current
    StatusPill(
        text = strings.demoLabel,
        containerColor = SandboxAmberContainer,
        contentColor = SandboxAmber
    )
}

@Composable
fun SandboxModeBanner() {
    val strings = LocalNexoraStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SandboxAmberContainer
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = strings.sandboxBadge,
                style = MaterialTheme.typography.labelMedium,
                color = SandboxAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.sandboxDisclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F)
            )
        }
    }
}

@Composable
fun ListingArtImage(imageKey: String, contentDescription: String, modifier: Modifier = Modifier) {
    val resId = when (imageKey) {
        "hero" -> R.drawable.hero_kashmir_commerce_1796225490363
        "ecosystem" -> R.drawable.welcome_ecosystem_art_1796225490439
        else -> R.drawable.kashmir_local_crafts_1796225490981
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
fun LanguageSelectorRow(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
            FilterChip(
                selected = current == lang,
                onClick = { onSelect(lang) },
                label = { Text(lang.displayLabel) },
                modifier = Modifier.testTag("settings_lang_${lang.code.lowercase()}")
            )
        }
    }
}

@Composable
fun OrderProgressStepper(currentStatus: String) {
    val steps = listOf("PLACED", "CONFIRMED", "PACKED", "OUT_FOR_DELIVERY", "DELIVERED")
    val currentIdx = steps.indexOf(currentStatus).coerceAtLeast(0)
    if (currentStatus == "CANCELLED") {
        StatusPill("CANCELLED", DangerRedContainer, DangerRed)
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, step ->
            val reached = idx <= currentIdx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (reached) AccentBlue else MaterialTheme.colorScheme.outline),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = step.replace("_", " ").take(10),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RevenueVsExpenseChart(
    revenue: Double,
    expenses: Double,
    modifier: Modifier = Modifier
) {
    val strings = LocalNexoraStrings.current
    val maxVal = maxOf(revenue, expenses, 1.0).toFloat()
    val revColor = AccentBlue
    val expColor = SandboxAmber
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val barWidth = size.width * 0.24f
            val revHeight = ((revenue.toFloat() / maxVal) * (size.height - 16f)).coerceAtLeast(8f)
            val expHeight = ((expenses.toFloat() / maxVal) * (size.height - 16f)).coerceAtLeast(8f)
            val leftX = size.width * 0.2f
            val rightX = size.width * 0.56f

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(leftX, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = revColor,
                topLeft = Offset(leftX, size.height - revHeight),
                size = Size(barWidth, revHeight),
                cornerRadius = CornerRadius(14f, 14f)
            )

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(rightX, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = expColor,
                topLeft = Offset(rightX, size.height - expHeight),
                size = Size(barWidth, expHeight),
                cornerRadius = CornerRadius(14f, 14f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("${strings.revenue}: ₹${revenue.toLong()}", style = MaterialTheme.typography.labelSmall, color = revColor)
            Text("${strings.expenses}: ₹${expenses.toLong()}", style = MaterialTheme.typography.labelSmall, color = expColor)
        }
    }
}
