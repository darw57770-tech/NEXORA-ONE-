package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BusinessWorkspace
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.MarketplaceCategory
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.i18n.stringsFor
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.theme.NexoraOneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Nexora One`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nexora One", appName)
    }

    @Test
    fun `multilingual strings and Urdu RTL direction are configured`() {
        assertEquals(LayoutDirection.Ltr, AppLanguage.EN.layoutDirection)
        assertEquals(LayoutDirection.Ltr, AppLanguage.HI.layoutDirection)
        assertEquals(LayoutDirection.Rtl, AppLanguage.UR.layoutDirection)

        val en = stringsFor(AppLanguage.EN)
        val hi = stringsFor(AppLanguage.HI)
        val ur = stringsFor(AppLanguage.UR)
        assertEquals("NEXORA ONE", en.appName)
        assertEquals("नेक्सोरा वन", hi.appName)
        assertEquals("نیکزورا ون", ur.appName)
        assertEquals("گروسری", MarketplaceCategory.GROCERIES.localizedLabel("UR"))
        assertEquals("किराना", MarketplaceCategory.GROCERIES.localizedLabel("HI"))
    }

    @Test
    fun `role permissions classify business suite vs customer and admin`() {
        assertTrue(UserRole.BUSINESS_OWNER.isBusinessSuiteRole)
        assertTrue(UserRole.SHOPKEEPER.isBusinessSuiteRole)
        assertTrue(UserRole.CONTRACTOR.isBusinessSuiteRole)
        assertTrue(UserRole.SERVICE_PROVIDER.isBusinessSuiteRole)
        assertFalse(UserRole.CUSTOMER.isBusinessSuiteRole)
        assertFalse(UserRole.DELIVERY_PARTNER.isBusinessSuiteRole)
        assertFalse(UserRole.ADMIN.isBusinessSuiteRole)
        assertEquals(UserRole.CUSTOMER, UserRole.fromKey("UNKNOWN_ROLE"))
        assertEquals(UserRole.CONTRACTOR, UserRole.fromKey("CONTRACTOR"))
    }

    @Test
    fun `language switcher updates layout direction to RTL for Urdu`() {
        var currentLang by mutableStateOf(AppLanguage.EN)
        var observedDirection = LayoutDirection.Ltr

        composeTestRule.setContent {
            NexoraOneTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides currentLang.layoutDirection,
                    LocalNexoraStrings provides stringsFor(currentLang),
                    LocalAppLanguage provides currentLang
                ) {
                    observedDirection = LocalLayoutDirection.current
                    LanguageSelectorRow(
                        current = currentLang,
                        onSelect = { currentLang = it }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDirection)

        composeTestRule.onNodeWithTag("settings_lang_ur").performClick()
        composeTestRule.waitForIdle()

        assertEquals(AppLanguage.UR, currentLang)
        assertEquals(LayoutDirection.Rtl, observedDirection)
    }

    @Test
    fun `admin panel blocks non admin accounts and shows tabs for admins`() {
        var isAdmin by mutableStateOf(false)

        composeTestRule.setContent {
            NexoraOneTheme {
                CompositionLocalProvider(
                    LocalNexoraStrings provides stringsFor(AppLanguage.EN),
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    AdminPanelScreen(
                        isAdmin = isAdmin,
                        businesses = listOf(
                            BusinessWorkspace(id = "b1", ownerId = "u1", name = "Dal Lake Crafts", city = "Srinagar")
                        ),
                        listings = emptyList(),
                        tickets = emptyList(),
                        users = emptyList(),
                        auditLogs = emptyList(),
                        onVerifyBusiness = { _, _ -> },
                        onModerateListing = { _, _ -> },
                        onResolveTicket = { _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Administrator Access Restricted").assertIsDisplayed()

        isAdmin = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Businesses (1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dal Lake Crafts").assertIsDisplayed()
    }

    @Test
    fun `checkout screen calculates total and fires sandbox order callback`() {
        var placedMethod = ""
        var placedFailFlag = true
        val sampleCart = listOf(
            CartItem(id = "c1", title = "Pashmina Shawl", price = 1200.0, quantity = 2L),
            CartItem(id = "c2", title = "Kashmiri Kahwa", price = 200.0, quantity = 1L)
        )

        composeTestRule.setContent {
            NexoraOneTheme {
                CompositionLocalProvider(
                    LocalNexoraStrings provides stringsFor(AppLanguage.EN),
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    CheckoutScreen(
                        profile = UserProfile(displayName = "Ayaan", city = "Srinagar"),
                        cartItems = sampleCart,
                        addresses = listOf(
                            DeliveryAddress(id = "a1", street = "Lal Chowk", city = "Srinagar", pincode = "190001")
                        ),
                        isBusy = false,
                        onPlaceSandboxOrder = { _, _, _, method, simFail ->
                            placedMethod = method
                            placedFailFlag = simFail
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SANDBOX TEST MODE").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("place_sandbox_order_btn"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("₹2600").assertIsDisplayed()
        composeTestRule.onNodeWithTag("place_sandbox_order_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("UPI", placedMethod)
        assertFalse(placedFailFlag)
    }
}
