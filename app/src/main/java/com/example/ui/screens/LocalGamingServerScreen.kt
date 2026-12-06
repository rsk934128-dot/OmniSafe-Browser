package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.gaming.AviatorRoundPhase
import com.example.gaming.AviatorServerState
import com.example.gaming.DcCashOutSignal
import com.example.ui.theme.LocalShieldColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalGamingServerScreen(
    serverState: AviatorServerState,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onSetGameEnabled: (Boolean) -> Unit,
    onPlaceBet: (amount: Double, autoCashOutX: Float, waveAuto: Boolean) -> Unit,
    onCashOut: () -> Unit,
    onUpdateConfig: (autoCashOutX: Float, waveAuto: Boolean) -> Unit,
    onResetBalance: () -> Unit,
    onOpenInWebTab: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val shieldColors = LocalShieldColors.current
    var selectedStake by remember { mutableDoubleStateOf(100.0) }
    var autoCashOutTarget by remember(serverState.autoCashOutX) {
        mutableFloatStateOf(serverState.autoCashOutX)
    }
    var waveAutoEnabled by remember(serverState.waveAutoCashOut) {
        mutableStateOf(serverState.waveAutoCashOut)
    }

    val statusTint by animateColorAsState(
        targetValue = when {
            !serverState.serverRunning -> MaterialTheme.colorScheme.error
            !serverState.gameEnabled -> shieldColors.warningAmber
            else -> shieldColors.secureGreen
        },
        label = "localServerStatus",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.local_gaming_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (serverState.serverRunning) {
                                "${serverState.endpointUrl} • ${if (serverState.gameEnabled) "ACTIVE" else "PAUSED"}"
                            } else {
                                "Server Offline • Virtual Demo Sandbox"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("local_gaming_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = statusTint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (serverState.serverRunning) onStopServer() else onStartServer()
                            }
                            .testTag("local_gaming_top_power_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (serverState.serverRunning) "Turn OFF Server" else "Start Server",
                                tint = statusTint,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (serverState.serverRunning) "OFF" else "ON",
                                style = MaterialTheme.typography.labelMedium,
                                color = statusTint,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Live Wave & DC Flight Stage Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("local_gaming_stage_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        when (serverState.dcSignal) {
                            DcCashOutSignal.CASH_OUT_NOW -> shieldColors.secureGreen.copy(alpha = 0.8f)
                            DcCashOutSignal.HIGH_RISK -> shieldColors.warningAmber.copy(alpha = 0.75f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        },
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Top Balance & Endpoint Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FlightTakeoff,
                                    contentDescription = null,
                                    tint = shieldColors.warningAmber,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Aviator Wave & DC",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = shieldColors.secureGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, shieldColors.secureGreen.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = "${serverState.balance.roundToInt()} CR (Demo)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = shieldColors.secureGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        // Round History Chips
                        if (serverState.history.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                serverState.history.take(12).forEach { rec ->
                                    val chipColor = when {
                                        rec.crashAt >= 5.0f -> shieldColors.warningAmber
                                        rec.crashAt >= 2.0f -> shieldColors.secureGreen
                                        else -> shieldColors.surfaceAccent
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = chipColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = "${"%.2f".format(rec.crashAt)}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = chipColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Live Canvas Flight Wave Graph
                        val waveColor = when {
                            serverState.phase == AviatorRoundPhase.CRASHED -> MaterialTheme.colorScheme.error
                            serverState.dcSignal == DcCashOutSignal.CASH_OUT_NOW -> shieldColors.secureGreen
                            else -> shieldColors.warningAmber
                        }
                        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        val dcSafeLineColor = shieldColors.secureGreen.copy(alpha = 0.65f)
                        val stageBgTop = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        val stageBgBottom = MaterialTheme.colorScheme.background

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(Brush.verticalGradient(listOf(stageBgTop, stageBgBottom))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val padX = 24f
                                val padY = 24f
                                val plotW = (w - padX * 2f).coerceAtLeast(1f)
                                val plotH = (h - padY * 2f).coerceAtLeast(1f)

                                for (i in 1..4) {
                                    val y = (h / 5f) * i
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, y),
                                        end = Offset(w, y),
                                        strokeWidth = 1.2f,
                                    )
                                }

                                val maxMult = maxOf(2.2f, serverState.multiplier * 1.15f)
                                if (serverState.suggestedCashOutX > 1.05f && serverState.suggestedCashOutX <= maxMult) {
                                    val normY = ((serverState.suggestedCashOutX - 1.0f) / (maxMult - 1.0f))
                                        .coerceIn(0f, 1f)
                                    val sy = h - padY - normY * plotH
                                    drawLine(
                                        color = dcSafeLineColor,
                                        start = Offset(padX, sy),
                                        end = Offset(w - padX, sy),
                                        strokeWidth = 2f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                                    )
                                }

                                val samples = serverState.wavePoints
                                if (samples.size >= 2) {
                                    val linePath = Path()
                                    val fillPath = Path()
                                    var endX = padX
                                    var endY = h - padY

                                    samples.forEachIndexed { idx, pt ->
                                        val x = padX + (idx.toFloat() / (samples.size - 1).coerceAtLeast(1)) * plotW
                                        val normY = ((pt.multiplier - 1.0f) / (maxMult - 1.0f)).coerceIn(0f, 1f)
                                        val y = h - padY - normY * plotH
                                        if (idx == 0) {
                                            linePath.moveTo(x, y)
                                            fillPath.moveTo(x, h - padY)
                                            fillPath.lineTo(x, y)
                                        } else {
                                            linePath.lineTo(x, y)
                                            fillPath.lineTo(x, y)
                                        }
                                        endX = x
                                        endY = y
                                    }

                                    fillPath.lineTo(endX, h - padY)
                                    fillPath.close()

                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                waveColor.copy(alpha = 0.28f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    )
                                    drawPath(
                                        path = linePath,
                                        color = waveColor,
                                        style = Stroke(width = 6f, cap = StrokeCap.Round),
                                    )
                                    drawCircle(
                                        color = waveColor,
                                        radius = 11f,
                                        center = Offset(endX, endY),
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val bigText = when (serverState.phase) {
                                    AviatorRoundPhase.OFFLINE -> "OFFLINE"
                                    AviatorRoundPhase.PAUSED -> "GAME OFF"
                                    else -> "${"%.2f".format(serverState.multiplier)}x"
                                }
                                Text(
                                    text = bigText,
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = when {
                                        serverState.phase == AviatorRoundPhase.CRASHED -> MaterialTheme.colorScheme.error
                                        serverState.cashedOutAt != null -> shieldColors.secureGreen
                                        !serverState.serverRunning || !serverState.gameEnabled -> shieldColors.warningAmber
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = when (serverState.phase) {
                                            AviatorRoundPhase.BETTING ->
                                                "TAKEOFF IN ${"%.1f".format(serverState.countdownMs / 1000f)}s • ROUND #${serverState.roundNumber}"
                                            AviatorRoundPhase.OFFLINE -> "TAP START SERVER BELOW"
                                            AviatorRoundPhase.PAUSED -> "TURNED OFF BY BUTTON"
                                            else -> "${serverState.phase.name} • ROUND #${serverState.roundNumber}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // Wave & DC Cash-Out Signal Strip
                        val signalColor = when (serverState.dcSignal) {
                            DcCashOutSignal.CASH_OUT_NOW -> shieldColors.secureGreen
                            DcCashOutSignal.HIGH_RISK, DcCashOutSignal.STOPPED -> shieldColors.warningAmber
                            DcCashOutSignal.CRASHED -> MaterialTheme.colorScheme.error
                            else -> shieldColors.surfaceAccent
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = signalColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, signalColor.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (serverState.dcSignal == DcCashOutSignal.CASH_OUT_NOW) {
                                        Icons.Rounded.Bolt
                                    } else {
                                        Icons.Rounded.Waves
                                    },
                                    contentDescription = serverState.dcSignal.label,
                                    tint = signalColor,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${serverState.dcSignal.label} • Wave ${serverState.waveEnergy}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = signalColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${serverState.dcSignal.description} (DC Target ~${"%.2f".format(serverState.suggestedCashOutX)}x)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Betting, Wave Auto Cash-Out & OFF Controls Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("local_gaming_controls_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Virtual Stake & Wave Auto Cash-Out",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(50.0, 100.0, 250.0, 500.0, 1000.0).forEach { stake ->
                                val isSel = selectedStake == stake
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) {
                                        shieldColors.surfaceAccent.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) shieldColors.surfaceAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedStake = stake }
                                        .testTag("local_gaming_stake_${stake.toInt()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (stake >= 1000.0) "1K" else stake.toInt().toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSel) shieldColors.surfaceAccent else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        // Auto Cash-Out Multiplier Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(1.30f, 1.60f, 2.00f, 3.00f, 5.00f).forEach { target ->
                                val isSel = kotlin.math.abs(autoCashOutTarget - target) < 0.05f
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) {
                                        shieldColors.secureGreen.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSel) shieldColors.secureGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            autoCashOutTarget = target
                                            onUpdateConfig(target, waveAutoEnabled)
                                        }
                                        .testTag("local_gaming_auto_${(target * 100).toInt()}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${"%.1f".format(target)}x",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSel) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    val next = !waveAutoEnabled
                                    waveAutoEnabled = next
                                    onUpdateConfig(autoCashOutTarget, next)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wave & DC Auto Cash-Out",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Auto cash out on peak DC wave signal or ${"%.2f".format(autoCashOutTarget)}x target",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = waveAutoEnabled,
                                onCheckedChange = { next ->
                                    waveAutoEnabled = next
                                    onUpdateConfig(autoCashOutTarget, next)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = shieldColors.secureGreen,
                                    checkedThumbColor = Color.Black,
                                ),
                                modifier = Modifier.testTag("local_gaming_wave_auto_switch"),
                            )
                        }

                        // Primary Play / Cash Out Action Button
                        val canCashOut = serverState.serverRunning &&
                            serverState.gameEnabled &&
                            serverState.phase == AviatorRoundPhase.FLYING &&
                            serverState.activeBet > 0.0 &&
                            serverState.cashedOutAt == null

                        Button(
                            onClick = {
                                when {
                                    !serverState.serverRunning -> onStartServer()
                                    !serverState.gameEnabled -> onSetGameEnabled(true)
                                    canCashOut -> onCashOut()
                                    else -> onPlaceBet(selectedStake, autoCashOutTarget, waveAutoEnabled)
                                }
                            },
                            enabled = !serverState.serverRunning ||
                                !serverState.gameEnabled ||
                                canCashOut ||
                                (serverState.activeBet <= 0.0 && (serverState.phase == AviatorRoundPhase.BETTING || serverState.phase == AviatorRoundPhase.CRASHED)),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    canCashOut -> shieldColors.warningAmber
                                    !serverState.serverRunning || !serverState.gameEnabled -> shieldColors.secureGreen
                                    else -> shieldColors.secureGreen
                                },
                                contentColor = Color.Black,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("local_gaming_primary_action_button"),
                        ) {
                            Text(
                                text = when {
                                    !serverState.serverRunning -> "Start Local Server & Play"
                                    !serverState.gameEnabled -> "Resume Aviator Game"
                                    canCashOut -> "CASH OUT NOW (${(serverState.activeBet * serverState.multiplier).roundToInt()} CR)"
                                    serverState.cashedOutAt != null -> "Cashed @ ${"%.2f".format(serverState.cashedOutAt)}x (+${serverState.lastPayout.roundToInt()} CR)"
                                    serverState.activeBet > 0.0 -> "Bet Locked (${serverState.activeBet.roundToInt()} CR)"
                                    else -> "Place Virtual Bet (${selectedStake.toInt()} CR)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }

                        HorizontalDivider()

                        // Dedicated ON/OFF Server & Game Power Controls + Open Web Tab
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!serverState.serverRunning) {
                                        onStartServer()
                                    } else {
                                        onSetGameEnabled(!serverState.gameEnabled)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("local_gaming_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (serverState.serverRunning && serverState.gameEnabled) {
                                        Icons.Rounded.PauseCircle
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (serverState.serverRunning && serverState.gameEnabled) {
                                        stringResource(R.string.local_gaming_turn_off_game)
                                    } else {
                                        stringResource(R.string.local_gaming_turn_on_game)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Button(
                                onClick = {
                                    if (serverState.serverRunning) onStopServer() else onStartServer()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (serverState.serverRunning) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        shieldColors.secureGreen.copy(alpha = 0.22f)
                                    },
                                    contentColor = if (serverState.serverRunning) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        shieldColors.secureGreen
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("local_gaming_server_power_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (serverState.serverRunning) {
                                        stringResource(R.string.local_gaming_turn_off_server)
                                    } else {
                                        stringResource(R.string.local_gaming_start_server)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onOpenInWebTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("local_gaming_open_web_tab_button"),
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.local_gaming_open_web), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onResetBalance,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("local_gaming_reset_balance_button"),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset demo credits", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 3. Local Server Architecture & Round Ledger
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = shieldColors.surfaceAccent)
                            Text("Local Gaming Server Node", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "${serverState.statusNote}\nAPI Endpoints: GET /api/state • POST /api/bet • POST /api/cashout • POST /api/power",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (serverState.history.isNotEmpty()) {
                items(serverState.history.take(8), key = { it.roundNumber }) { rec ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Round #${rec.roundNumber} • Crash @ ${"%.2f".format(rec.crashAt)}x",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "DC Wave Target: ${"%.2f".format(rec.suggestedCashOut)}x" +
                                        if (rec.userCashedAt != null) " • Cashed: ${"%.2f".format(rec.userCashedAt)}x" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (rec.profitDelta != 0.0) {
                                Text(
                                    text = "${if (rec.profitDelta > 0) "+" else ""}${rec.profitDelta.roundToInt()} CR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (rec.profitDelta > 0) shieldColors.secureGreen else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
