package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.gaming.AviatorWebAssistEngine
import com.example.gaming.AviatorWebAssistUiState
import com.example.ui.theme.LocalShieldColors
import kotlin.math.roundToInt

/**
 * Compact docked HUD rendered above the WebView on external web platforms so users can
 * track live observed multipliers, set a target Cash-Out multiplier, pin a Cash-Out spot
 * on Canvas games, auto-tap Cash Out cleanly, or turn OFF Assist with a single tap.
 */
@Composable
fun AviatorWebAssistHudCard(
    assist: AviatorWebAssistUiState,
    accentColor: Color,
    onStartAssist: () -> Unit,
    onStopAssist: () -> Unit,
    onSetTargetX: (Float) -> Unit,
    onToggleAutoTap: (Boolean) -> Unit,
    onTogglePinSpot: () -> Unit,
    onManualTapCashOut: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shieldColors = LocalShieldColors.current
    val resolvedTarget = AviatorWebAssistEngine.resolveTapTarget(assist)
    val borderAccent = if (assist.isMonitoring) shieldColors.secureGreen else accentColor

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .testTag("aviator_web_assist_hud"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, borderAccent.copy(alpha = 0.65f)),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header + Turn OFF & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FlightTakeoff,
                        contentDescription = null,
                        tint = if (assist.isMonitoring) shieldColors.secureGreen else shieldColors.warningAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Web Aviator Assist",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (assist.isMonitoring) "LIVE MONITORING ON" else "Standby • External Web Assist",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (assist.isMonitoring) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (assist.isMonitoring) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onStopAssist)
                                .testTag("aviator_assist_turn_off_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Turn OFF Assist",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "OFF",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("aviator_assist_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Aviator Assist")
                    }
                }
            }

            // Live telemetry strip: Observed Multiplier, Climb Rate, Cash-Out Target Button Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = "Observed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = assist.observedMultiplier?.let { "${"%.2f".format(it)}x" } ?: "--.--x",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if ((assist.observedMultiplier ?: 0f) >= assist.targetCashOutX) {
                                shieldColors.secureGreen
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = "Climb Wave",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (assist.measuredClimbRatePerSec > 0.01f) {
                                "+${"%.2f".format(assist.measuredClimbRatePerSec)}x/s"
                            } else {
                                "0.00x/s"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = shieldColors.surfaceAccent,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1.1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = "Cash Button",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = when {
                                assist.detectedCashOutLabel != null -> "DOM: ${assist.detectedCashOutLabel}"
                                assist.pinnedCustomNormX != null -> "Spot Pinned"
                                else -> "Pin Spot"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (resolvedTarget != null) shieldColors.secureGreen else shieldColors.warningAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Target Multiplier Quick Presets + Fine Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSetTargetX((assist.targetCashOutX - 0.10f).coerceAtLeast(1.10f)) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("aviator_target_minus"),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease target", modifier = Modifier.size(16.dp))
                }

                listOf(1.40f, 1.80f, 2.00f, 3.00f).forEach { preset ->
                    val active = kotlin.math.abs(assist.targetCashOutX - preset) < 0.04f
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) shieldColors.secureGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (active) shieldColors.secureGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSetTargetX(preset) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${"%.1f".format(preset)}x",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onSetTargetX((assist.targetCashOutX + 0.10f).coerceAtMost(50.0f)) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("aviator_target_plus"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase target", modifier = Modifier.size(16.dp))
                }
            }

            // Target & Auto-Tap Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Auto-Tap Cash Out @ ${"%.2f".format(assist.targetCashOutX)}x",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = assist.autoTapEnabled,
                    onCheckedChange = onToggleAutoTap,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = shieldColors.secureGreen,
                        checkedThumbColor = Color.Black,
                    ),
                    modifier = Modifier.testTag("aviator_assist_autotap_switch"),
                )
            }

            // Action Buttons: Start/Stop Assist + Pin Spot + Manual Cash Out Now
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = { if (assist.isMonitoring) onStopAssist() else onStartAssist() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (assist.isMonitoring) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            shieldColors.secureGreen
                        },
                        contentColor = if (assist.isMonitoring) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            Color.Black
                        },
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("aviator_assist_start_stop_button"),
                ) {
                    Icon(
                        imageVector = if (assist.isMonitoring) Icons.Rounded.PowerSettingsNew else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (assist.isMonitoring) "Turn OFF" else "Start Assist",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onTogglePinSpot,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("aviator_assist_pin_spot_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = if (assist.isPinningTapSpot) shieldColors.warningAmber else accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (assist.isPinningTapSpot) "Tap Game…" else "Pin Spot",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (resolvedTarget != null) {
                    Button(
                        onClick = onManualTapCashOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = shieldColors.warningAmber,
                            contentColor = Color.Black,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("aviator_assist_manual_cashout_button"),
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tap Now", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            Text(
                text = assist.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Interactive overlay rendered over the WebView only while [AviatorWebAssistUiState.isPinningTapSpot]
 * is active, allowing the user to tap once on their external game's Cash Out button to lock its spot.
 */
@Composable
fun AviatorSpotPinOverlay(
    pinnedNormX: Float?,
    pinnedNormY: Float?,
    isPinning: Boolean,
    onSpotSelected: (normX: Float, normY: Float) -> Unit,
    onCancelPinning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shieldColors = LocalShieldColors.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        if (isPinning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .pointerInput(widthPx, heightPx) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / widthPx).coerceIn(0.03f, 0.97f)
                            val ny = (offset.y / heightPx).coerceIn(0.05f, 0.97f)
                            onSpotSelected(nx, ny)
                        }
                    }
                    .testTag("aviator_spot_pin_overlay"),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, shieldColors.warningAmber),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp, start = 16.dp, end = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = shieldColors.warningAmber)
                        Text(
                            text = "Tap directly on the game's Cash Out button to lock Auto-Tap position",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onCancelPinning)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        } else if (pinnedNormX != null && pinnedNormY != null) {
            val badgeSizePx = with(density) { 28.dp.toPx() }
            val px = (pinnedNormX * widthPx - badgeSizePx / 2f).roundToInt()
            val py = (pinnedNormY * heightPx - badgeSizePx / 2f).roundToInt()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(px, py) }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(shieldColors.secureGreen.copy(alpha = 0.22f))
                    .border(2.dp, shieldColors.secureGreen, CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Pinned Cash Out spot",
                    tint = shieldColors.secureGreen,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
