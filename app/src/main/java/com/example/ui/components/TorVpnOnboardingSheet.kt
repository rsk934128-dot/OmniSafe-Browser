package com.example.ui.components

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SecurityConfig
import com.example.data.TorOnboardingStep
import com.example.data.TorProxyState
import com.example.data.TorVpnOnboardingState
import com.example.data.VpnTunnelStatus
import com.example.ui.theme.LocalShieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TorVpnOnboardingSheet(
    state: TorVpnOnboardingState,
    config: SecurityConfig,
    vpnStatus: VpnTunnelStatus,
    torProxyState: TorProxyState,
    onAutoConnect: (vpnConsentGrantedNow: Boolean) -> Unit,
    onOpenInstalledTorApp: () -> Unit,
    onInstallOrbot: () -> Unit,
    onContinueWithVpnOnly: () -> Unit,
    onFinishReady: () -> Unit,
    onToggleAutoVpnInTorMode: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val shieldColors = LocalShieldColors.current
    val sheetDescription = stringResource(R.string.cd_tor_vpn_onboarding)

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        onAutoConnect(result.resultCode == Activity.RESULT_OK)
    }

    fun triggerAutoConnectWithVpnPrompt() {
        val isVpnActive = vpnStatus is VpnTunnelStatus.Connected || vpnStatus is VpnTunnelStatus.Connecting
        val prepareIntent = if (!isVpnActive) {
            runCatching { VpnService.prepare(context) }.getOrNull()
        } else {
            null
        }
        if (prepareIntent != null) {
            vpnConsentLauncher.launch(prepareIntent)
        } else {
            onAutoConnect(false)
        }
    }

    val isBusy = state.step == TorOnboardingStep.CHECKING ||
        state.step == TorOnboardingStep.CONNECTING_VPN ||
        state.step == TorOnboardingStep.STARTING_TOR_DAEMON

    val isVpnConnected = vpnStatus is VpnTunnelStatus.Connected
    val isTorConnected = state.step == TorOnboardingStep.READY || torProxyState is TorProxyState.Connected

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp)
                .semantics { contentDescription = sheetDescription }
                .testTag("tor_vpn_onboarding_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isTorConnected) {
                        shieldColors.secureGreen.copy(alpha = 0.16f)
                    } else {
                        shieldColors.torAccent.copy(alpha = 0.16f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isTorConnected) shieldColors.secureGreen else shieldColors.torAccent,
                    ),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isTorConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (isTorConnected) shieldColors.secureGreen else shieldColors.torAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.tor_vpn_onboarding_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.tor_vpn_onboarding_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!state.pendingOnionUrl.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = shieldColors.torAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, shieldColors.torAccent.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Hub,
                            contentDescription = null,
                            tint = shieldColors.torAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queued .onion: ${state.pendingOnionUrl}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Live 3-step pipeline status cards
            OnboardingStepRow(
                title = stringResource(R.string.tor_vpn_step_vpn_title),
                subtitle = when (vpnStatus) {
                    is VpnTunnelStatus.Connected ->
                        "Connected • ${vpnStatus.profile.displayName} (${vpnStatus.tunnelIp})"
                    is VpnTunnelStatus.Connecting -> "Starting Encrypted DoH tunnel…"
                    is VpnTunnelStatus.Error -> vpnStatus.reason
                    VpnTunnelStatus.Disconnected -> if (state.vpnNeedsConsent) {
                        "Tap Auto-Connect to grant Android VPN consent once"
                    } else {
                        "Ready (${config.vpnProfile.displayName})"
                    }
                },
                icon = if (isVpnConnected) Icons.Rounded.VpnLock else Icons.Rounded.VpnKey,
                isActive = state.step == TorOnboardingStep.CONNECTING_VPN || vpnStatus is VpnTunnelStatus.Connecting,
                isComplete = isVpnConnected,
                isWarning = vpnStatus is VpnTunnelStatus.Error,
                accentColor = shieldColors.secureGreen,
                warningColor = shieldColors.warningAmber,
                testTag = "onboarding_step_vpn",
            )

            OnboardingStepRow(
                title = stringResource(R.string.tor_vpn_step_tor_app_title),
                subtitle = when {
                    isTorConnected -> "Detected local Tor daemon (${state.discoveredEndpoint ?: config.torEndpoint})"
                    state.step == TorOnboardingStep.STARTING_TOR_DAEMON ->
                        "Starting ${state.installedProvider?.displayName ?: "Tor"} in background (${state.autoStartAttemptCount}/8)…"
                    state.installedProvider != null ->
                        "${state.installedProvider.displayName} detected (${state.installedProvider.packageName})"
                    else -> "No Orbot or Tor daemon app installed yet"
                },
                icon = Icons.Rounded.Security,
                isActive = state.step == TorOnboardingStep.STARTING_TOR_DAEMON,
                isComplete = isTorConnected,
                isWarning = state.step == TorOnboardingStep.TOR_APP_NOT_INSTALLED ||
                    state.step == TorOnboardingStep.AWAITING_TOR_APP_START,
                accentColor = shieldColors.torAccent,
                warningColor = shieldColors.warningAmber,
                testTag = "onboarding_step_tor_daemon",
            )

            OnboardingStepRow(
                title = stringResource(R.string.tor_vpn_step_proxy_title),
                subtitle = when {
                    isTorConnected -> {
                        val ms = state.discoveredLatencyMs
                        if (ms != null) {
                            "Verified on ${state.discoveredEndpoint ?: config.torEndpoint} ($ms ms)"
                        } else {
                            "Verified on ${config.torEndpoint}"
                        }
                    }
                    state.step == TorOnboardingStep.CHECKING -> "Auto-probing ports 9050, 8118, 9150…"
                    else -> "Waiting for local Tor socket (${config.torEndpoint})"
                },
                icon = Icons.Rounded.Hub,
                isActive = state.step == TorOnboardingStep.CHECKING,
                isComplete = isTorConnected,
                isWarning = state.step == TorOnboardingStep.TOR_APP_NOT_INSTALLED,
                accentColor = shieldColors.secureGreen,
                warningColor = shieldColors.warningAmber,
                testTag = "onboarding_step_proxy",
            )

            if (state.statusDetail.isNotBlank()) {
                Text(
                    text = state.statusDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Auto-VPN in Tor Mode preference toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onToggleAutoVpnInTorMode(!config.autoConnectVpnInTorMode) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.tor_vpn_auto_vpn_toggle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = config.autoConnectVpnInTorMode,
                    onCheckedChange = onToggleAutoVpnInTorMode,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_auto_vpn_switch"),
                )
            }

            // Context-aware primary CTAs (always >= 48.dp touch target)
            when (state.step) {
                TorOnboardingStep.READY -> {
                    Button(
                        onClick = onFinishReady,
                        colors = ButtonDefaults.buttonColors(containerColor = shieldColors.secureGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_finish_button"),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!state.pendingOnionUrl.isNullOrBlank()) {
                                stringResource(R.string.tor_vpn_finish_onion_cta)
                            } else {
                                stringResource(R.string.tor_vpn_finish_ready_cta)
                            },
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                TorOnboardingStep.AWAITING_TOR_APP_START -> {
                    val providerName = state.installedProvider?.displayName ?: "Orbot"
                    Button(
                        onClick = onOpenInstalledTorApp,
                        colors = ButtonDefaults.buttonColors(containerColor = shieldColors.torAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_open_tor_app_button"),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tor_vpn_open_tor_app_cta, providerName),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { triggerAutoConnectWithVpnPrompt() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_recheck_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.tor_vpn_recheck_cta))
                        }
                        OutlinedButton(
                            onClick = onContinueWithVpnOnly,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_continue_vpn_button"),
                        ) {
                            Text(stringResource(R.string.tor_vpn_continue_surface_cta), maxLines = 1)
                        }
                    }
                }

                TorOnboardingStep.TOR_APP_NOT_INSTALLED -> {
                    Button(
                        onClick = onInstallOrbot,
                        colors = ButtonDefaults.buttonColors(containerColor = shieldColors.torAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_install_orbot_button"),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tor_vpn_install_orbot_cta),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { triggerAutoConnectWithVpnPrompt() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_recheck_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.tor_vpn_recheck_cta))
                        }
                        OutlinedButton(
                            onClick = onContinueWithVpnOnly,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_continue_vpn_button"),
                        ) {
                            Text(stringResource(R.string.tor_vpn_continue_surface_cta), maxLines = 1)
                        }
                    }
                }

                else -> {
                    Button(
                        onClick = { triggerAutoConnectWithVpnPrompt() },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = shieldColors.torAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_auto_connect_button"),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Connecting Tor & VPN…", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Rounded.VpnLock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.tor_vpn_auto_connect_cta),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (state.step != TorOnboardingStep.READY) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_skip_button"),
                ) {
                    Text(
                        text = stringResource(R.string.tor_vpn_skip_cta),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    isComplete: Boolean,
    isWarning: Boolean,
    accentColor: Color,
    warningColor: Color,
    testTag: String,
) {
    val tint by animateColorAsState(
        targetValue = when {
            isComplete -> accentColor
            isActive -> accentColor
            isWarning -> warningColor
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "stepTint_$testTag",
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = if (isComplete || isActive) 0.12f else 0.06f),
        border = BorderStroke(1.dp, tint.copy(alpha = if (isComplete || isActive) 0.5f else 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isActive -> CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = tint,
                    )
                    isComplete -> Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "$title complete",
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    isWarning -> Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "$title attention needed",
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    else -> Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
