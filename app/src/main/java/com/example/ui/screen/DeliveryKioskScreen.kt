package com.example.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.model.KioskUiState
import com.example.model.RoverKioskState
import com.example.ui.components.KioskFooter
import com.example.ui.components.KioskOtpCard
import com.example.ui.components.KioskQrCard
import com.example.ui.components.KioskStateMessageCard
import com.example.ui.components.KioskStatusPill
import com.example.ui.theme.KioskBackground
import com.example.ui.theme.KioskDanger
import com.example.ui.theme.KioskHairline
import com.example.ui.theme.KioskOnBackground
import com.example.ui.theme.KioskSecondaryText
import com.example.ui.theme.KioskSuccess
import com.example.ui.theme.KioskTextStyles
import com.example.ui.theme.KioskWarning

@Composable
fun DeliveryKioskScreen(
    uiState: KioskUiState,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(KioskBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            val availableHeight = maxHeight
            val qrSize = when {
                availableHeight < 640.dp -> 156.dp
                availableHeight < 740.dp -> min(200.dp, availableHeight * 0.28f)
                else -> 224.dp
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .widthIn(max = 384.dp)
                    .fillMaxWidth()
                    .heightIn(min = availableHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                // Top Brand Wordmark & Arrival Status
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = KioskTextStyles.labelSm,
                        color = KioskSecondaryText,
                        textAlign = TextAlign.Center,
                    )

                    KioskStatusPill(state = uiState.kioskState)

                    val showRouteHeader =
                        uiState.kioskState != RoverKioskState.NOT_CONNECTED &&
                            uiState.kioskState != RoverKioskState.UNAUTHORIZED

                    if (showRouteHeader) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val destinationLine = formatDestinationLine(
                                name = uiState.destinationName,
                                room = uiState.destinationRoom,
                            )
                            if (destinationLine.isNotEmpty()) {
                                Text(
                                    text = destinationLine,
                                    style = KioskTextStyles.metadataMd,
                                    color = KioskOnBackground,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            val routeMetadata = if (uiState.deliveryReference.isNotEmpty()) {
                                stringResource(
                                    R.string.route_slot_delivery,
                                    uiState.routeSlot,
                                    uiState.deliveryReference,
                                )
                            } else {
                                stringResource(R.string.route_slot_only, uiState.routeSlot)
                            }
                            Text(
                                text = routeMetadata,
                                style = KioskTextStyles.metadataMd.copy(fontFeatureSettings = "tnum"),
                                color = KioskSecondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("route_metadata"),
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.footer_text),
                            style = KioskTextStyles.metadataMd.copy(fontFeatureSettings = "tnum"),
                            color = KioskSecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("route_metadata"),
                        )
                    }
                }

                // Primary Verification Zone
                AnimatedContent(
                    targetState = uiState.kioskState,
                    transitionSpec = {
                        fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    },
                    label = "kiosk_state_transition",
                ) { state ->
                    when (state) {
                        RoverKioskState.DELIVERY_COMPLETE -> {
                            KioskStateMessageCard(
                                icon = Icons.Filled.CheckCircle,
                                iconTint = KioskSuccess,
                                message = stringResource(R.string.message_delivery_complete),
                                borderColor = KioskSuccess.copy(alpha = 0.5f),
                            )
                        }

                        RoverKioskState.IDLE -> {
                            KioskStateMessageCard(
                                icon = Icons.Filled.PauseCircle,
                                iconTint = KioskSecondaryText,
                                message = stringResource(R.string.message_idle),
                            )
                        }

                        RoverKioskState.IN_PROGRESS -> {
                            KioskStateMessageCard(
                                icon = Icons.Filled.LocalShipping,
                                iconTint = KioskWarning,
                                message = stringResource(R.string.message_in_progress),
                                borderColor = KioskWarning.copy(alpha = 0.4f),
                            )
                        }

                        RoverKioskState.NOT_CONNECTED -> {
                            KioskStateMessageCard(
                                icon = Icons.Filled.WifiOff,
                                iconTint = KioskDanger,
                                message = stringResource(R.string.message_not_connected),
                                borderColor = KioskDanger.copy(alpha = 0.5f),
                            )
                        }

                        RoverKioskState.UNAUTHORIZED -> {
                            KioskStateMessageCard(
                                icon = Icons.Filled.Lock,
                                iconTint = KioskDanger,
                                message = stringResource(R.string.message_rover_requires_login),
                                borderColor = KioskDanger.copy(alpha = 0.5f),
                            )
                        }

                        RoverKioskState.ARRIVED -> {
                            ArrivedVerificationZone(
                                uiState = uiState,
                                qrSize = qrSize,
                            )
                        }
                    }
                }

                // Footer
                KioskFooter()
            }
        }
    }
}

@Composable
private fun ArrivedVerificationZone(
    uiState: KioskUiState,
    qrSize: androidx.compose.ui.unit.Dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        when {
            uiState.tooManyAttempts -> {
                KioskStateMessageCard(
                    icon = Icons.Filled.Error,
                    iconTint = KioskDanger,
                    message = stringResource(R.string.message_too_many_attempts),
                    borderColor = KioskDanger.copy(alpha = 0.5f),
                )
            }

            uiState.codeExpired -> {
                KioskStateMessageCard(
                    icon = Icons.Filled.Error,
                    iconTint = KioskDanger,
                    message = stringResource(R.string.message_code_expired),
                    borderColor = KioskDanger.copy(alpha = 0.5f),
                    modifier = Modifier.testTag("countdown_text"),
                )
            }

            else -> {
                if (uiState.qrPayload.isNotBlank()) {
                    KioskQrCard(
                        qrPayload = uiState.qrPayload,
                        qrSize = qrSize,
                    )
                } else if (uiState.codeUnavailable) {
                    KioskStateMessageCard(
                        icon = Icons.Filled.Error,
                        iconTint = KioskSecondaryText,
                        message = stringResource(R.string.message_code_unavailable),
                        borderColor = KioskHairline,
                    )
                }

                if (uiState.spacedOtp.isNotBlank()) {
                    KioskOtpCard(spacedOtp = uiState.spacedOtp)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.widthIn(max = 320.dp),
                ) {
                    Text(
                        text = stringResource(R.string.instruction_primary),
                        style = KioskTextStyles.instructionLg,
                        color = KioskOnBackground,
                        textAlign = TextAlign.Center,
                    )

                    if (uiState.countdownSeconds > 0) {
                        Text(
                            text = uiState.formattedCountdownMmSs,
                            style = KioskTextStyles.metadataMd.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (uiState.countdownSeconds <= 120) {
                                KioskWarning
                            } else {
                                KioskSecondaryText
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("countdown_text"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun formatDestinationLine(name: String, room: String): String {
    val cleanName = name.trim()
    val cleanRoom = room.trim()
    return when {
        cleanName.isNotEmpty() && cleanRoom.isNotEmpty() -> {
            if (cleanRoom.startsWith("Room", ignoreCase = true)) {
                stringResource(R.string.destination_combined, cleanName, cleanRoom)
            } else {
                stringResource(R.string.destination_with_room, cleanName, cleanRoom)
            }
        }
        cleanName.isNotEmpty() -> cleanName
        cleanRoom.isNotEmpty() -> cleanRoom
        else -> ""
    }
}
