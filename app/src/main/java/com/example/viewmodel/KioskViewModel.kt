package com.example.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.KioskUiState
import com.example.model.RoverKioskState
import com.example.network.OkHttpRoverStatusDataSource
import com.example.network.RoverFetchResult
import com.example.network.RoverStatusDataSource
import com.example.network.RoverStatusPayload
import com.example.ui.components.QrMatrixProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class KioskViewModel(
    private val dataSource: RoverStatusDataSource,
    private val clockMs: () -> Long,
    autoStartPolling: Boolean,
) : ViewModel() {

    constructor() : this(
        dataSource = OkHttpRoverStatusDataSource(),
        clockMs = { SystemClock.elapsedRealtime() },
        autoStartPolling = true,
    )

    private val _uiState = MutableStateFlow(KioskUiState())
    val uiState: StateFlow<KioskUiState> = _uiState.asStateFlow()

    private val fetchMutex = Mutex()
    private var lastSuccessPayload: RoverStatusPayload? = null
    private var lastSuccessAtMs: Long? = null

    init {
        if (autoStartPolling) {
            viewModelScope.launch {
                while (isActive) {
                    val startedAt = clockMs()
                    pollOnce()
                    val elapsed = (clockMs() - startedAt).coerceAtLeast(0L)
                    val remainingDelay = (POLL_INTERVAL_MS - elapsed).coerceAtLeast(0L)
                    if (remainingDelay > 0L) {
                        delay(remainingDelay)
                    }
                }
            }
        }
    }

    suspend fun pollOnce() {
        fetchMutex.withLock {
            val result = dataSource.fetchStatus()
            val nowMs = clockMs()
            when (result) {
                is RoverFetchResult.Success -> {
                    lastSuccessPayload = result.payload
                    lastSuccessAtMs = nowMs
                    _uiState.value = mapPayloadToUiState(result.payload)
                }

                RoverFetchResult.Unauthorized -> {
                    lastSuccessPayload = null
                    lastSuccessAtMs = null
                    _uiState.value = KioskUiState(
                        kioskState = RoverKioskState.UNAUTHORIZED,
                    )
                }

                is RoverFetchResult.Failure -> {
                    val previous = lastSuccessPayload
                    val lastOkAt = lastSuccessAtMs
                    val withinGrace =
                        previous != null && lastOkAt != null && (nowMs - lastOkAt) < FAILURE_GRACE_MS
                    if (!withinGrace) {
                        lastSuccessPayload = null
                        lastSuccessAtMs = null
                        _uiState.value = KioskUiState(
                            kioskState = RoverKioskState.NOT_CONNECTED,
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val POLL_INTERVAL_MS = 1_000L
        const val FAILURE_GRACE_MS = 3_000L

        fun formatOtpWithSpaces(rawOtp: String): String {
            val compact = rawOtp.filterNot { it.isWhitespace() }
            if (compact.isEmpty()) return ""
            return compact.toCharArray().joinToString(" ")
        }

        fun mapPayloadToUiState(payload: RoverStatusPayload): KioskUiState {
            val delivery = payload.d
            val destination = payload.dests.getOrNull(payload.dest)
            val routeSlot = (payload.dest + 1).coerceAtLeast(1)
            val deliveryRef = if (delivery.id.isNotBlank()) "#${delivery.id}" else ""
            val destName = destination?.n.orEmpty()
            val destRoom = destination?.r.orEmpty()

            // STATE RULES (evaluate in order)
            // 1. d.verified -> DELIVERY COMPLETE; clear QR and OTP immediately
            if (delivery.verified) {
                return KioskUiState(
                    kioskState = RoverKioskState.DELIVERY_COMPLETE,
                    deliveryReference = deliveryRef,
                    destinationName = destName,
                    destinationRoom = destRoom,
                    routeSlot = routeSlot,
                    spacedOtp = "",
                    qrPayload = "",
                    countdownSeconds = -1,
                )
            }

            // 2. !d.active -> IDLE
            if (!delivery.active) {
                return KioskUiState(
                    kioskState = RoverKioskState.IDLE,
                    deliveryReference = deliveryRef,
                    destinationName = destName,
                    destinationRoom = destRoom,
                    routeSlot = routeSlot,
                    spacedOtp = "",
                    qrPayload = "",
                    countdownSeconds = -1,
                )
            }

            // 3. d.active && raw == "WAITING" -> ARRIVED
            if (payload.raw == "WAITING") {
                val tooManyAttempts = delivery.max > 0 && delivery.tries >= delivery.max
                val codeExpired = delivery.left == 0
                val tokenMissing = delivery.token.isBlank()

                val blocked = tooManyAttempts || codeExpired
                val qrPayload = if (!blocked && !tokenMissing) {
                    QrMatrixProvider.buildVerifyPayload(delivery.token)
                } else {
                    ""
                }
                val spacedOtp = if (!blocked) {
                    formatOtpWithSpaces(delivery.otp)
                } else {
                    ""
                }

                return KioskUiState(
                    kioskState = RoverKioskState.ARRIVED,
                    deliveryReference = deliveryRef,
                    destinationName = destName,
                    destinationRoom = destRoom,
                    routeSlot = routeSlot,
                    spacedOtp = spacedOtp,
                    qrPayload = qrPayload,
                    countdownSeconds = delivery.left,
                    codeExpired = codeExpired,
                    codeUnavailable = tokenMissing && !blocked,
                    tooManyAttempts = tooManyAttempts,
                )
            }

            // 4. d.active -> IN PROGRESS, no QR yet
            return KioskUiState(
                kioskState = RoverKioskState.IN_PROGRESS,
                deliveryReference = deliveryRef,
                destinationName = destName,
                destinationRoom = destRoom,
                routeSlot = routeSlot,
                spacedOtp = "",
                qrPayload = "",
                countdownSeconds = -1,
            )
        }
    }
}
