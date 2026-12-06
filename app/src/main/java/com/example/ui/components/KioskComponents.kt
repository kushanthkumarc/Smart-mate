package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RoverKioskState
import com.example.ui.theme.KioskDanger
import com.example.ui.theme.KioskHairline
import com.example.ui.theme.KioskOnBackground
import com.example.ui.theme.KioskOnDanger
import com.example.ui.theme.KioskOnQrCard
import com.example.ui.theme.KioskOnSuccess
import com.example.ui.theme.KioskOnWarning
import com.example.ui.theme.KioskOtp
import com.example.ui.theme.KioskQrCard
import com.example.ui.theme.KioskSecondaryText
import com.example.ui.theme.KioskSuccess
import com.example.ui.theme.KioskSurface
import com.example.ui.theme.KioskTextStyles
import com.example.ui.theme.KioskWarning

@Composable
fun KioskStatusPill(
    state: RoverKioskState,
    modifier: Modifier = Modifier,
) {
    val targetBg = when (state) {
        RoverKioskState.DELIVERY_COMPLETE, RoverKioskState.ARRIVED -> KioskSuccess
        RoverKioskState.IN_PROGRESS -> KioskWarning
        RoverKioskState.IDLE -> KioskSurface
        RoverKioskState.NOT_CONNECTED, RoverKioskState.UNAUTHORIZED -> KioskDanger
    }
    val targetContent = when (state) {
        RoverKioskState.DELIVERY_COMPLETE, RoverKioskState.ARRIVED -> KioskOnSuccess
        RoverKioskState.IN_PROGRESS -> KioskOnWarning
        RoverKioskState.IDLE -> KioskSecondaryText
        RoverKioskState.NOT_CONNECTED, RoverKioskState.UNAUTHORIZED -> KioskOnDanger
    }

    val backgroundColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "status_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "status_pill_fg",
    )

    val labelText = when (state) {
        RoverKioskState.DELIVERY_COMPLETE -> stringResource(R.string.status_delivery_complete)
        RoverKioskState.IDLE -> stringResource(R.string.status_idle)
        RoverKioskState.ARRIVED -> stringResource(R.string.status_arrived)
        RoverKioskState.IN_PROGRESS -> stringResource(R.string.status_in_progress)
        RoverKioskState.NOT_CONNECTED -> stringResource(R.string.status_not_connected)
        RoverKioskState.UNAUTHORIZED -> stringResource(R.string.status_requires_login)
    }

    val iconVector = when (state) {
        RoverKioskState.DELIVERY_COMPLETE, RoverKioskState.ARRIVED -> Icons.Filled.CheckCircle
        RoverKioskState.IDLE -> Icons.Filled.PauseCircle
        RoverKioskState.IN_PROGRESS -> Icons.Filled.LocalShipping
        RoverKioskState.NOT_CONNECTED -> Icons.Filled.WifiOff
        RoverKioskState.UNAUTHORIZED -> Icons.Filled.Lock
    }

    val border = if (state == RoverKioskState.IDLE) BorderStroke(1.dp, KioskHairline) else null

    Surface(
        color = backgroundColor,
        contentColor = contentColor,
        shape = CircleShape,
        border = border,
        modifier = modifier.testTag("status_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = stringResource(R.string.cd_status_icon),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = labelText,
                style = KioskTextStyles.labelSm,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun KioskQrCard(
    qrPayload: String,
    qrSize: Dp,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(qrPayload) {
        QrMatrixProvider.encodePayload(qrPayload)
    }
    if (matrix == null) return

    val qrContentDescription = stringResource(R.string.cd_qr_code)

    Surface(
        color = KioskQrCard,
        contentColor = KioskOnQrCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .semantics { contentDescription = qrContentDescription }
            .testTag("qr_code_card"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Canvas(modifier = Modifier.size(qrSize)) {
                val gridSize = matrix.size
                val cellWidth = size.width / gridSize
                val cellHeight = size.height / gridSize
                for (row in 0 until gridSize) {
                    for (col in 0 until gridSize) {
                        if (matrix.modules[row * gridSize + col]) {
                            drawRect(
                                color = KioskOnQrCard,
                                topLeft = Offset(col * cellWidth, row * cellHeight),
                                size = Size(cellWidth + 0.5f, cellHeight + 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KioskOtpCard(
    spacedOtp: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KioskSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, KioskHairline),
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .testTag("otp_card"),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            val otpTextStyle = if (maxWidth >= 320.dp && spacedOtp.length <= 8) {
                KioskTextStyles.otpDisplay
            } else {
                KioskTextStyles.otpDisplayMobile
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.label_or_enter_code),
                    style = KioskTextStyles.labelSm,
                    color = KioskSecondaryText,
                    maxLines = 1,
                )
                Text(
                    text = spacedOtp,
                    style = otpTextStyle,
                    color = KioskOtp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.testTag("otp_code_text"),
                )
            }
        }
    }
}

@Composable
fun KioskStateMessageCard(
    icon: ImageVector,
    iconTint: Color,
    message: String,
    borderColor: Color = KioskHairline,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = KioskSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = message,
                style = KioskTextStyles.instructionLg,
                color = KioskOnBackground,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun KioskFooter(
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = KioskHairline,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(top = 12.dp)
                .testTag("kiosk_footer"),
        ) {
            Text(
                text = stringResource(R.string.footer_text),
                style = KioskTextStyles.footerSm,
                color = KioskSecondaryText,
                maxLines = 1,
            )
        }
    }
}
