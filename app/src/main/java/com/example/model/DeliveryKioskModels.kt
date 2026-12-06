package com.example.model

enum class RoverKioskState {
    DELIVERY_COMPLETE,
    IDLE,
    ARRIVED,
    IN_PROGRESS,
    NOT_CONNECTED,
    UNAUTHORIZED,
}

data class KioskUiState(
    val kioskState: RoverKioskState = RoverKioskState.NOT_CONNECTED,
    val deliveryReference: String = "",
    val destinationName: String = "",
    val destinationRoom: String = "",
    val routeSlot: Int = 1,
    val spacedOtp: String = "",
    val qrPayload: String = "",
    val countdownSeconds: Int = -1,
    val codeExpired: Boolean = false,
    val codeUnavailable: Boolean = false,
    val tooManyAttempts: Boolean = false,
) {
    val formattedCountdownMmSs: String
        get() {
            val safe = countdownSeconds.coerceAtLeast(0)
            val minutes = safe / 60
            val seconds = safe % 60
            return "%02d:%02d".format(minutes, seconds)
        }
}
