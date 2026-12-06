package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.model.KioskUiState
import com.example.model.RoverKioskState
import com.example.ui.screen.DeliveryKioskScreen
import com.example.ui.theme.SmartMateKioskTheme
import org.junit.Assert.assertEquals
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
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SMART-MATE", appName)
    }

    @Test
    fun `kiosk screen renders arrived rover state with existing testTags`() {
        val arrivedState = KioskUiState(
            kioskState = RoverKioskState.ARRIVED,
            deliveryReference = "#A1B2",
            destinationName = "Reception",
            destinationRoom = "102",
            routeSlot = 2,
            spacedOtp = "4 8 2 9 1 6",
            qrPayload = "http://192.168.4.1/v?t=token123",
            countdownSeconds = 125,
        )

        composeTestRule.setContent {
            SmartMateKioskTheme {
                DeliveryKioskScreen(uiState = arrivedState)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("route_metadata").assertTextContains("Route slot 2 · Delivery #A1B2")
        composeTestRule.onNodeWithTag("qr_code_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("otp_code_text").assertTextContains("4 8 2 9 1 6")
        composeTestRule.onNodeWithTag("countdown_text").assertTextContains("02:05")
        composeTestRule.onNodeWithTag("kiosk_footer").assertIsDisplayed()
    }
}
