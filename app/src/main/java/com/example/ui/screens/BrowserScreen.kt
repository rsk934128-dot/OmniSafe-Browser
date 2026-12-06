package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CodeOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.GuardAlertLevel
import com.example.browser.BackgroundCapableWebView
import com.example.browser.LiveMonitorForegroundService
import com.example.browser.TorProxyController
import com.example.browser.TrackerAndUrlEngine
import com.example.data.ABOUT_START_URL
import com.example.data.BrowserMode
import com.example.data.BrowserTab
import com.example.data.TorProxyState
import com.example.data.VpnTunnelStatus
import com.example.gaming.LocalAviatorServer
import com.example.ui.BrowserUiState
import com.example.ui.BrowserViewModel
import com.example.ui.components.AiConnectionSetupDialog
import com.example.ui.components.AutonomousAgentHudCard
import com.example.ui.components.AviatorSpotPinOverlay
import com.example.ui.components.AviatorWebAssistHudCard
import com.example.ui.components.BrowserWebView
import com.example.ui.components.CircuitDiagnosticSheet
import com.example.ui.components.DeveloperAboutDialog
import com.example.ui.components.DisclaimerDialog
import com.example.ui.components.DownloadSandboxDialog
import com.example.ui.components.InstallHomeAppDialog
import com.example.ui.components.LinkActionSheet
import com.example.ui.components.ProvideSafeTextToolbar
import com.example.ui.components.QrScannerModal
import com.example.ui.components.QuickShieldSheet
import com.example.ui.components.ShredConfirmDialog
import com.example.ui.components.StartPageContent
import com.example.ui.components.TabSwitcherSheet
import com.example.ui.components.TorVpnOnboardingSheet
import com.example.ui.components.TradePilotHudCard
import com.example.ui.components.TradeTapIndicatorOverlay
import com.example.ui.components.WebOverlayAiControls
import com.example.ui.components.WebsiteLogo
import com.example.ui.theme.LocalShieldColors

