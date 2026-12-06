package com.example

import com.example.model.RoverKioskState
import com.example.network.OkHttpRoverStatusDataSource
import com.example.network.RoverDelivery
import com.example.network.RoverDestination
import com.example.network.RoverFetchResult
import com.example.network.RoverStatusDataSource
import com.example.network.RoverStatusPayload
import com.example.ui.components.QrMatrixProvider
import com.example.viewmodel.KioskViewModel
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class KioskViewModelTest {

    @Test
    fun `kioskViewModel exposes public no-arg constructor for ViewModelProvider`() {
        val ctor = KioskViewModel::class.java.getDeclaredConstructor()
        assertNotNull(ctor)
    }

    @Test
    fun `json parser reads raw instead of state even when state is AVOIDING`() {
        val json = """
            {
              "state": "AVOIDING",
              "raw": "WAITING",
              "dest": 1,
              "dests": [
                {"n": "Loading Bay", "r": "101"},
                {"n": "Reception", "r": "102"}
              ],
              "d": {
                "id": "A1B2",
                "otp": "482916",
                "token": "abc123token",
                "left": 245,
                "verified": false,
                "active": true,
                "tries": 1,
                "max": 3
              }
            }
        """.trimIndent()

        val parsed = OkHttpRoverStatusDataSource.parseStatusJson(json)
        assertNotNull(parsed)
        assertEquals("WAITING", parsed!!.raw)
        assertEquals(1, parsed.dest)
        assertEquals("Reception", parsed.dests[1].n)
        assertEquals("102", parsed.dests[1].r)
        assertEquals("A1B2", parsed.d.id)
        assertEquals("482916", parsed.d.otp)
        assertEquals("abc123token", parsed.d.token)
        assertEquals(245, parsed.d.left)
        assertFalse(parsed.d.verified)
        assertTrue(parsed.d.active)
        assertEquals(1, parsed.d.tries)
        assertEquals(3, parsed.d.max)
    }

    @Test
    fun `state rules evaluate in exact priority order`() {
        val dests = listOf(RoverDestination(n = "Lab", r = "204"))

        // 1. d.verified -> DELIVERY_COMPLETE; clears QR and OTP
        val verifiedState = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(
                    id = "X9",
                    otp = "123456",
                    token = "tok",
                    left = 100,
                    verified = true,
                    active = true,
                ),
            ),
        )
        assertEquals(RoverKioskState.DELIVERY_COMPLETE, verifiedState.kioskState)
        assertEquals("", verifiedState.qrPayload)
        assertEquals("", verifiedState.spacedOtp)

        // 2. !d.active -> IDLE
        val idleState = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(id = "X9", otp = "123456", token = "tok", verified = false, active = false),
            ),
        )
        assertEquals(RoverKioskState.IDLE, idleState.kioskState)
        assertEquals("", idleState.qrPayload)
        assertEquals("", idleState.spacedOtp)

        // 3. d.active && raw == WAITING -> ARRIVED with spaced OTP, mm:ss, QR payload
        val arrivedState = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(
                    id = "A1B2",
                    otp = "482916",
                    token = "xyz789",
                    left = 125,
                    verified = false,
                    active = true,
                    tries = 0,
                    max = 3,
                ),
            ),
        )
        assertEquals(RoverKioskState.ARRIVED, arrivedState.kioskState)
        assertEquals("#A1B2", arrivedState.deliveryReference)
        assertEquals(1, arrivedState.routeSlot)
        assertEquals("Lab", arrivedState.destinationName)
        assertEquals("204", arrivedState.destinationRoom)
        assertEquals("4 8 2 9 1 6", arrivedState.spacedOtp)
        assertEquals("http://192.168.4.1/v?t=xyz789", arrivedState.qrPayload)
        assertEquals("02:05", arrivedState.formattedCountdownMmSs)

        // 4. d.active && raw != WAITING -> IN_PROGRESS, no QR
        val inProgressState = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "MOVING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(id = "A1B2", otp = "482916", token = "xyz789", verified = false, active = true),
            ),
        )
        assertEquals(RoverKioskState.IN_PROGRESS, inProgressState.kioskState)
        assertEquals("", inProgressState.qrPayload)
        assertEquals("", inProgressState.spacedOtp)
    }

    @Test
    fun `edge cases handle empty token, left zero, negative left, and too many attempts`() {
        val dests = listOf(RoverDestination(n = "Room", r = "102"))

        val emptyToken = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(id = "1", otp = "123456", token = "", left = -1, active = true, max = 3),
            ),
        )
        assertTrue(emptyToken.codeUnavailable)
        assertEquals("", emptyToken.qrPayload)
        assertTrue(emptyToken.countdownSeconds < 0)

        val expired = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(id = "1", otp = "123456", token = "tok", left = 0, active = true, max = 3),
            ),
        )
        assertTrue(expired.codeExpired)
        assertEquals("", expired.qrPayload)
        assertEquals("", expired.spacedOtp)

        val tooMany = KioskViewModel.mapPayloadToUiState(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = dests,
                d = RoverDelivery(id = "1", otp = "123456", token = "tok", left = 90, active = true, tries = 3, max = 3),
            ),
        )
        assertTrue(tooMany.tooManyAttempts)
        assertEquals("", tooMany.qrPayload)
        assertEquals("", tooMany.spacedOtp)
    }

    @Test
    fun `zxing qr matrix encodes and decodes exact verify payload with quiet zone`() {
        val payload = QrMatrixProvider.buildVerifyPayload("rover-tok-99")
        assertEquals("http://192.168.4.1/v?t=rover-tok-99", payload)

        val matrix = QrMatrixProvider.encodeToken("rover-tok-99")
        assertNotNull(matrix)
        val size = matrix!!.size

        // Quiet zone top row must be white (false)
        for (x in 0 until size) {
            assertFalse(matrix.modules[x])
        }

        // Decode with ZXing QRCodeReader (8px per module for HybridBinarizer) to confirm valid QR
        val scale = 8
        val imgSize = size * scale
        val pixels = IntArray(imgSize * imgSize) { idx ->
            val mx = (idx % imgSize) / scale
            val my = (idx / imgSize) / scale
            if (matrix.modules[my * size + mx]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(imgSize, imgSize, pixels)))
        val decoded = QRCodeReader().decode(bitmap)
        assertEquals("http://192.168.4.1/v?t=rover-tok-99", decoded.text)
    }

    @Test
    fun `failure keeps last state under 3 seconds then switches to not connected and handles 401`() = runBlocking {
        var nowMs = 1_000L
        var nextResult: RoverFetchResult = RoverFetchResult.Success(
            RoverStatusPayload(
                raw = "WAITING",
                dest = 0,
                dests = listOf(RoverDestination(n = "Office", r = "105")),
                d = RoverDelivery(id = "77", otp = "112233", token = "t77", left = 180, active = true, max = 3),
            ),
        )
        val dataSource = object : RoverStatusDataSource {
            override suspend fun fetchStatus(): RoverFetchResult = nextResult
        }
        val vm = KioskViewModel(
            dataSource = dataSource,
            clockMs = { nowMs },
            autoStartPolling = false,
        )

        vm.pollOnce()
        assertEquals(RoverKioskState.ARRIVED, vm.uiState.value.kioskState)

        // Failure within 3 seconds preserves ARRIVED state
        nowMs = 2_500L
        nextResult = RoverFetchResult.Failure("timeout")
        vm.pollOnce()
        assertEquals(RoverKioskState.ARRIVED, vm.uiState.value.kioskState)

        // Failure at >= 3 seconds switches to NOT_CONNECTED
        nowMs = 4_000L
        vm.pollOnce()
        assertEquals(RoverKioskState.NOT_CONNECTED, vm.uiState.value.kioskState)
        assertEquals("", vm.uiState.value.qrPayload)
        assertEquals("", vm.uiState.value.spacedOtp)

        // HTTP 401 -> UNAUTHORIZED
        nextResult = RoverFetchResult.Unauthorized
        vm.pollOnce()
        assertEquals(RoverKioskState.UNAUTHORIZED, vm.uiState.value.kioskState)
    }

    @Test
    fun `concurrent pollOnce calls never overlap requests`() = runBlocking {
        val inFlight = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val dataSource = object : RoverStatusDataSource {
            override suspend fun fetchStatus(): RoverFetchResult {
                val active = inFlight.incrementAndGet()
                maxConcurrent.updateAndGet { maxOf(it, active) }
                delay(40)
                inFlight.decrementAndGet()
                return RoverFetchResult.Success(RoverStatusPayload(raw = "IDLE"))
            }
        }
        val vm = KioskViewModel(
            dataSource = dataSource,
            clockMs = { 100L },
            autoStartPolling = false,
        )

        val a = async { vm.pollOnce() }
        val b = async { vm.pollOnce() }
        a.await()
        b.await()

        assertEquals(1, maxConcurrent.get())
    }
}