@Composable
fun BrowserScreen(
    uiState: BrowserUiState,
    isBookmarked: Boolean,
    viewModel: BrowserViewModel,
    onOpenSecuritySettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenVault: () -> Unit = {},
    onOpenCloudSync: () -> Unit = {},
    onOpenSessionGuard: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenAdminSettings: () -> Unit = {},
    onOpenVpnConnect: () -> Unit = {},
    onOpenGeminiAssistant: () -> Unit = {},
    onOpenLocalGamingServer: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val shieldColors = LocalShieldColors.current

    val pinnedApps by viewModel.pinnedApps.collectAsStateWithLifecycle()
    val omniboxSuggestions by viewModel.omniboxSuggestions.collectAsStateWithLifecycle()
    val sessionGuardStats by viewModel.sessionGuardStats.collectAsStateWithLifecycle()
    val isForegroundServiceRunning by viewModel.isForegroundServiceRunning.collectAsStateWithLifecycle()
    val isMediaPlaybackActive by viewModel.isMediaPlaybackActive.collectAsStateWithLifecycle()
    val vpnTunnelStatus by viewModel.vpnTunnelStatus.collectAsStateWithLifecycle()
    val aviatorServerState by viewModel.aviatorServerState.collectAsStateWithLifecycle()
    var mediaNotifPromptDismissed by remember { mutableStateOf(false) }
    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val mediaNotifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPerm = granted
        if (granted) {
            LiveMonitorForegroundService.start(context)
        } else {
            mediaNotifPromptDismissed = true
        }
    }
    val fullscreenCustomView by viewModel.fullscreenCustomView.collectAsStateWithLifecycle()
    val popupWebView by viewModel.popupWebView.collectAsStateWithLifecycle()

    var showTabSwitcher by remember { mutableStateOf(false) }
    var showQuickShields by remember { mutableStateOf(false) }
    var showCircuitDiagnostics by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCustomLinkInstallDialog by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showAiSetupDialog by remember { mutableStateOf(false) }
    var showAboutDeveloperDialog by remember { mutableStateOf(false) }

    val activeTab = uiState.activeTab
    val isTorMode = uiState.securityConfig.browserMode == BrowserMode.TOR_ONION
    val activeHost = remember(activeTab.url) { TrackerAndUrlEngine.normalizeHost(activeTab.url) }
    val isHostJsTrusted = activeHost != null && uiState.securityConfig.trustedJsHosts.contains(activeHost)
    val effectiveNoScript = uiState.securityConfig.noScriptEnabled && !isHostJsTrusted
    val accentColor by animateColorAsState(
        targetValue = if (isTorMode) shieldColors.torAccent else shieldColors.surfaceAccent,
        label = "browserAccent",
    )

    BackHandler(enabled = fullscreenCustomView != null || !activeTab.isStartPage || activeTab.canGoBack) {
        if (fullscreenCustomView != null) {
            viewModel.exitFullscreenVideo()
        } else if (!viewModel.goBack()) {
            (context as? Activity)?.finish()
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        if (uiState.statusBannerMessage != null) {
            kotlinx.coroutines.delay(3200)
            viewModel.dismissStatusBanner()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding(),
            ) {
                // Omnibox Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (uiState.isOmniboxFocused) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    activeTab.isOnionAddress || isTorMode -> Icons.Rounded.Security
                                    activeTab.isHttpsSecure -> Icons.Rounded.Lock
                                    else -> Icons.Rounded.WarningAmber
                                },
                                contentDescription = "Connection security",
                                tint = when {
                                    activeTab.isOnionAddress || isTorMode -> shieldColors.torAccent
                                    activeTab.isHttpsSecure -> shieldColors.secureGreen
                                    else -> shieldColors.warningAmber
                                },
                                modifier = Modifier.size(18.dp),
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                if (uiState.omniboxInput.isEmpty()) {
                                    Text(
                                        text = if (isTorMode) "Search or enter .onion / URL…" else "Search or enter URL…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = uiState.omniboxInput,
                                    onValueChange = viewModel::onOmniboxChanged,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(accentColor),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Go,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            focusManager.clearFocus()
                                            viewModel.openUrlOrSearch(uiState.omniboxInput)
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            viewModel.onOmniboxFocusChanged(focusState.isFocused)
                                        }
                                        .testTag("omnibox_input"),
                                )
                            }

                            if (uiState.omniboxInput.isNotEmpty() && uiState.isOmniboxFocused) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear address",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { viewModel.onOmniboxChanged("") },
                                )
                            } else if (!activeTab.isStartPage) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark page",
                                    tint = if (isBookmarked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { viewModel.toggleBookmarkCurrentPage() }
                                        .testTag("bookmark_toggle_button"),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    val isDesktop = activeTab.isDesktopMode
                    IconButton(
                        onClick = { viewModel.toggleDesktopModeForActiveTab() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("desktop_mode_button"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isDesktop) {
                                        shieldColors.secureGreen.copy(alpha = 0.2f)
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .then(
                                    if (isDesktop) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = shieldColors.secureGreen.copy(alpha = 0.75f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DesktopWindows,
                                contentDescription = stringResource(R.string.cd_toggle_desktop_mode),
                                tint = if (isDesktop) {
                                    shieldColors.secureGreen
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            showQrScanner = true
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("omnibox_qr_scan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = stringResource(R.string.cd_scan_qr),
                            tint = accentColor,
                        )
                    }

                    if (!activeTab.isStartPage) {
                        IconButton(
                            onClick = {
                                viewModel.installLinkToHomeAndMenu(
                                    context = context,
                                    rawTitle = activeTab.title,
                                    rawUrl = activeTab.url,
                                )
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("omnibox_install_home_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddToHomeScreen,
                                contentDescription = "Install page to Home Screen",
                                tint = accentColor,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.reloadOrStop() },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("reload_stop_button"),
                        ) {
                            Icon(
                                imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                contentDescription = if (activeTab.isLoading) "Stop loading" else "Reload page",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Loading Progress Bar
                if (activeTab.isLoading) {
                    LinearProgressIndicator(
                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = accentColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { viewModel.goBack() },
                            enabled = !activeTab.isStartPage || activeTab.canGoBack,
                            modifier = Modifier.testTag("nav_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Navigate back",
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goForward() },
                            enabled = activeTab.canGoForward,
                            modifier = Modifier.testTag("nav_forward_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Navigate forward",
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goHome() },
                            modifier = Modifier.testTag("nav_home_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Start page",
                            )
                        }

                        // Multi-Tab Counter Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { showTabSwitcher = true }
                                .testTag("tabs_switcher_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = accentColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.5.dp, accentColor),
                                modifier = Modifier.size(24.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = uiState.tabs.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                    )
                                }
                            }
                        }

                        // Shred Session Button
                        IconButton(
                            onClick = { viewModel.requestShredSession() },
                            modifier = Modifier.testTag("shred_session_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Shred session",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }

                        // Quick Shield Controls
                        IconButton(
                            onClick = { showQuickShields = true },
                            modifier = Modifier.testTag("quick_shield_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Security shield controls",
                                tint = accentColor,
                            )
                        }

                        // Overflow Menu
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("browser_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Browser menu",
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                val desktopActive = activeTab.isDesktopMode
                                val desktopTint = if (desktopActive) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                val desktopCd = stringResource(R.string.cd_toggle_desktop_mode)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (desktopActive) {
                                                stringResource(R.string.desktop_mode_on)
                                            } else {
                                                stringResource(R.string.desktop_mode_label)
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (desktopActive) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DesktopWindows,
                                            contentDescription = null,
                                            tint = desktopTint,
                                        )
                                    },
                                    trailingIcon = {
                                        Switch(
                                            checked = desktopActive,
                                            onCheckedChange = null,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.Black,
                                                checkedTrackColor = shieldColors.secureGreen,
                                            ),
                                            modifier = Modifier.semantics { contentDescription = desktopCd },
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_desktop_mode_switch"),
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.toggleDesktopModeForActiveTab()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isTorMode) "Tor .onion Mode (ON)" else "Tor .onion Mode",
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isTorMode) shieldColors.torAccent else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = null,
                                            tint = if (isTorMode) shieldColors.torAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    trailingIcon = {
                                        Switch(
                                            checked = isTorMode,
                                            onCheckedChange = null,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.Black,
                                                checkedTrackColor = shieldColors.torAccent,
                                            ),
                                            modifier = Modifier.semantics { contentDescription = "Toggle Tor Onion mode" },
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_tor_mode_switch"),
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.switchBrowserMode(
                                            if (isTorMode) BrowserMode.SURFACE else BrowserMode.TOR_ONION,
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Auto-Connect Tor & VPN") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.VpnKey,
                                            contentDescription = null,
                                            tint = shieldColors.torAccent,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_auto_tor_vpn"),
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.openTorVpnOnboarding(
                                            pendingOnionUrl = activeTab.url.takeIf { activeTab.isOnionAddress },
                                            autoStart = false,
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Tor Circuit & Bridge Diagnostics") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_tor_circuit_diagnostics"),
                                    onClick = {
                                        showOverflowMenu = false
                                        showCircuitDiagnostics = true
                                    },
                                )
                                HorizontalDivider()
                                if (!activeTab.isStartPage) {
                                    DropdownMenuItem(
                                        text = { Text("Install to Home Screen (PWA)") },
                                        leadingIcon = { Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.installLinkToHomeAndMenu(
                                                context = context,
                                                rawTitle = activeTab.title,
                                                rawUrl = activeTab.url,
                                            )
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Pin to Start Page Apps") },
                                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.pinAppToStartPage(activeTab.title, activeTab.url)
                                        },
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text("Install Any Link to Home") },
                                        leadingIcon = { Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            showCustomLinkInstallDialog = true
                                        },
                                    )
                                }
                                val aiEnabled = uiState.securityConfig.aiAssistantEnabled
                                val aiMenuTint = if (aiEnabled) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                val switchContentDesc = stringResource(R.string.cd_top_ai_switch)
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (aiEnabled) {
                                                "${stringResource(R.string.ai_menu_master_label)} (ON)"
                                            } else {
                                                "${stringResource(R.string.ai_menu_master_label)} (OFF)"
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (aiEnabled) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = aiMenuTint,
                                        )
                                    },
                                    trailingIcon = {
                                        Switch(
                                            checked = aiEnabled,
                                            onCheckedChange = null,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.Black,
                                                checkedTrackColor = shieldColors.secureGreen,
                                            ),
                                            modifier = Modifier.semantics { contentDescription = switchContentDesc },
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_ai_master_switch"),
                                    onClick = { viewModel.setAiAssistantEnabled(!aiEnabled) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.auto_ai_menu_item)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.SmartToy,
                                            contentDescription = null,
                                            tint = accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_auto_ai_agent"),
                                    onClick = {
                                        showOverflowMenu = false
                                        if (!aiEnabled) {
                                            viewModel.setAiAssistantEnabled(true)
                                        }
                                        viewModel.toggleAutoAgentPanel()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.gemini_ai_menu_item)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_gemini_assistant"),
                                    onClick = {
                                        showOverflowMenu = false
                                        if (!aiEnabled) {
                                            viewModel.setAiAssistantEnabled(true)
                                        }
                                        onOpenGeminiAssistant()
                                    },
                                )
                                if (!activeTab.isStartPage) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.trade_pilot_menu_item)) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.AutoGraph,
                                                contentDescription = null,
                                                tint = accentColor,
                                            )
                                        },
                                        modifier = Modifier.testTag("menu_trade_pilot"),
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.toggleTradePilotPanel()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.ai_setup_title)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.VpnKey,
                                            contentDescription = null,
                                            tint = accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_ai_setup"),
                                    onClick = {
                                        showOverflowMenu = false
                                        showAiSetupDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Scan QR Code URL") },
                                    leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_scan_qr"),
                                    onClick = {
                                        showOverflowMenu = false
                                        focusManager.clearFocus()
                                        showQrScanner = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (vpnTunnelStatus is VpnTunnelStatus.Connected) {
                                                "Internet VPN & Web Links (ON)"
                                            } else {
                                                "Internet VPN & Web Links"
                                            },
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_vpn_connect"),
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenVpnConnect()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (aviatorServerState.serverRunning) {
                                                "${stringResource(R.string.local_gaming_menu_item)} (ON)"
                                            } else {
                                                stringResource(R.string.local_gaming_menu_item)
                                            },
                                            color = if (aviatorServerState.serverRunning) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.FlightTakeoff,
                                            contentDescription = null,
                                            tint = if (aviatorServerState.serverRunning) shieldColors.secureGreen else accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_local_gaming_server"),
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenLocalGamingServer()
                                    },
                                )
                                if (!activeTab.isStartPage) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (uiState.aviatorAssist.isMonitoring) {
                                                    "${stringResource(R.string.aviator_assist_menu_item)} (ON)"
                                                } else {
                                                    stringResource(R.string.aviator_assist_menu_item)
                                                },
                                                color = if (uiState.aviatorAssist.isMonitoring) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.FlightTakeoff,
                                                contentDescription = null,
                                                tint = if (uiState.aviatorAssist.isMonitoring) shieldColors.secureGreen else shieldColors.warningAmber,
                                            )
                                        },
                                        modifier = Modifier.testTag("menu_web_aviator_assist"),
                                        onClick = {
                                            showOverflowMenu = false
                                            viewModel.toggleAviatorAssistPanel()
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Bookmarks & History") },
                                    leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenLibrary()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Secure Vault (AES-256)") },
                                    leadingIcon = { Icon(Icons.Rounded.EnhancedEncryption, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenVault()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Cloud Sync (Firebase)") },
                                    leadingIcon = { Icon(Icons.Rounded.CloudSync, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenCloudSync()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isForegroundServiceRunning) {
                                                "Session Guard & Stats (LIVE)"
                                            } else {
                                                "Session Guard & Stats"
                                            },
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSessionGuard()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Downloads Manager") },
                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenDownloads()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Privacy & Security Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_privacy_settings"),
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSecuritySettings()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Admin Panel") },
                                    leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_admin_panel"),
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenAdminPanel()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Server Admin Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Security, contentDescription = null) },
                                    modifier = Modifier.testTag("menu_admin_settings"),
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenAdminSettings()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Legal & Security Notice") },
                                    leadingIcon = { Icon(Icons.Rounded.Gavel, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.openDisclaimer()
                                    },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.dev_menu_about)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = accentColor,
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_about_developer"),
                                    onClick = {
                                        showOverflowMenu = false
                                        showAboutDeveloperDialog = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (activeTab.isStartPage) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = uiState.securityConfig.aiAssistantEnabled &&
                            uiState.autoAgent.isPanelExpanded &&
                            !uiState.isOmniboxFocused,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AutonomousAgentHudCard(
                                autoAgent = uiState.autoAgent,
                                accentColor = accentColor,
                                onRunTask = viewModel::startAutonomousTask,
                                onStopTask = viewModel::stopAutonomousTask,
                                onClearHistory = viewModel::clearAutoAgentHistory,
                                onOpenAiSetup = { showAiSetupDialog = true },
                                onDismiss = viewModel::closeAutoAgentPanel,
                            )
                        }
                    }

                    StartPageContent(
                        tab = activeTab,
                        config = uiState.securityConfig,
                        torProxyState = uiState.torProxyState,
                        totalTrackersBlocked = uiState.totalTrackersBlocked,
                        totalScriptsBlocked = uiState.totalScriptsBlocked,
                        pinnedApps = pinnedApps,
                        onNavigateUrl = { url -> viewModel.openUrlOrSearch(url) },
                        onInstallHomeApp = { rawTitle, rawUrl ->
                            viewModel.installLinkToHomeAndMenu(
                                context = context,
                                rawTitle = rawTitle,
                                rawUrl = rawUrl,
                            )
                        },
                        onRemovePinnedApp = viewModel::removePinnedApp,
                        onToggleNoScript = viewModel::setNoScript,
                        onToggleHttpsEverywhere = viewModel::setHttpsEverywhere,
                        onToggleWebRtc = viewModel::setWebRtcLeakProtection,
                        onToggleFingerprint = viewModel::setFingerprintRandomization,
                        onToggleAdBlocker = viewModel::setTrackerBlocker,
                        onTogglePopupBlocker = viewModel::setPopupBlocker,
                        onToggleDesktopMode = { enabled -> viewModel.setDesktopModeForTab(activeTab.id, enabled) },
                        onTestTorSocket = viewModel::testTorProxyConnection,
                        onOpenSecuritySettings = onOpenSecuritySettings,
                        vpnStatus = vpnTunnelStatus,
                        onConnectVpnAfterConsent = viewModel::startVpnTunnelAfterConsent,
                        onDisconnectVpn = viewModel::stopVpnTunnel,
                        onOpenVpnHub = onOpenVpnConnect,
                        onOpenTorVpnOnboarding = {
                            viewModel.openTorVpnOnboarding(pendingOnionUrl = null, autoStart = false)
                        },
                        autoAgent = uiState.autoAgent,
                        onRunAutonomousTask = viewModel::startAutonomousTask,
                        onStopAutonomousTask = viewModel::stopAutonomousTask,
                        onOpenAutoAgentPanel = viewModel::openAutoAgentPanel,
                        onOpenGeminiAssistant = onOpenGeminiAssistant,
                        onOpenAiSetup = { showAiSetupDialog = true },
                        aviatorServerState = aviatorServerState,
                        onOpenLocalGamingServer = onOpenLocalGamingServer,
                        onStartLocalGamingServer = { viewModel.startLocalAviatorServer() },
                        onStopLocalGamingServer = viewModel::stopLocalAviatorServer,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                val cfg = uiState.securityConfig
                Column(modifier = Modifier.fillMaxSize()) {
                    if (LocalAviatorServer.isServerUrl(activeTab.url)) {
                        Surface(
                            color = shieldColors.secureGreen.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FlightTakeoff,
                                        contentDescription = null,
                                        tint = shieldColors.secureGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Local Gaming Server ON • DC Safe ~${"%.2f".format(aviatorServerState.suggestedCashOutX)}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = viewModel::stopLocalAviatorServer,
                                    modifier = Modifier.testTag("web_banner_turn_off_gaming_server"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Turn OFF", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    if (effectiveNoScript && activeTab.blockedScriptsCount > 0) {
                        Surface(
                            color = shieldColors.warningAmberContainer.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CodeOff,
                                        contentDescription = "Scripts blocked",
                                        tint = shieldColors.warningAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "No-Script blocked ${activeTab.blockedScriptsCount} script(s) — site may look blank",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.trustCurrentSiteJavascript() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("allow_js_site_button"),
                                ) {
                                    Text(
                                        text = "Allow JS",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = shieldColors.warningAmber,
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.securityConfig.sessionGuardEnabled &&
                        sessionGuardStats.overallAlertLevel >= GuardAlertLevel.APPROACHING_LIMIT
                    ) {
                        val isLimitReached = sessionGuardStats.overallAlertLevel == GuardAlertLevel.LIMIT_REACHED
                        Surface(
                            color = if (isLimitReached) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                            } else {
                                shieldColors.warningAmberContainer.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = "Session guard alert",
                                        tint = if (isLimitReached) MaterialTheme.colorScheme.error else shieldColors.warningAmber,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (isLimitReached) {
                                            "Session Guard limit reached (${sessionGuardStats.elapsedMinutes}m). Take a break."
                                        } else {
                                            "Session Guard: approaching time/budget limit (${sessionGuardStats.elapsedMinutes}m)."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = onOpenSessionGuard,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text("Stats", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (isMediaPlaybackActive &&
                        uiState.securityConfig.backgroundMediaPlaybackEnabled &&
                        !hasNotifPerm &&
                        !mediaNotifPromptDismissed &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        Surface(
                            color = shieldColors.secureGreenContainer.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = "Background media ready",
                                        tint = shieldColors.secureGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Allow notification so YouTube & audio keep playing after exiting the app",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { mediaNotifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("allow_media_notif_button"),
                                ) {
                                    Text(
                                        text = "Allow",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = shieldColors.secureGreen,
                                    )
                                }
                            }
                        }
                    }

                    // Expandable Autonomous AI Agent HUD docked cleanly ABOVE WebView
                    AnimatedVisibility(
                        visible = uiState.securityConfig.aiAssistantEnabled &&
                            uiState.autoAgent.isPanelExpanded &&
                            !uiState.tradePilot.isPanelExpanded &&
                            !uiState.aviatorAssist.isPanelExpanded &&
                            fullscreenCustomView == null &&
                            !uiState.isOmniboxFocused,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AutonomousAgentHudCard(
                                autoAgent = uiState.autoAgent,
                                accentColor = accentColor,
                                onRunTask = viewModel::startAutonomousTask,
                                onStopTask = viewModel::stopAutonomousTask,
                                onClearHistory = viewModel::clearAutoAgentHistory,
                                onOpenAiSetup = { showAiSetupDialog = true },
                                onDismiss = viewModel::closeAutoAgentPanel,
                            )
                        }
                    }

                    // Expandable AI Screen Trade Pilot HUD docked cleanly ABOVE WebView so chart & PixelCopy stay 100% unobstructed
                    AnimatedVisibility(
                        visible = uiState.securityConfig.aiAssistantEnabled &&
                            uiState.tradePilot.isPanelExpanded &&
                            !uiState.aviatorAssist.isPanelExpanded &&
                            fullscreenCustomView == null &&
                            !uiState.isOmniboxFocused,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TradePilotHudCard(
                                tradePilot = uiState.tradePilot,
                                accentColor = accentColor,
                                onScanAndClick = { viewModel.analyzeScreenForTrade(executeClick = true) },
                                onAnalyzeOnly = { viewModel.analyzeScreenForTrade(executeClick = false) },
                                onExecuteLastDecision = viewModel::executeLastTradeDecision,
                                onToggleAutoPilot = viewModel::toggleTradeAutoPilot,
                                onSelectMinConfidence = viewModel::setTradeMinConfidence,
                                onReportTradeOutcome = viewModel::reportManualTradeOutcome,
                                onToggleSelfAdapt = viewModel::toggleTradeSelfAdapt,
                                onResetTradeLearning = viewModel::resetTradeLearning,
                                onExportCsv = viewModel::exportTradeHistoryCsv,
                                onOpenAiSetup = { showAiSetupDialog = true },
                                onToggleLocalVisionMode = viewModel::setTradeLocalVisionMode,
                                onSwitchToOnDeviceAndRetry = viewModel::switchTradeToOnDeviceAndRetry,
                                onDismiss = viewModel::closeTradePilotPanel,
                            )
                        }
                    }

                    // Expandable Web Aviator Assist HUD docked cleanly ABOVE external web games
                    AnimatedVisibility(
                        visible = uiState.aviatorAssist.isPanelExpanded &&
                            !activeTab.isStartPage &&
                            fullscreenCustomView == null &&
                            !uiState.isOmniboxFocused,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AviatorWebAssistHudCard(
                                assist = uiState.aviatorAssist,
                                accentColor = accentColor,
                                onStartAssist = viewModel::startAviatorWebAssist,
                                onStopAssist = viewModel::stopAviatorWebAssist,
                                onSetTargetX = viewModel::setAviatorAssistTargetX,
                                onToggleAutoTap = viewModel::setAviatorAssistAutoTap,
                                onTogglePinSpot = viewModel::toggleAviatorPinCashOutSpot,
                                onManualTapCashOut = viewModel::triggerManualAviatorCashOutNow,
                                onDismiss = viewModel::closeAviatorAssistPanel,
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        BrowserWebView(
                            url = activeTab.url,
                            tabKey = activeTab.id,
                            javaScriptEnabled = !effectiveNoScript,
                            enforceHttps = cfg.httpsEverywhereEnabled,
                            useTorSocks5Proxy = cfg.browserMode == BrowserMode.TOR_ONION,
                            torProxyHost = cfg.torProxyHost,
                            torProxyPort = cfg.torProxyPort,
                            torProxyScheme = cfg.torProxyProtocol.scheme,
                            blockThirdPartyCookies = cfg.blockThirdPartyCookies,
                            manageProxyOverride = false,
                            externalWebViewFactory = { viewContext ->
                                val wv = viewModel.webViewPool.getOrCreateWebView(
                                    tabId = activeTab.id,
                                    seed = activeTab.fingerprintSeed,
                                    config = cfg,
                                    hostContext = viewContext,
                                )
                                if (wv.url.isNullOrBlank() && !activeTab.isStartPage) {
                                    viewModel.webViewPool.loadUrlForTab(
                                        tabId = activeTab.id,
                                        seed = activeTab.fingerprintSeed,
                                        config = cfg,
                                        url = activeTab.url,
                                    )
                                }
                                wv
                            },
                        )

                        // Visual click target indicator on WebView (hidden during clean capture)
                        if (!uiState.tradePilot.isCapturingScreen && !uiState.autoAgent.isCapturingScreen) {
                            TradeTapIndicatorOverlay(
                                normX = uiState.tradePilot.lastTapNormX,
                                normY = uiState.tradePilot.lastTapNormY,
                                actionLabel = uiState.tradePilot.lastClickedAction,
                                onClearIndicator = viewModel::clearLastTapIndicator,
                                modifier = Modifier.fillMaxSize(),
                            )
                            TradeTapIndicatorOverlay(
                                normX = uiState.autoAgent.lastTapNormX,
                                normY = uiState.autoAgent.lastTapNormY,
                                actionLabel = uiState.autoAgent.lastTapLabel,
                                onClearIndicator = viewModel::clearAutoAgentTapIndicator,
                                modifier = Modifier.fillMaxSize(),
                            )
                            TradeTapIndicatorOverlay(
                                normX = uiState.aviatorAssist.lastTapNormX,
                                normY = uiState.aviatorAssist.lastTapNormY,
                                actionLabel = uiState.aviatorAssist.lastTriggeredMultiplier?.let {
                                    "CASH OUT ${"%.2f".format(it)}x"
                                } ?: "CASH OUT",
                                onClearIndicator = viewModel::clearAviatorAssistTapIndicator,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Spot pinning crosshair / persistent Cash-Out marker over WebView
                        if (uiState.aviatorAssist.isPinningTapSpot ||
                            (uiState.aviatorAssist.isPanelExpanded && uiState.aviatorAssist.pinnedCustomNormX != null)
                        ) {
                            AviatorSpotPinOverlay(
                                pinnedNormX = uiState.aviatorAssist.pinnedCustomNormX,
                                pinnedNormY = uiState.aviatorAssist.pinnedCustomNormY,
                                isPinning = uiState.aviatorAssist.isPinningTapSpot,
                                onSpotSelected = viewModel::pinCustomAviatorCashOutSpot,
                                onCancelPinning = viewModel::toggleAviatorPinCashOutSpot,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Compact Top-Start Web Aviator Assist Quick Pill + One-Tap OFF button
                        if (!uiState.aviatorAssist.isPanelExpanded &&
                            !uiState.aviatorAssist.isPinningTapSpot &&
                            fullscreenCustomView == null &&
                            !uiState.isOmniboxFocused &&
                            !uiState.tradePilot.isCapturingScreen &&
                            !uiState.autoAgent.isCapturingScreen
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 8.dp, start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (uiState.aviatorAssist.isMonitoring) shieldColors.secureGreen else accentColor.copy(alpha = 0.55f),
                                    ),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = viewModel::toggleAviatorAssistPanel)
                                        .testTag("aviator_assist_quick_pill"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FlightTakeoff,
                                            contentDescription = stringResource(R.string.aviator_assist_menu_item),
                                            tint = if (uiState.aviatorAssist.isMonitoring) shieldColors.secureGreen else shieldColors.warningAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (uiState.aviatorAssist.isMonitoring) {
                                                stringResource(R.string.aviator_assist_active_pill)
                                            } else {
                                                stringResource(R.string.aviator_assist_quick_pill)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (uiState.aviatorAssist.isMonitoring) shieldColors.secureGreen else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                if (uiState.aviatorAssist.isMonitoring) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .minimumInteractiveComponentSize()
                                            .clickable(onClick = viewModel::stopAviatorWebAssist)
                                            .testTag("aviator_assist_quick_off_pill"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PowerSettingsNew,
                                                contentDescription = "Turn OFF Web Aviator Assist",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Top-Right AI Controls (hidden when AI switched OFF, expanded, or capturing)
                        if (uiState.securityConfig.aiAssistantEnabled &&
                            fullscreenCustomView == null &&
                            !uiState.isOmniboxFocused &&
                            !uiState.tradePilot.isPanelExpanded &&
                            !uiState.tradePilot.isCapturingScreen &&
                            !uiState.autoAgent.isPanelExpanded &&
                            !uiState.autoAgent.isCapturingScreen
                        ) {
                            WebOverlayAiControls(
                                tradePilot = uiState.tradePilot,
                                autoAgent = uiState.autoAgent,
                                accentColor = accentColor,
                                onToggleAutoAgent = viewModel::toggleAutoAgentPanel,
                                onToggleTradePilot = viewModel::toggleTradePilotPanel,
                                onOpenGeminiChat = onOpenGeminiAssistant,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp),
                            )
                        }

                        // Error / Onion Proxy Recovery Overlay
                        if (activeTab.lastError != null) {
                            WebErrorOverlay(
                                tab = activeTab,
                                torProxyState = uiState.torProxyState,
                                proxyEndpoint = uiState.securityConfig.torEndpoint,
                                onRetry = { viewModel.reloadOrStop() },
                                onSwitchToSurface = { viewModel.switchBrowserMode(BrowserMode.SURFACE) },
                                onAutoConnectTorVpn = {
                                    viewModel.openTorVpnOnboarding(
                                        pendingOnionUrl = activeTab.url.takeIf { activeTab.isOnionAddress },
                                        autoStart = true,
                                    )
                                },
                                onOpenProxySettings = onOpenSecuritySettings,
                            )
                        }
                    }
                }
            }

            // Encrypted Omnibox Recent Searches Dropdown
            AnimatedVisibility(
                visible = uiState.isOmniboxFocused && omniboxSuggestions.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("omnibox_suggestions_panel"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "AES-256 encrypted search history",
                                    tint = shieldColors.secureGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Encrypted Recent Searches",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = shieldColors.secureGreen,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            TextButton(
                                onClick = viewModel::clearRecentSearches,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("omnibox_clear_history_button"),
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        omniboxSuggestions.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        focusManager.clearFocus()
                                        viewModel.openUrlOrSearch(item.query)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("omnibox_suggestion_item_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val isUrlSuggestion = item.resolvedUrl.startsWith("http://", ignoreCase = true) ||
                                    item.resolvedUrl.startsWith("https://", ignoreCase = true)
                                if (isUrlSuggestion) {
                                    WebsiteLogo(
                                        url = item.resolvedUrl,
                                        title = item.query,
                                        accentColor = if (item.isOnion) shieldColors.torAccent else accentColor,
                                        size = 28.dp,
                                        cornerRadius = 7.dp,
                                        isOnion = item.isOnion,
                                        allowNetworkFetch = !isTorMode && !item.isOnion,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (item.isOnion) Icons.Rounded.Security else Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = if (item.isOnion) shieldColors.torAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.query,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.resolvedUrl != item.query) {
                                        Text(
                                            text = item.resolvedUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.deleteRecentSearch(item.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("omnibox_delete_suggestion_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove search entry",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            fullscreenCustomView?.let { customVideo ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    AndroidView(
                        factory = { customVideo },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Status Banner Snackbar
            AnimatedVisibility(
                visible = uiState.statusBannerMessage != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 12.dp,
                        end = if (activeTab.isStartPage) 88.dp else 12.dp,
                        bottom = 12.dp,
                    ),
            ) {
                uiState.statusBannerMessage?.let { message ->
                    Snackbar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        action = {
                            TextButton(onClick = viewModel::dismissStatusBanner) {
                                Text("OK")
                            }
                        },
                    ) {
                        Text(message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    popupWebView?.let { activePopup ->
        Dialog(
            onDismissRequest = viewModel::dismissPopupWebView,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            ProvideSafeTextToolbar {
                BackHandler(onBack = viewModel::dismissPopupWebView)
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(10.dp)
                        .testTag("auth_popup_dialog"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = activePopup.url?.takeIf { it.isNotBlank() } ?: "Account Sign-In",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = viewModel::dismissPopupWebView,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_auth_popup_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close sign-in window",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider()
                        AndroidView(
                            factory = {
                                (activePopup as? BackgroundCapableWebView)?.dismissActiveActionMode()
                                (activePopup.parent as? ViewGroup)?.removeView(activePopup)
                                activePopup
                            },
                            onRelease = { view ->
                                (view as? BackgroundCapableWebView)?.dismissActiveActionMode()
                                view.clearFocus()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showTabSwitcher) {
        TabSwitcherSheet(
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            onNewSurfaceTab = { viewModel.createNewTab(BrowserMode.SURFACE) },
            onNewTorTab = { viewModel.createNewTab(BrowserMode.TOR_ONION) },
            onDismiss = { showTabSwitcher = false },
        )
    }

    if (showQuickShields) {
        QuickShieldSheet(
            tab = activeTab,
            config = uiState.securityConfig,
            isBackgroundServiceRunning = isForegroundServiceRunning,
            onToggleNoScript = viewModel::setNoScript,
            onToggleFingerprint = viewModel::setFingerprintRandomization,
            onToggleHttpsEverywhere = viewModel::setHttpsEverywhere,
            onToggleWebRtc = viewModel::setWebRtcLeakProtection,
            onToggleTrackerBlocker = viewModel::setTrackerBlocker,
            onTogglePopupBlocker = viewModel::setPopupBlocker,
            onToggleSiteAdBlockWhitelist = viewModel::toggleAdBlockWhitelistCurrentSite,
            onToggleThirdPartyCookies = viewModel::setBlockThirdPartyCookies,
            onToggleBackgroundLiveService = viewModel::setBackgroundLiveServiceEnabled,
            onToggleBackgroundMedia = viewModel::setBackgroundMediaPlayback,
            onToggleDesktopMode = { enabled -> viewModel.setDesktopModeForTab(activeTab.id, enabled) },
            onSelectBrowserMode = viewModel::switchBrowserMode,
            onRotateSeed = viewModel::regenerateFingerprintSeed,
            onOpenTorVpnOnboarding = {
                showQuickShields = false
                viewModel.openTorVpnOnboarding(
                    pendingOnionUrl = activeTab.url.takeIf { activeTab.isOnionAddress },
                    autoStart = false,
                )
            },
            onOpenCircuitDiagnostics = {
                showQuickShields = false
                showCircuitDiagnostics = true
            },
            onOpenFullSettings = onOpenSecuritySettings,
            onDismiss = { showQuickShields = false },
        )
    }

    if (showCircuitDiagnostics) {
        CircuitDiagnosticSheet(
            tab = activeTab,
            config = uiState.securityConfig,
            proxyState = uiState.torProxyState,
            diagnostic = uiState.circuitDiagnostic,
            onRunDiagnostics = { viewModel.runCircuitDiagnostics(verifyExit = true) },
            onRequestNewCircuit = viewModel::requestNewTorCircuit,
            onSaveBridgeConfig = viewModel::saveBridgeConfiguration,
            onDismiss = { showCircuitDiagnostics = false },
        )
    }

    if (uiState.showDisclaimerDialog) {
        DisclaimerDialog(onAccept = viewModel::acceptDisclaimer)
    }

    if (uiState.torVpnOnboarding.isSheetVisible && !uiState.showDisclaimerDialog) {
        TorVpnOnboardingSheet(
            state = uiState.torVpnOnboarding,
            config = uiState.securityConfig,
            vpnStatus = vpnTunnelStatus,
            torProxyState = uiState.torProxyState,
            onAutoConnect = { vpnGrantedNow ->
                viewModel.startAutomaticTorVpnSetup(vpnConsentGrantedNow = vpnGrantedNow)
            },
            onOpenInstalledTorApp = viewModel::launchInstalledTorAppFromOnboarding,
            onInstallOrbot = viewModel::installOrbotFromOnboarding,
            onContinueWithVpnOnly = viewModel::continueWithVpnOnlyFromOnboarding,
            onFinishReady = viewModel::finishOnboardingReady,
            onToggleAutoVpnInTorMode = viewModel::setAutoConnectVpnInTorMode,
            onDismiss = { viewModel.dismissTorVpnOnboarding(markCompleted = true) },
        )
    }

    uiState.pendingDownload?.let { pending ->
        DownloadSandboxDialog(
            request = pending,
            onConfirm = viewModel::confirmPendingDownload,
            onCancel = viewModel::cancelPendingDownload,
        )
    }

    if (uiState.showShredConfirmDialog) {
        ShredConfirmDialog(
            onConfirm = viewModel::confirmShredSession,
            onDismiss = viewModel::dismissShredConfirm,
        )
    }

    uiState.linkMenuTarget?.let { target ->
        LinkActionSheet(
            target = target,
            isTorMode = isTorMode,
            onInstallToHomeScreenAndMenu = { title, url ->
                viewModel.installLinkToHomeAndMenu(context, title, url)
            },
            onPinToStartMenuOnly = { title, url ->
                viewModel.pinAppToStartPage(title, url)
            },
            onOpenInNewTab = { url ->
                viewModel.openExternalLaunchUrl(url)
            },
            onDownloadUrl = { url ->
                viewModel.requestDirectDownload(url)
            },
            onCopyUrl = { url ->
                clipboard.setText(AnnotatedString(url))
                viewModel.showStatusBanner("Copied link: $url")
            },
            onDismiss = viewModel::dismissLinkActionSheet,
        )
    }

    if (showCustomLinkInstallDialog) {
        InstallHomeAppDialog(
            onDismiss = { showCustomLinkInstallDialog = false },
            onConfirm = { rawTitle, rawUrl ->
                showCustomLinkInstallDialog = false
                viewModel.installLinkToHomeAndMenu(context, rawTitle, rawUrl)
            },
        )
    }

    if (showQrScanner) {
        QrScannerModal(
            isTorMode = isTorMode,
            onOpenScannedInput = { scannedInput ->
                showQrScanner = false
                focusManager.clearFocus()
                viewModel.openUrlOrSearch(scannedInput)
                viewModel.showStatusBanner("Opened QR link: $scannedInput")
            },
            onDismiss = { showQrScanner = false },
        )
    }

    if (showAiSetupDialog) {
        AiConnectionSetupDialog(
            onDismiss = { showAiSetupDialog = false },
            onSavedOrUpdated = viewModel::onAiConnectionUpdated,
            onKeySavedSuccess = { showAiSetupDialog = false },
        )
    }

    if (showAboutDeveloperDialog) {
        DeveloperAboutDialog(
            accentColor = accentColor,
            onDismiss = { showAboutDeveloperDialog = false },
        )
    }
}

@Composable
private fun WebErrorOverlay(
    tab: BrowserTab,
    torProxyState: TorProxyState,
    proxyEndpoint: String,
    onRetry: () -> Unit,
    onSwitchToSurface: () -> Unit,
    onAutoConnectTorVpn: () -> Unit,
    onOpenProxySettings: () -> Unit,
) {
    val shieldColors = LocalShieldColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Connection diagnostic",
                        tint = shieldColors.warningAmber,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = if (tab.isOnionAddress || tab.mode == BrowserMode.TOR_ONION) {
                            "Tor / Onion Route Failed"
                        } else {
                            "Page Could Not Load"
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                Text(
                    text = tab.lastError ?: "Unknown connection error",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (tab.mode == BrowserMode.TOR_ONION && torProxyState is TorProxyState.Unreachable) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = shieldColors.warningAmberContainer.copy(alpha = 0.45f),
                    ) {
                        Text(
                            text = "No local Tor daemon detected at $proxyEndpoint. Tap Auto-Connect Tor & VPN to detect running ports or start Orbot seamlessly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Text("Retry")
                    }
                    if (tab.mode == BrowserMode.TOR_ONION) {
                        Button(
                            onClick = onAutoConnectTorVpn,
                            colors = ButtonDefaults.buttonColors(containerColor = shieldColors.torAccent),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("error_auto_connect_tor_button"),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text("Auto-Connect Tor & VPN", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (tab.mode == BrowserMode.TOR_ONION) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = onOpenProxySettings) {
                            Text("Proxy Config")
                        }
                        if (!tab.isOnionAddress) {
                            TextButton(
                                onClick = onSwitchToSurface,
                                colors = ButtonDefaults.textButtonColors(contentColor = shieldColors.surfaceAccent),
                            ) {
                                Text("Use Surface Mode")
                            }
                        }
                    }
                }
            }
        }
    }
}
