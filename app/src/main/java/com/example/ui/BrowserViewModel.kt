package com.example.ui

import android.Manifest
import android.app.Application
import android.app.DownloadManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.AgentActionType
import com.example.browser.AgentDomElement
import com.example.browser.AgentStepDecision
import com.example.browser.AgentStepRecord
import com.example.browser.AutonomousAgentEngine
import com.example.browser.BackgroundCapableWebView
import com.example.browser.BatteryOptimizationPolicy
import com.example.browser.BrowserAgentObservation
import com.example.browser.DetectedTradeButton
import com.example.browser.DownloadFileHelper
import com.example.browser.HomeAppShortcutHelper
import com.example.browser.LiveMonitorForegroundService
import com.example.browser.LiveSessionRuntime
import com.example.browser.OnDeviceTradeSignalEngine
import com.example.browser.OnionShieldVpnService
import com.example.browser.PendingTradeSnapshot
import com.example.browser.PrivacyScripts
import com.example.browser.ResolvedClickTarget
import com.example.browser.SessionGuardEngine
import com.example.browser.SessionGuardStats
import com.example.browser.SessionMonitorSyncService
import com.example.browser.SessionMonitorSyncStatus
import com.example.browser.TorCircuitService
import com.example.browser.TorOnboardingPolicy
import com.example.browser.TorProxyController
import com.example.browser.DiscoveredTorEndpoint
import com.example.browser.TrackerAndUrlEngine
import com.example.browser.TradeDecision
import com.example.browser.TradeDomSnapshot
import com.example.browser.TradeLearningEngine
import com.example.browser.TradeLearningProfile
import com.example.browser.TradeOutcome
import com.example.browser.TradeOutcomeVerification
import com.example.browser.TradePilotHelper
import com.example.browser.TradeSignalDecision
import com.example.browser.VpnTunnelRuntime
import com.example.browser.WebViewEventCallbacks
import com.example.browser.WebViewPool
import com.example.browser.WebsiteLogoCache
import com.example.data.ABOUT_START_URL
import com.example.data.BatteryPerformanceProfile
import com.example.data.BookmarkEntity
import com.example.data.BridgeTransport
import com.example.data.BrowserLibraryRepository
import com.example.data.BrowserMode
import com.example.data.BrowserTab
import com.example.data.CircuitPrivacyLevel
import com.example.data.DecryptedVaultItem
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.LinkMenuTarget
import com.example.data.OnionShieldDatabase
import com.example.data.PendingDownloadRequest
import com.example.data.PersistedMediaState
import com.example.data.PinnedAppEntity
import com.example.data.PrivacyPreferencesRepository
import com.example.data.ProxyProtocol
import com.example.data.SearchEngine
import com.example.data.SecurityConfig
import com.example.data.SessionRoundLogEntity
import com.example.data.TorAppProvider
import com.example.data.TorCircuitDiagnostic
import com.example.data.TorOnboardingStep
import com.example.data.TorProxyState
import com.example.data.TorVpnOnboardingState
import com.example.data.VaultEntryEntity
import com.example.data.VaultEntryType
import com.example.data.VpnServerProfile
import com.example.data.VpnTunnelStatus
import com.example.data.repository.DecryptedSearchHistoryItem
import com.example.data.repository.EncryptedSearchHistoryRepository
import com.example.data.repository.GeminiShieldRepository
import com.example.data.repository.SessionMonitorFirestoreRepository
import com.example.gaming.AviatorServerState
import com.example.gaming.AviatorWebAssistEngine
import com.example.gaming.AviatorWebAssistUiState
import com.example.gaming.AviatorWebDomSnapshot
import com.example.gaming.LocalAviatorServer
import com.example.security.VaultCryptoManager
import com.example.ui.screens.AppLockPolicy
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.UUID
import javax.crypto.SecretKey
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class TradePilotUiState(
    val isPanelExpanded: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isCapturingScreen: Boolean = false,
    val isAutoPilotRunning: Boolean = false,
    val minConfidencePercent: Int = 60,
    val cooldownSeconds: Int = 8,
    val lastDecision: TradeSignalDecision? = null,
    val lastResolvedTarget: ResolvedClickTarget? = null,
    val lastClickedAction: String? = null,
    val lastClickedAtMs: Long = 0L,
    val lastTapNormX: Float? = null,
    val lastTapNormY: Float? = null,
    val totalExecutionsCount: Int = 0,
    val lastError: String? = null,
    val needsAiKeySetup: Boolean = false,
    val learningProfile: TradeLearningProfile = TradeLearningProfile(),
    val pendingVerification: PendingTradeSnapshot? = null,
    val isVerifyingOutcome: Boolean = false,
    val useLocalVisionOnly: Boolean = false,
    val lastAnalysisSource: String? = null,
    val autoSwitchedToLocalDueToBilling: Boolean = false,
)

data class AutoAgentUiState(
    val isPanelExpanded: Boolean = false,
    val isRunning: Boolean = false,
    val isCapturingScreen: Boolean = false,
    val currentGoal: String = "",
    val currentStepNumber: Int = 0,
    val maxSteps: Int = 8,
    val statusText: String = "",
    val finalSummary: String? = null,
    val lastError: String? = null,
    val needsAiKeySetup: Boolean = false,
    val steps: List<AgentStepRecord> = emptyList(),
    val lastTapNormX: Float? = null,
    val lastTapNormY: Float? = null,
    val lastTapLabel: String? = null,
)

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = tabs.first().id,
    val omniboxInput: String = "",
    val isOmniboxFocused: Boolean = false,
    val securityConfig: SecurityConfig = SecurityConfig(),
    val torProxyState: TorProxyState = TorProxyState.Inactive,
    val circuitDiagnostic: TorCircuitDiagnostic = TorCircuitDiagnostic(),
    val totalTrackersBlocked: Int = 0,
    val totalScriptsBlocked: Int = 0,
    val pendingDownload: PendingDownloadRequest? = null,
    val downloadFailureReasons: Map<Long, String> = emptyMap(),
    val showDisclaimerDialog: Boolean = false,
    val showShredConfirmDialog: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val vaultLockedCount: Int = 0,
    val vaultPinConfigured: Boolean = false,
    val wrappedVaultDek: String? = null,
    val decryptedVaultItems: List<DecryptedVaultItem> = emptyList(),
    val linkMenuTarget: LinkMenuTarget? = null,
    val statusBannerMessage: String? = null,
    val isAppLocked: Boolean = true,
    val isAppLockConfigLoaded: Boolean = false,
    val tradePilot: TradePilotUiState = TradePilotUiState(),
    val autoAgent: AutoAgentUiState = AutoAgentUiState(),
    val aviatorAssist: AviatorWebAssistUiState = AviatorWebAssistUiState(),
    val torVpnOnboarding: TorVpnOnboardingState = TorVpnOnboardingState(),
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application), WebViewEventCallbacks {

    private val prefsRepo = PrivacyPreferencesRepository(application)
    private val localDb = OnionShieldDatabase.getInstance(application)
    private val libraryRepo = BrowserLibraryRepository(localDb)
    private val searchHistoryRepo = EncryptedSearchHistoryRepository(application, localDb.searchHistoryDao())
    private val geminiShieldRepository = GeminiShieldRepository().apply {
        attachAppContext(application)
    }
    val webViewPool = WebViewPool(application, this)
    private val autoFallbackAttemptedIds = mutableSetOf<Long>()
    private var tradeAutoPilotJob: Job? = null
    private var pendingOutcomeJob: Job? = null
    private var autonomousAgentJob: Job? = null
    private var aviatorAssistJob: Job? = null
    private var torOnboardingJob: Job? = null
    private var awaitingExternalTorResume: Boolean = false
    private var lastDetectedTradeButtons: List<DetectedTradeButton> = emptyList()
    private var lastTradeExecuteRequested: Boolean = false

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = libraryRepo.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = libraryRepo.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = libraryRepo.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedApps: StateFlow<List<PinnedAppEntity>> = libraryRepo.pinnedApps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionRoundLogs: StateFlow<List<SessionRoundLogEntity>> = libraryRepo.sessionRoundLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearchHistory: StateFlow<List<DecryptedSearchHistoryItem>> =
        searchHistoryRepo.observeRecentSearches(limit = 30)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val omniboxSuggestions: StateFlow<List<DecryptedSearchHistoryItem>> = combine(
        recentSearchHistory,
        _uiState.map { it.omniboxInput to it.isOmniboxFocused }.distinctUntilChanged(),
    ) { items, (input, focused) ->
        if (!focused) {
            emptyList()
        } else {
            val activeUrl = _uiState.value.activeTab.url
            val queryFilter = if (input == activeUrl) "" else input
            EncryptedSearchHistoryRepository.filterSuggestions(items, queryFilter, maxResults = 6)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isForegroundServiceRunning: StateFlow<Boolean> = LiveSessionRuntime.isForegroundServiceRunning
    val isMediaPlaybackActive: StateFlow<Boolean> = LiveSessionRuntime.isMediaPlaybackActive
    val activeMediaTitle: StateFlow<String> = LiveSessionRuntime.activeMediaTitle
    val vpnTunnelStatus: StateFlow<VpnTunnelStatus> = VpnTunnelRuntime.status
    val aviatorServerState: StateFlow<AviatorServerState> = LocalAviatorServer.state

    val sessionGuardStats: StateFlow<SessionGuardStats> = combine(
        sessionRoundLogs,
        _uiState,
        LiveSessionRuntime.elapsedMinutes,
    ) { rounds, state, elapsed ->
        val cfg = state.securityConfig
        SessionGuardEngine.computeSessionStats(
            rounds = rounds,
            guardEnabled = cfg.sessionGuardEnabled,
            elapsedMinutes = elapsed,
            timeLimitMinutes = cfg.sessionTimeLimitMinutes,
            budgetLimit = cfg.sessionBudgetLimit,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionGuardStats())

    private val sessionMonitorSyncService: SessionMonitorSyncService? = runCatching {
        SessionMonitorSyncService(
            repository = SessionMonitorFirestoreRepository(application),
            auth = Firebase.auth,
            scope = viewModelScope,
        )
    }.getOrNull()

    val monitorSyncStatus: StateFlow<SessionMonitorSyncStatus> = combine(
        LiveSessionRuntime.isForegroundServiceRunning,
        LiveSessionRuntime.foregroundSyncStatus,
        sessionMonitorSyncService?.syncStatus ?: MutableStateFlow(SessionMonitorSyncStatus.Disabled),
    ) { serviceRunning, serviceStatus, vmStatus ->
        if (serviceRunning) serviceStatus else vmStatus
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionMonitorSyncStatus.Disabled)

    private val _fullscreenCustomView = MutableStateFlow<View?>(null)
    val fullscreenCustomView: StateFlow<View?> = _fullscreenCustomView.asStateFlow()
    private var customVideoCallback: WebChromeClient.CustomViewCallback? = null

    private val _popupWebView = MutableStateFlow<WebView?>(null)
    val popupWebView: StateFlow<WebView?> = _popupWebView.asStateFlow()

    val isCurrentPageBookmarked: StateFlow<Boolean> = combine(_uiState, bookmarks) { state, list ->
        val url = state.activeTab.url
        url != ABOUT_START_URL && list.any { it.url == url }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private var lastAppliedProxyKey: String? = null
    private var autoStartedBackgroundService = false
    private var latestEncryptedVaultEntities: List<VaultEntryEntity> = emptyList()
    private var unlockedVaultKey: SecretKey? = null
    @Volatile
    private var persistentSurfaceSeed: String = _uiState.value.activeTab.fingerprintSeed

    init {
        viewModelScope.launch {
            libraryRepo.ensureDefaultHomeAppsSeeded()
        }

        viewModelScope.launch {
            val resolvedSeed = prefsRepo.ensureSurfaceDeviceSeed(persistentSurfaceSeed)
            persistentSurfaceSeed = resolvedSeed
            val resolvedProfile = PrivacyScripts.profileForSeed(resolvedSeed, BrowserMode.SURFACE)
            _uiState.update { state ->
                state.copy(
                    tabs = state.tabs.map { tab ->
                        if (tab.mode == BrowserMode.SURFACE && tab.isStartPage) {
                            tab.copy(
                                fingerprintSeed = resolvedSeed,
                                userAgentLabel = resolvedProfile.label,
                            )
                        } else {
                            tab
                        }
                    },
                )
            }
            prefsRepo.surfaceDeviceSeed.collectLatest { savedSeed ->
                if (!savedSeed.isNullOrBlank()) {
                    persistentSurfaceSeed = savedSeed
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.authenticatedSessionHosts.collectLatest { hosts ->
                webViewPool.updateAuthenticatedHosts(hosts)
            }
        }

        viewModelScope.launch {
            prefsRepo.tradeLearningProfile.collectLatest { profile ->
                _uiState.update { state ->
                    state.copy(
                        tradePilot = state.tradePilot.copy(
                            learningProfile = profile,
                            minConfidencePercent = if (profile.selfAdaptEnabled) {
                                profile.adaptedMinConfidence
                            } else {
                                state.tradePilot.minConfidencePercent
                            },
                            cooldownSeconds = if (profile.selfAdaptEnabled) {
                                profile.adaptedCooldownSec
                            } else {
                                state.tradePilot.cooldownSeconds
                            },
                        ),
                    )
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.securityConfig.collectLatest { config ->
                _uiState.update { current ->
                    val nextLocked = AppLockPolicy.resolveConfigUpdate(
                        currentLocked = current.isAppLocked,
                        isConfigLoaded = current.isAppLockConfigLoaded,
                        biometricAppLockEnabled = config.biometricAppLockEnabled,
                    )
                    current.copy(
                        securityConfig = config,
                        showDisclaimerDialog = !config.disclaimerAccepted,
                        isAppLocked = nextLocked,
                        isAppLockConfigLoaded = true,
                    )
                }
                webViewPool.updateSecurityConfig(config)

                val proxyKey = "${config.browserMode}:${config.torProxyProtocol}:${config.torProxyHost}:${config.torProxyPort}"
                if (proxyKey != lastAppliedProxyKey) {
                    val isColdStartSurface = lastAppliedProxyKey == null && config.browserMode == BrowserMode.SURFACE
                    lastAppliedProxyKey = proxyKey
                    if (isColdStartSurface) {
                        _uiState.update { it.copy(torProxyState = TorProxyState.Inactive) }
                    } else {
                        applyProxyForMode(config)
                    }
                }

                if (!autoStartedBackgroundService) {
                    autoStartedBackgroundService = true
                    if (config.backgroundLiveServiceEnabled &&
                        !LiveSessionRuntime.isForegroundServiceRunning.value &&
                        hasNotificationPermission()
                    ) {
                        LiveMonitorForegroundService.start(getApplication())
                    }
                }
            }
        }

        viewModelScope.launch {
            _uiState.map { it.activeTab.url }
                .distinctUntilChanged()
                .collectLatest { url ->
                    LiveSessionRuntime.updateActiveSiteHost(url)
                }
        }

        viewModelScope.launch {
            combine(
                LiveSessionRuntime.isForegroundServiceRunning,
                LiveSessionRuntime.liveTorProxyState,
            ) { running, torState ->
                running to torState
            }.collectLatest { (running, torState) ->
                if (running && _uiState.value.securityConfig.browserMode == BrowserMode.TOR_ONION &&
                    torState !is TorProxyState.Inactive
                ) {
                    _uiState.update { it.copy(torProxyState = torState) }
                }
            }
        }

        viewModelScope.launch {
            libraryRepo.vaultEntries.collectLatest { encrypted ->
                latestEncryptedVaultEntities = encrypted
                _uiState.update { state ->
                    val activeKey = unlockedVaultKey
                    state.copy(
                        vaultLockedCount = encrypted.size,
                        decryptedVaultItems = if (state.isVaultUnlocked && activeKey != null) {
                            decryptVaultList(encrypted, activeKey)
                        } else {
                            emptyList()
                        },
                    )
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.vaultWrappedDek.collectLatest { envelope ->
                _uiState.update { it.copy(wrappedVaultDek = envelope) }
            }
        }

        viewModelScope.launch {
            while (true) {
                LiveSessionRuntime.refreshElapsed()
                delay(15_000L)
            }
        }

        sessionMonitorSyncService?.startObserving(
            siteHostFlow = LiveSessionRuntime.activeSiteHost,
            configFlow = _uiState.map { it.securityConfig }.distinctUntilChanged(),
            statsFlow = sessionGuardStats,
            roundsFlow = sessionRoundLogs,
            isPausedFlow = LiveSessionRuntime.isForegroundServiceRunning,
        )

        viewModelScope.launch {
            LiveSessionRuntime.mediaControlCommands.collect { cmd ->
                when {
                    cmd == LiveMonitorForegroundService.CMD_PLAY_MEDIA -> webViewPool.resumeActiveMedia()
                    cmd == LiveMonitorForegroundService.CMD_PAUSE_MEDIA -> webViewPool.pauseAllMedia()
                    cmd == LiveMonitorForegroundService.CMD_STOP_MEDIA -> {
                        webViewPool.pauseAllMedia()
                        LiveSessionRuntime.clearMediaSession()
                        prefsRepo.clearPersistedMediaState()
                    }
                    cmd.startsWith(LiveMonitorForegroundService.CMD_SEEK_PREFIX) -> {
                        val seekMs = cmd.removePrefix(LiveMonitorForegroundService.CMD_SEEK_PREFIX).toLongOrNull()
                        if (seekMs != null) {
                            webViewPool.seekActiveMedia(seekMs)
                        }
                    }
                    cmd == LiveMonitorForegroundService.CMD_NEXT_TRACK -> webViewPool.skipNextMedia()
                    cmd == LiveMonitorForegroundService.CMD_PREV_TRACK -> webViewPool.skipPrevMedia()
                }
            }
        }

        viewModelScope.launch {
            combine(
                LiveSessionRuntime.hasMediaSession,
                LiveSessionRuntime.activeMediaTitle,
                LiveSessionRuntime.activeMediaArtist,
                LiveSessionRuntime.activeMediaUrl,
                LiveSessionRuntime.activeMediaPositionMs,
            ) { hasSession, title, artist, url, posMs ->
                PersistedMediaState(
                    title = if (hasSession) title else "",
                    artist = artist,
                    url = url,
                    positionMs = posMs,
                    durationMs = LiveSessionRuntime.activeMediaDurationMs.value,
                )
            }
                .distinctUntilChanged { old, new ->
                    old.title == new.title &&
                        old.artist == new.artist &&
                        old.url == new.url &&
                        old.durationMs == new.durationMs &&
                        (old.positionMs / 2_000L) == (new.positionMs / 2_000L)
                }
                .collectLatest { state ->
                    if (state.title.isNotBlank()) {
                        prefsRepo.savePersistedMediaState(state)
                    }
                }
        }
    }

    private suspend fun applyProxyForMode(config: SecurityConfig) {
        if (config.browserMode == BrowserMode.TOR_ONION) {
            _uiState.update { it.copy(torProxyState = TorProxyState.Checking) }
        }
        var result = TorProxyController.applyProxyMode(
            mode = config.browserMode,
            host = config.torProxyHost,
            port = config.torProxyPort,
            protocol = config.torProxyProtocol,
        )
        if (config.browserMode == BrowserMode.TOR_ONION &&
            result is TorProxyState.Unreachable &&
            config.autoDiscoverTorPort
        ) {
            val discovered = TorProxyController.autoDiscoverLocalTorProxy(
                preferredHost = config.torProxyHost,
                preferredPort = config.torProxyPort,
                preferredProtocol = config.torProxyProtocol,
            )
            if (discovered != null) {
                if (discovered.changedFromPreferred) {
                    prefsRepo.updateTorProxy(discovered.host, discovered.port, discovered.protocol)
                    result = TorProxyController.applyProxyMode(
                        mode = BrowserMode.TOR_ONION,
                        host = discovered.host,
                        port = discovered.port,
                        protocol = discovered.protocol,
                    )
                    _uiState.update {
                        it.copy(
                            statusBannerMessage = "Auto-detected Tor proxy on ${discovered.host}:${discovered.port} (${discovered.protocol.label}).",
                        )
                    }
                } else {
                    result = TorProxyState.Connected(discovered.endpoint, discovered.latencyMs)
                }
            }
        }
        _uiState.update { it.copy(torProxyState = result) }
        if (config.browserMode == BrowserMode.TOR_ONION && result is TorProxyState.Connected) {
            reloadWaitingOnionTabIfNeeded()
        }
    }

    fun switchBrowserMode(targetMode: BrowserMode) {
        viewModelScope.launch {
            prefsRepo.setBrowserMode(targetMode)
            val currentTab = _uiState.value.activeTab
            val profile = PrivacyScripts.profileForSeed(
                seed = currentTab.fingerprintSeed,
                mode = targetMode,
                isDesktopMode = currentTab.isDesktopMode,
            )
            updateTab(currentTab.id) {
                it.copy(
                    mode = targetMode,
                    userAgentLabel = profile.label,
                    lastError = null,
                )
            }
            val cfg = _uiState.value.securityConfig
            if (targetMode == BrowserMode.TOR_ONION) {
                if (!cfg.disclaimerAccepted) {
                    _uiState.update { it.copy(showDisclaimerDialog = true) }
                    return@launch
                }
                if (cfg.autoConnectVpnInTorMode &&
                    VpnTunnelRuntime.status.value is VpnTunnelStatus.Disconnected &&
                    VpnService.prepare(getApplication()) == null
                ) {
                    OnionShieldVpnService.startTunnel(getApplication(), cfg.vpnProfile)
                }
                val discovered = TorProxyController.autoDiscoverLocalTorProxy(
                    preferredHost = cfg.torProxyHost,
                    preferredPort = cfg.torProxyPort,
                    preferredProtocol = cfg.torProxyProtocol,
                )
                if (discovered == null) {
                    openTorVpnOnboarding(pendingOnionUrl = null, autoStart = true)
                } else {
                    if (discovered.changedFromPreferred) {
                        prefsRepo.updateTorProxy(discovered.host, discovered.port, discovered.protocol)
                    }
                    applyProxyForMode(cfg.copy(browserMode = BrowserMode.TOR_ONION))
                }
            }
        }
    }

    fun testTorProxyConnection() {
        viewModelScope.launch {
            val cfg = _uiState.value.securityConfig
            _uiState.update { it.copy(torProxyState = TorProxyState.Checking) }
            val discovered = if (cfg.autoDiscoverTorPort) {
                TorProxyController.autoDiscoverLocalTorProxy(
                    preferredHost = cfg.torProxyHost,
                    preferredPort = cfg.torProxyPort,
                    preferredProtocol = cfg.torProxyProtocol,
                )
            } else {
                null
            }
            val result = if (discovered != null) {
                if (discovered.changedFromPreferred) {
                    prefsRepo.updateTorProxy(discovered.host, discovered.port, discovered.protocol)
                    TorProxyController.applyProxyMode(
                        mode = cfg.browserMode,
                        host = discovered.host,
                        port = discovered.port,
                        protocol = discovered.protocol,
                    )
                }
                TorProxyState.Connected(discovered.endpoint, discovered.latencyMs)
            } else {
                TorProxyController.checkProxyReachability(
                    host = cfg.torProxyHost,
                    port = cfg.torProxyPort,
                    protocol = cfg.torProxyProtocol,
                )
            }
            _uiState.update { it.copy(torProxyState = result) }
            if (result is TorProxyState.Connected) {
                reloadWaitingOnionTabIfNeeded()
            }
        }
    }

    fun runCircuitDiagnostics(verifyExit: Boolean = true) {
        viewModelScope.launch {
            val cfg = _uiState.value.securityConfig
            _uiState.update {
                it.copy(
                    torProxyState = if (cfg.browserMode == BrowserMode.TOR_ONION) TorProxyState.Checking else it.torProxyState,
                    circuitDiagnostic = it.circuitDiagnostic.copy(isChecking = true, exitCheckError = null),
                )
            }
            val diag = TorCircuitService.runFullCircuitDiagnostics(
                config = cfg,
                verifyExit = verifyExit,
            )
            val updatedProxyState = when {
                diag.socks5HandshakeOk == true && diag.proxyLatencyMs != null ->
                    TorProxyState.Connected(cfg.torEndpoint, diag.proxyLatencyMs)
                cfg.browserMode == BrowserMode.TOR_ONION ->
                    TorProxyState.Unreachable(
                        endpoint = cfg.torEndpoint,
                        reason = "No Tor SOCKS5/HTTP daemon responding on ${cfg.torEndpoint}",
                    )
                else -> TorProxyState.Inactive
            }
            _uiState.update {
                it.copy(
                    torProxyState = updatedProxyState,
                    circuitDiagnostic = diag,
                )
            }
        }
    }

    fun requestNewTorCircuit() {
        viewModelScope.launch {
            val cfg = _uiState.value.securityConfig
            regenerateFingerprintSeed()
            val (_, message) = TorCircuitService.requestNewCircuit(
                host = cfg.torProxyHost,
                controlPort = cfg.torControlPort,
                password = cfg.torControlPassword,
            )
            _uiState.update { it.copy(statusBannerMessage = message) }
            runCircuitDiagnostics(verifyExit = true)
        }
    }

    fun selectBridgeTransport(transport: BridgeTransport) {
        viewModelScope.launch {
            prefsRepo.setBridgeTransport(transport)
        }
    }

    fun saveBridgeConfiguration(
        transport: BridgeTransport,
        customLines: String,
        controlPort: Int,
        controlPassword: String,
    ) {
        viewModelScope.launch {
            prefsRepo.updateBridgeConfig(transport, customLines, controlPort, controlPassword)
            val cfg = _uiState.value.securityConfig
            val (_, message) = TorCircuitService.pushBridgesToControlPort(
                host = cfg.torProxyHost,
                controlPort = controlPort,
                password = controlPassword,
                transport = transport,
                customLines = customLines,
            )
            _uiState.update { it.copy(statusBannerMessage = message) }
            runCircuitDiagnostics(verifyExit = false)
        }
    }

    fun openUrlOrSearch(rawInput: String, targetTabId: String = _uiState.value.activeTabId) {
        val cfg = _uiState.value.securityConfig
        val resolved = TrackerAndUrlEngine.resolveInputToUrl(
            rawInput = rawInput,
            mode = cfg.browserMode,
            httpsEverywhere = cfg.httpsEverywhereEnabled,
            searchEngine = cfg.searchEngine,
        )
        val isOnion = TrackerAndUrlEngine.isOnionUrl(resolved)

        // Automatically elevate to Tor Onion mode if user enters a .onion domain
        if (isOnion && cfg.browserMode != BrowserMode.TOR_ONION) {
            viewModelScope.launch {
                prefsRepo.setBrowserMode(BrowserMode.TOR_ONION)
            }
        }

        val effectiveMode = if (isOnion) BrowserMode.TOR_ONION else cfg.browserMode
        updateTab(targetTabId) { tab ->
            tab.copy(
                url = resolved,
                title = if (resolved == ABOUT_START_URL) "Start Page" else resolved,
                isOnionAddress = isOnion,
                isHttpsSecure = resolved.startsWith("https://", ignoreCase = true) || isOnion,
                lastError = null,
                mode = effectiveMode,
            )
        }
        _uiState.update {
            it.copy(
                omniboxInput = if (resolved == ABOUT_START_URL) "" else resolved,
                isOmniboxFocused = false,
            )
        }
        if (resolved != ABOUT_START_URL) {
            val cleanQuery = rawInput.trim()
            if (cleanQuery.isNotEmpty()) {
                viewModelScope.launch {
                    searchHistoryRepo.recordSearch(
                        rawQuery = cleanQuery,
                        resolvedUrl = resolved,
                        isOnion = isOnion,
                    )
                }
            }
            val tab = _uiState.value.tabs.firstOrNull { it.id == targetTabId } ?: _uiState.value.activeTab
            if (isOnion && _uiState.value.torProxyState !is TorProxyState.Connected) {
                viewModelScope.launch {
                    val discovered = TorProxyController.autoDiscoverLocalTorProxy(
                        preferredHost = cfg.torProxyHost,
                        preferredPort = cfg.torProxyPort,
                        preferredProtocol = cfg.torProxyProtocol,
                    )
                    if (discovered != null) {
                        if (discovered.changedFromPreferred) {
                            prefsRepo.updateTorProxy(discovered.host, discovered.port, discovered.protocol)
                        }
                        val torConfig = cfg.copy(
                            browserMode = BrowserMode.TOR_ONION,
                            torProxyHost = discovered.host,
                            torProxyPort = discovered.port,
                            torProxyProtocol = discovered.protocol,
                        )
                        applyProxyForMode(torConfig)
                        if (torConfig.autoConnectVpnInTorMode &&
                            VpnTunnelRuntime.status.value is VpnTunnelStatus.Disconnected &&
                            VpnService.prepare(getApplication()) == null
                        ) {
                            OnionShieldVpnService.startTunnel(getApplication(), torConfig.vpnProfile)
                        }
                        webViewPool.loadUrlForTab(tab.id, tab.fingerprintSeed, torConfig, resolved)
                    } else {
                        openTorVpnOnboarding(pendingOnionUrl = resolved, autoStart = true)
                    }
                }
            } else {
                webViewPool.loadUrlForTab(
                    tab.id,
                    tab.fingerprintSeed,
                    if (isOnion) cfg.copy(browserMode = BrowserMode.TOR_ONION) else cfg,
                    resolved,
                )
            }
        }
    }

    fun deleteRecentSearch(id: Long) {
        viewModelScope.launch {
            searchHistoryRepo.deleteSearch(id)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            searchHistoryRepo.clearAll()
            _uiState.update { it.copy(statusBannerMessage = "Encrypted omnibox search history cleared.") }
        }
    }

    fun openExternalLaunchUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return
        }
        val currentActive = _uiState.value.activeTab
        if (currentActive.isStartPage) {
            openUrlOrSearch(trimmed, currentActive.id)
        } else {
            val targetMode = if (TrackerAndUrlEngine.isOnionUrl(trimmed)) BrowserMode.TOR_ONION else BrowserMode.SURFACE
            createNewTab(mode = targetMode, initialUrl = trimmed)
        }
    }

    fun onOmniboxChanged(text: String) {
        _uiState.update { it.copy(omniboxInput = text) }
    }

    fun onOmniboxFocusChanged(focused: Boolean) {
        _uiState.update { state ->
            val currentUrl = state.activeTab.url
            val nextInput = if (focused) {
                if (currentUrl == ABOUT_START_URL) "" else currentUrl
            } else {
                if (currentUrl == ABOUT_START_URL) "" else currentUrl
            }
            state.copy(isOmniboxFocused = focused, omniboxInput = nextInput)
        }
    }

    fun createNewTab(mode: BrowserMode = _uiState.value.securityConfig.browserMode, initialUrl: String = ABOUT_START_URL) {
        val seed = if (mode == BrowserMode.SURFACE) {
            persistentSurfaceSeed
        } else {
            UUID.randomUUID().toString().take(8).uppercase()
        }
        val profile = PrivacyScripts.profileForSeed(seed, mode)
        val newTab = BrowserTab(
            mode = mode,
            url = initialUrl,
            title = if (initialUrl == ABOUT_START_URL) "Start Page" else initialUrl,
            fingerprintSeed = seed,
            userAgentLabel = profile.label,
        )
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                omniboxInput = if (initialUrl == ABOUT_START_URL) "" else initialUrl,
                isOmniboxFocused = false,
            )
        }
        viewModelScope.launch {
            if (mode != _uiState.value.securityConfig.browserMode) {
                prefsRepo.setBrowserMode(mode)
            }
        }
        if (initialUrl != ABOUT_START_URL) {
            openUrlOrSearch(initialUrl, newTab.id)
        } else {
            webViewPool.setActiveTab(newTab.id, _uiState.value.securityConfig.batteryProfile)
        }
    }

    fun selectTab(tabId: String) {
        val target = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        webViewPool.setActiveTab(tabId, _uiState.value.securityConfig.batteryProfile)
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                omniboxInput = if (target.isStartPage) "" else target.url,
                isOmniboxFocused = false,
            )
        }
        viewModelScope.launch {
            if (target.mode != _uiState.value.securityConfig.browserMode) {
                prefsRepo.setBrowserMode(target.mode)
            }
        }
    }

    fun closeTab(tabId: String) {
        if (_uiState.value.activeTabId == tabId) {
            stopAviatorWebAssist()
        }
        exitFullscreenVideo()
        webViewPool.destroyTabWebView(tabId)
        _uiState.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val mode = state.securityConfig.browserMode
                val seed = if (mode == BrowserMode.SURFACE) {
                    persistentSurfaceSeed
                } else {
                    UUID.randomUUID().toString().take(8).uppercase()
                }
                val profile = PrivacyScripts.profileForSeed(seed, mode)
                val fresh = BrowserTab(
                    mode = mode,
                    fingerprintSeed = seed,
                    userAgentLabel = profile.label,
                )
                webViewPool.setActiveTab(fresh.id, state.securityConfig.batteryProfile)
                state.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    omniboxInput = "",
                )
            } else {
                val nextActive = if (state.activeTabId == tabId) remaining.last() else remaining.first { it.id == state.activeTabId }
                webViewPool.setActiveTab(nextActive.id, state.securityConfig.batteryProfile)
                state.copy(
                    tabs = remaining,
                    activeTabId = nextActive.id,
                    omniboxInput = if (nextActive.isStartPage) "" else nextActive.url,
                )
            }
        }
    }

    fun goBack(): Boolean {
        val tab = _uiState.value.activeTab
        val wv = webViewPool.getWebView(tab.id)
        return if (wv != null && wv.canGoBack()) {
            wv.goBack()
            true
        } else if (!tab.isStartPage) {
            updateTab(tab.id) {
                it.copy(
                    url = ABOUT_START_URL,
                    title = "Start Page",
                    isLoading = false,
                    canGoBack = false,
                    lastError = null,
                )
            }
            _uiState.update { it.copy(omniboxInput = "") }
            true
        } else {
            false
        }
    }

    fun goForward() {
        val tab = _uiState.value.activeTab
        webViewPool.getWebView(tab.id)?.let { wv ->
            if (wv.canGoForward()) wv.goForward()
        }
    }

    fun reloadOrStop() {
        val tab = _uiState.value.activeTab
        if (tab.isStartPage) return
        val wv = webViewPool.getWebView(tab.id)
        if (tab.isLoading) {
            wv?.stopLoading()
            updateTab(tab.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            updateTab(tab.id) { it.copy(lastError = null) }
            wv?.reload() ?: openUrlOrSearch(tab.url, tab.id)
        }
    }

    fun goHome() {
        stopAviatorWebAssist()
        exitFullscreenVideo()
        val tab = _uiState.value.activeTab
        updateTab(tab.id) {
            it.copy(
                url = ABOUT_START_URL,
                title = "Start Page",
                isLoading = false,
                progress = 0,
                lastError = null,
            )
        }
        _uiState.update { it.copy(omniboxInput = "") }
    }

    fun requestShredSession() {
        _uiState.update { it.copy(showShredConfirmDialog = true) }
    }

    fun dismissShredConfirm() {
        _uiState.update { it.copy(showShredConfirmDialog = false) }
    }

    fun confirmShredSession() {
        tradeAutoPilotJob?.cancel()
        tradeAutoPilotJob = null
        pendingOutcomeJob?.cancel()
        pendingOutcomeJob = null
        stopAviatorWebAssist()
        dismissPopupWebView()
        webViewPool.shredAllSessions()
        LiveSessionRuntime.clearMediaSession()
        unlockedVaultKey = null
        val seed = UUID.randomUUID().toString().take(8).uppercase()
        persistentSurfaceSeed = seed
        viewModelScope.launch {
            searchHistoryRepo.clearAll()
            prefsRepo.clearPersistedMediaState()
            prefsRepo.rotateSurfaceDeviceSeed(seed)
            prefsRepo.clearAuthenticatedSessionHosts()
        }
        val mode = _uiState.value.securityConfig.browserMode
        val profile = PrivacyScripts.profileForSeed(seed, mode)
        val cleanTab = BrowserTab(
            mode = mode,
            fingerprintSeed = seed,
            userAgentLabel = profile.label,
        )
        _uiState.update {
            it.copy(
                tabs = listOf(cleanTab),
                activeTabId = cleanTab.id,
                omniboxInput = "",
                totalTrackersBlocked = 0,
                totalScriptsBlocked = 0,
                showShredConfirmDialog = false,
                isVaultUnlocked = false,
                decryptedVaultItems = emptyList(),
                statusBannerMessage = "Session shredded: cookies, cache, storage & fingerprint seed wiped; vault locked.",
            )
        }
    }

    private fun decryptVaultList(entries: List<VaultEntryEntity>, primaryKey: SecretKey): List<DecryptedVaultItem> {
        val legacyKey by lazy { VaultCryptoManager.getOrCreateVaultKey(getApplication()) }
        return entries.mapNotNull { entity ->
            decryptSingleEntity(entity, primaryKey)
                ?: runCatching { decryptSingleEntity(entity, legacyKey) }.getOrNull()
        }
    }

    private fun decryptSingleEntity(entity: VaultEntryEntity, key: SecretKey): DecryptedVaultItem? {
        return runCatching {
            DecryptedVaultItem(
                id = entity.id,
                entryType = runCatching { VaultEntryType.valueOf(entity.entryType) }.getOrDefault(VaultEntryType.NOTE),
                title = VaultCryptoManager.decrypt(entity.titleCiphertext, key),
                secret = VaultCryptoManager.decrypt(entity.secretCiphertext, key),
                url = VaultCryptoManager.decrypt(entity.urlCiphertext, key),
                isOnion = entity.isOnion,
                updatedAt = entity.updatedAt,
            )
        }.getOrNull()
    }

    fun unlockVaultAfterBiometricAuth(authenticatedKey: SecretKey? = null) {
        val sessionKey = authenticatedKey ?: VaultCryptoManager.getOrCreateVaultKey(getApplication())
        unlockedVaultKey = sessionKey
        val decrypted = decryptVaultList(latestEncryptedVaultEntities, sessionKey)
        _uiState.update {
            it.copy(
                isVaultUnlocked = true,
                decryptedVaultItems = decrypted,
                statusBannerMessage = "Secure Vault unlocked via Biometric authentication",
            )
        }
    }

    fun saveBiometricWrappedKeyAndUnlock(dek: SecretKey, wrappedEnvelope: String) {
        viewModelScope.launch {
            prefsRepo.saveVaultWrappedDek(wrappedEnvelope)
        }
        unlockVaultAfterBiometricAuth(dek)
    }

    fun lockVault() {
        unlockedVaultKey = null
        _uiState.update {
            it.copy(
                isVaultUnlocked = false,
                decryptedVaultItems = emptyList(),
            )
        }
    }

    fun addVaultEntry(type: VaultEntryType, title: String, secret: String, url: String) {
        val key = unlockedVaultKey
        if (!_uiState.value.isVaultUnlocked || key == null) return
        val cleanTitle = title.trim().ifBlank { url.trim().ifBlank { type.label } }
        viewModelScope.launch {
            val entity = VaultEntryEntity(
                entryType = type.name,
                titleCiphertext = VaultCryptoManager.encrypt(cleanTitle, key),
                secretCiphertext = VaultCryptoManager.encrypt(secret.trim(), key),
                urlCiphertext = VaultCryptoManager.encrypt(url.trim(), key),
                isOnion = url.contains(".onion", ignoreCase = true),
            )
            libraryRepo.insertVaultEntry(entity)
            _uiState.update { it.copy(statusBannerMessage = "Sealed in AES-256 Vault: $cleanTitle") }
        }
    }

    fun deleteVaultEntry(id: Long) {
        if (!_uiState.value.isVaultUnlocked) return
        viewModelScope.launch { libraryRepo.deleteVaultEntry(id) }
    }

    fun wipeEntireVault() {
        unlockedVaultKey = null
        VaultCryptoManager.resetBiometricKek()
        viewModelScope.launch {
            libraryRepo.clearVault()
            prefsRepo.clearVaultWrappedDek()
            _uiState.update {
                it.copy(
                    isVaultUnlocked = false,
                    decryptedVaultItems = emptyList(),
                    wrappedVaultDek = null,
                    statusBannerMessage = "All encrypted vault entries permanently erased.",
                )
            }
        }
    }

    fun regenerateFingerprintSeed() {
        val seed = UUID.randomUUID().toString().take(8).uppercase()
        val tab = _uiState.value.activeTab
        val profile = PrivacyScripts.profileForSeed(seed, tab.mode, isDesktopMode = tab.isDesktopMode)
        if (tab.mode == BrowserMode.SURFACE) {
            persistentSurfaceSeed = seed
            viewModelScope.launch {
                prefsRepo.rotateSurfaceDeviceSeed(seed)
            }
        }
        webViewPool.getWebView(tab.id)?.let { it.tag = seed }
        updateTab(tab.id) {
            it.copy(fingerprintSeed = seed, userAgentLabel = profile.label)
        }
        webViewPool.updateSecurityConfig(_uiState.value.securityConfig)
        _uiState.update {
            it.copy(statusBannerMessage = "Fingerprint rotated: Seed $seed (${profile.label})")
        }
    }

    fun toggleDesktopModeForActiveTab() {
        val tab = _uiState.value.activeTab
        setDesktopModeForTab(tab.id, !tab.isDesktopMode)
    }

    fun setDesktopModeForTab(tabId: String, enabled: Boolean) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val cfg = _uiState.value.securityConfig
        val profile = PrivacyScripts.profileForSeed(
            seed = tab.fingerprintSeed,
            mode = tab.mode,
            isDesktopMode = enabled,
        )
        val desktopReloadUrl = if (enabled && !tab.isStartPage) {
            PrivacyScripts.resolveDesktopReloadUrl(tab.url)
        } else {
            null
        }
        val effectiveUrl = desktopReloadUrl ?: tab.url

        updateTab(tabId) {
            it.copy(
                isDesktopMode = enabled,
                userAgentLabel = profile.label,
                url = effectiveUrl,
                lastError = null,
            )
        }
        if (desktopReloadUrl != null && _uiState.value.activeTabId == tabId && !_uiState.value.isOmniboxFocused) {
            _uiState.update { it.copy(omniboxInput = desktopReloadUrl) }
        }

        webViewPool.setTabDesktopMode(
            tabId = tabId,
            enabled = enabled,
            seed = tab.fingerprintSeed,
            config = cfg,
            urlOverride = effectiveUrl.takeUnless { tab.isStartPage },
        )

        if (!tab.isStartPage) {
            val wv = webViewPool.getWebView(tabId)
            if (desktopReloadUrl != null || wv == null) {
                webViewPool.loadUrlForTab(tabId, tab.fingerprintSeed, cfg, effectiveUrl)
            } else {
                wv.reload()
            }
        }

        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Desktop Mode ON (${profile.label})"
                } else {
                    "Mobile Mode restored (${profile.label})"
                },
            )
        }
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun showStatusBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    fun trustCurrentSiteJavascript() {
        val tab = _uiState.value.activeTab
        if (tab.isStartPage) return
        val host = TrackerAndUrlEngine.normalizeHost(tab.url) ?: return
        viewModelScope.launch {
            prefsRepo.addTrustedJsHost(host)
            updateTab(tab.id) { it.copy(blockedScriptsCount = 0) }
            _uiState.update {
                it.copy(statusBannerMessage = "JavaScript enabled for $host")
            }
            webViewPool.getWebView(tab.id)?.reload() ?: openUrlOrSearch(tab.url, tab.id)
        }
    }

    fun pinAppToStartPage(title: String, rawUrl: String) {
        val resolved = TrackerAndUrlEngine.resolveInputToUrl(
            rawInput = rawUrl,
            mode = _uiState.value.securityConfig.browserMode,
            httpsEverywhere = _uiState.value.securityConfig.httpsEverywhereEnabled,
            searchEngine = _uiState.value.securityConfig.searchEngine,
        )
        if (resolved == ABOUT_START_URL) return
        val cleanTitle = HomeAppShortcutHelper.deriveDisplayTitle(title, resolved)
        viewModelScope.launch {
            libraryRepo.pinHomeApp(cleanTitle, resolved)
            _uiState.update { it.copy(statusBannerMessage = "Pinned \"$cleanTitle\" to Home Apps") }
        }
    }

    fun removePinnedApp(id: Long) {
        viewModelScope.launch {
            libraryRepo.removePinnedApp(id)
            _uiState.update { it.copy(statusBannerMessage = "Removed app from Start Page") }
        }
    }

    fun installLinkToHomeAndMenu(context: Context, rawTitle: String, rawUrl: String) {
        val resolved = TrackerAndUrlEngine.resolveInputToUrl(
            rawInput = rawUrl,
            mode = _uiState.value.securityConfig.browserMode,
            httpsEverywhere = _uiState.value.securityConfig.httpsEverywhereEnabled,
            searchEngine = _uiState.value.securityConfig.searchEngine,
        )
        if (resolved == ABOUT_START_URL) return
        val cleanTitle = HomeAppShortcutHelper.deriveDisplayTitle(rawTitle, resolved)
        val isOnion = TrackerAndUrlEngine.isOnionUrl(resolved)
        val allowNetworkLogoFetch = !isOnion && _uiState.value.securityConfig.browserMode == BrowserMode.SURFACE
        viewModelScope.launch {
            libraryRepo.pinHomeApp(cleanTitle, resolved)
            val fetchedLogo = WebsiteLogoCache.getOrFetchBitmap(
                context = context,
                url = resolved,
                allowNetworkFetch = allowNetworkLogoFetch,
            )
            val (_, msg) = HomeAppShortcutHelper.pinWebsiteToHomeScreen(
                context = context,
                title = cleanTitle,
                url = resolved,
                isOnion = isOnion,
                fetchedLogoBitmap = fetchedLogo,
            )
            _uiState.update { it.copy(statusBannerMessage = msg) }
        }
    }

    fun showLinkActionSheet(url: String, title: String = "", fromExternalShare: Boolean = false) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return
        }
        _uiState.update {
            it.copy(
                linkMenuTarget = LinkMenuTarget(
                    url = trimmed,
                    title = title.trim(),
                    isSharedFromExternalApp = fromExternalShare,
                ),
            )
        }
    }

    fun dismissLinkActionSheet() {
        _uiState.update { it.copy(linkMenuTarget = null) }
    }

    fun toggleBookmarkCurrentPage() {
        val tab = _uiState.value.activeTab
        if (tab.isStartPage) return
        viewModelScope.launch {
            if (isCurrentPageBookmarked.value) {
                libraryRepo.removeBookmarkByUrl(tab.url)
                _uiState.update { it.copy(statusBannerMessage = "Removed from bookmarks") }
            } else {
                libraryRepo.addBookmark(tab.title, tab.url)
                _uiState.update { it.copy(statusBannerMessage = "Bookmarked locally") }
            }
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { libraryRepo.removeBookmarkById(id) }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { libraryRepo.deleteHistoryItem(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { libraryRepo.clearAllHistory() }
    }

    fun confirmPendingDownload() {
        val pending = _uiState.value.pendingDownload ?: return
        _uiState.update { it.copy(pendingDownload = null) }
        val app = getApplication<Application>()
        val safeName = DownloadFileHelper.resolveDownloadFileName(
            rawGuessedName = pending.fileName,
            url = pending.url,
            contentDisposition = pending.contentDisposition,
            mimeType = pending.mimeType,
        )
        val safeMime = pending.mimeType.substringBefore(';').trim().ifBlank { "application/octet-stream" }

        viewModelScope.launch {
            // 1) Handle blob: URLs via WebView JS bridge (DownloadManager rejects blob: URIs)
            if (pending.url.startsWith("blob:", ignoreCase = true)) {
                val recordId = libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = safeName,
                        url = pending.url,
                        mimeType = safeMime,
                        status = "DOWNLOADING",
                        systemDownloadId = -1L,
                        isOnionSource = pending.isOnionSource,
                        sizeBytes = pending.contentLength.coerceAtLeast(0L),
                    ),
                )
                val tabId = pending.sourceTabId.ifBlank { _uiState.value.activeTabId }
                webViewPool.fetchBlobDownload(
                    tabId = tabId,
                    blobUrl = pending.url,
                    fileName = safeName,
                    mimeType = safeMime,
                ) { saved ->
                    viewModelScope.launch {
                        if (saved.success) {
                            libraryRepo.updateDownloadDetails(
                                id = recordId,
                                fileName = saved.savedFileName,
                                url = saved.localUri.ifBlank { pending.url },
                                status = "COMPLETED",
                                systemDownloadId = -1L,
                                sizeBytes = saved.sizeBytes,
                            )
                            _uiState.update {
                                it.copy(
                                    downloadFailureReasons = it.downloadFailureReasons - recordId,
                                    statusBannerMessage = "Download completed: ${saved.savedFileName}",
                                )
                            }
                        } else {
                            val err = saved.errorMessage ?: "Could not save blob download"
                            libraryRepo.updateDownloadStatus(recordId, "FAILED")
                            _uiState.update {
                                it.copy(
                                    downloadFailureReasons = it.downloadFailureReasons + (recordId to err),
                                    statusBannerMessage = "Download failed: $err",
                                )
                            }
                        }
                    }
                }
                _uiState.update { it.copy(statusBannerMessage = "Saving $safeName...") }
                return@launch
            }

            // 2) Handle data: URIs directly in Kotlin (DownloadManager rejects data: URIs)
            if (pending.url.startsWith("data:", ignoreCase = true)) {
                val saved = withContext(Dispatchers.IO) {
                    val decoded = DownloadFileHelper.decodeDataUri(pending.url)
                    if (decoded == null) {
                        com.example.browser.SavedDownloadResult(
                            success = false,
                            savedFileName = safeName,
                            errorMessage = "Invalid data URI payload",
                        )
                    } else {
                        val actualMime = decoded.mimeType.ifBlank { safeMime }
                        val resolvedName = DownloadFileHelper.resolveDownloadFileName(
                            rawGuessedName = safeName,
                            url = "",
                            contentDisposition = null,
                            mimeType = actualMime,
                        )
                        decoded.bytes.inputStream().use { stream ->
                            DownloadFileHelper.saveStreamToDownloads(app, resolvedName, actualMime, stream)
                        }
                    }
                }
                val recordId = libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = saved.savedFileName,
                        url = saved.localUri.ifBlank { pending.url },
                        mimeType = safeMime,
                        status = if (saved.success) "COMPLETED" else "FAILED",
                        systemDownloadId = -1L,
                        isOnionSource = pending.isOnionSource,
                        sizeBytes = saved.sizeBytes,
                    ),
                )
                _uiState.update {
                    it.copy(
                        downloadFailureReasons = if (saved.success) {
                            it.downloadFailureReasons - recordId
                        } else {
                            it.downloadFailureReasons + (recordId to (saved.errorMessage ?: "Data download failed"))
                        },
                        statusBannerMessage = if (saved.success) {
                            "Download completed: ${saved.savedFileName}"
                        } else {
                            "Download failed: ${saved.errorMessage ?: safeName}"
                        },
                    )
                }
                return@launch
            }

            // 3) Tor / .onion downloads route directly through Tor SOCKS5 proxy into MediaStore Downloads
            if (pending.isOnionSource) {
                val recordId = libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = safeName,
                        url = pending.url,
                        mimeType = safeMime,
                        status = "DOWNLOADING",
                        systemDownloadId = -1L,
                        isOnionSource = true,
                        sizeBytes = pending.contentLength.coerceAtLeast(0L),
                    ),
                )
                _uiState.update { it.copy(statusBannerMessage = "Downloading via Tor: $safeName") }
                executeDirectDownloadForRecord(
                    recordId = recordId,
                    url = pending.url,
                    fileName = safeName,
                    mimeType = safeMime,
                    userAgent = pending.userAgent,
                    refererUrl = pending.refererUrl,
                    useTorProxy = true,
                )
                return@launch
            }

            // 4) Standard Surface http(s) -> DownloadManager with Cookie + Referer + direct fallback
            val cookieHeader = runCatching { CookieManager.getInstance().getCookie(pending.url) }.getOrNull()
            val systemId = runCatching {
                val request = DownloadManager.Request(Uri.parse(pending.url)).apply {
                    setMimeType(safeMime)
                    if (pending.userAgent.isNotBlank()) {
                        addRequestHeader("User-Agent", pending.userAgent)
                    }
                    if (!cookieHeader.isNullOrBlank()) {
                        addRequestHeader("Cookie", cookieHeader)
                    }
                    if (pending.refererUrl.isNotBlank()) {
                        addRequestHeader("Referer", pending.refererUrl)
                    }
                    setTitle(safeName)
                    setDescription("OnionShield Download")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                }
                val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
            }.getOrDefault(-1L)

            if (systemId >= 0L) {
                libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = safeName,
                        url = pending.url,
                        mimeType = safeMime,
                        status = "DOWNLOADING",
                        systemDownloadId = systemId,
                        isOnionSource = false,
                        sizeBytes = pending.contentLength.coerceAtLeast(0L),
                    ),
                )
                _uiState.update { it.copy(statusBannerMessage = "Download queued: $safeName") }
            } else {
                val recordId = libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = safeName,
                        url = pending.url,
                        mimeType = safeMime,
                        status = "DOWNLOADING",
                        systemDownloadId = -1L,
                        isOnionSource = false,
                        sizeBytes = pending.contentLength.coerceAtLeast(0L),
                    ),
                )
                _uiState.update { it.copy(statusBannerMessage = "Downloading $safeName...") }
                executeDirectDownloadForRecord(
                    recordId = recordId,
                    url = pending.url,
                    fileName = safeName,
                    mimeType = safeMime,
                    userAgent = pending.userAgent,
                    refererUrl = pending.refererUrl,
                    useTorProxy = false,
                )
            }
        }
    }

    private suspend fun executeDirectDownloadForRecord(
        recordId: Long,
        url: String,
        fileName: String,
        mimeType: String,
        userAgent: String,
        refererUrl: String,
        useTorProxy: Boolean,
    ) {
        val app = getApplication<Application>()
        val cfg = _uiState.value.securityConfig
        val cookieHeader = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        val result = withContext(Dispatchers.IO) {
            DownloadFileHelper.downloadHttpDirectToDownloads(
                context = app,
                url = url,
                preferredFileName = fileName,
                mimeType = mimeType,
                userAgent = userAgent,
                cookieHeader = cookieHeader,
                refererUrl = refererUrl,
                useTorProxy = useTorProxy,
                torHost = cfg.torProxyHost,
                torPort = cfg.torProxyPort,
            )
        }
        if (result.success) {
            libraryRepo.updateDownloadDetails(
                id = recordId,
                fileName = result.savedFileName,
                url = result.localUri.ifBlank { url },
                status = "COMPLETED",
                systemDownloadId = -1L,
                sizeBytes = result.sizeBytes,
            )
            _uiState.update {
                it.copy(
                    downloadFailureReasons = it.downloadFailureReasons - recordId,
                    statusBannerMessage = "Download completed: ${result.savedFileName}",
                )
            }
        } else {
            val err = result.errorMessage ?: "Direct download failed"
            libraryRepo.updateDownloadDetails(
                id = recordId,
                fileName = result.savedFileName,
                url = url,
                status = "FAILED",
                systemDownloadId = -1L,
                sizeBytes = 0L,
            )
            _uiState.update {
                it.copy(
                    downloadFailureReasons = it.downloadFailureReasons + (recordId to err),
                    statusBannerMessage = "Download failed: $err",
                )
            }
        }
    }

    fun cancelPendingDownload() {
        val pending = _uiState.value.pendingDownload ?: return
        _uiState.update { it.copy(pendingDownload = null) }
        val safeName = DownloadFileHelper.resolveDownloadFileName(
            rawGuessedName = pending.fileName,
            url = pending.url,
            contentDisposition = pending.contentDisposition,
            mimeType = pending.mimeType,
        )
        viewModelScope.launch {
            libraryRepo.recordDownload(
                DownloadEntity(
                    fileName = safeName,
                    url = pending.url,
                    mimeType = pending.mimeType,
                    status = "CANCELLED",
                    isOnionSource = pending.isOnionSource,
                    sizeBytes = pending.contentLength.coerceAtLeast(0L),
                ),
            )
        }
    }

    fun requestDirectDownload(rawUrl: String) {
        val resolved = TrackerAndUrlEngine.resolveInputToUrl(
            rawInput = rawUrl,
            mode = _uiState.value.securityConfig.browserMode,
            httpsEverywhere = _uiState.value.securityConfig.httpsEverywhereEnabled,
            searchEngine = _uiState.value.securityConfig.searchEngine,
        )
        if (resolved == ABOUT_START_URL) return
        val isApk = TrackerAndUrlEngine.isApkAsset(resolved, null, null)
        val guessedMime = if (isApk) "application/vnd.android.package-archive" else "application/octet-stream"
        val guessedName = DownloadFileHelper.resolveDownloadFileName(
            rawGuessedName = URLUtil.guessFileName(resolved, null, guessedMime),
            url = resolved,
            contentDisposition = null,
            mimeType = guessedMime,
        )
        _uiState.update {
            it.copy(
                pendingDownload = PendingDownloadRequest(
                    url = resolved,
                    userAgent = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36",
                    contentDisposition = "",
                    mimeType = guessedMime,
                    contentLength = -1L,
                    fileName = guessedName,
                    isOnionSource = TrackerAndUrlEngine.isOnionUrl(resolved) ||
                        _uiState.value.securityConfig.browserMode == BrowserMode.TOR_ONION,
                    sourceTabId = it.activeTabId,
                    refererUrl = it.activeTab.url,
                ),
            )
        }
    }

    fun refreshDownloadStatuses() {
        val app = getApplication<Application>()
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val list = downloads.value
        if (list.isEmpty()) return
        viewModelScope.launch {
            list.filter { it.systemDownloadId >= 0L && it.status != "CANCELLED" }.forEach { entry ->
                val cursor = runCatching {
                    dm.query(DownloadManager.Query().setFilterById(entry.systemDownloadId))
                }.getOrNull()
                if (cursor == null) return@forEach
                cursor.use { c ->
                    if (!c.moveToFirst()) {
                        if (entry.status == "DOWNLOADING") {
                            libraryRepo.updateDownloadStatus(entry.id, "FAILED")
                            _uiState.update {
                                it.copy(
                                    downloadFailureReasons = it.downloadFailureReasons +
                                        (entry.id to "Download was cancelled or removed by Android."),
                                )
                            }
                        }
                        return@use
                    }
                    val statusCol = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val totalSizeCol = c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val reasonCol = c.getColumnIndex(DownloadManager.COLUMN_REASON)
                    if (statusCol >= 0) {
                        val dmStatus = c.getInt(statusCol)
                        val dmSize = if (totalSizeCol >= 0) c.getLong(totalSizeCol).coerceAtLeast(entry.sizeBytes) else entry.sizeBytes
                        val mapped = when (dmStatus) {
                            DownloadManager.STATUS_SUCCESSFUL -> "COMPLETED"
                            DownloadManager.STATUS_FAILED -> "FAILED"
                            else -> "DOWNLOADING"
                        }
                        if (mapped == "FAILED" &&
                            (entry.url.startsWith("http://", ignoreCase = true) || entry.url.startsWith("https://", ignoreCase = true)) &&
                            autoFallbackAttemptedIds.add(entry.id)
                        ) {
                            libraryRepo.updateDownloadStatus(entry.id, "DOWNLOADING")
                            executeDirectDownloadForRecord(
                                recordId = entry.id,
                                url = entry.url,
                                fileName = entry.fileName,
                                mimeType = entry.mimeType,
                                userAgent = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36",
                                refererUrl = "",
                                useTorProxy = entry.isOnionSource,
                            )
                            return@use
                        }
                        if (mapped == "FAILED" && reasonCol >= 0) {
                            val reasonText = describeDownloadManagerReason(c.getInt(reasonCol))
                            _uiState.update {
                                it.copy(downloadFailureReasons = it.downloadFailureReasons + (entry.id to reasonText))
                            }
                        } else if (mapped == "COMPLETED") {
                            _uiState.update {
                                it.copy(downloadFailureReasons = it.downloadFailureReasons - entry.id)
                            }
                        }
                        if (mapped != entry.status || dmSize != entry.sizeBytes) {
                            libraryRepo.updateDownloadDetails(
                                id = entry.id,
                                fileName = entry.fileName,
                                url = entry.url,
                                status = mapped,
                                systemDownloadId = entry.systemDownloadId,
                                sizeBytes = dmSize,
                            )
                        }
                    }
                }
            }
        }
    }

    fun retryDownload(download: DownloadEntity) {
        _uiState.update {
            it.copy(downloadFailureReasons = it.downloadFailureReasons - download.id)
        }
        viewModelScope.launch {
            if (download.url.startsWith("http://", ignoreCase = true) ||
                download.url.startsWith("https://", ignoreCase = true)
            ) {
                val cleanName = DownloadFileHelper.resolveDownloadFileName(
                    rawGuessedName = download.fileName,
                    url = download.url,
                    contentDisposition = null,
                    mimeType = download.mimeType,
                )
                libraryRepo.updateDownloadDetails(
                    id = download.id,
                    fileName = cleanName,
                    url = download.url,
                    status = "DOWNLOADING",
                    systemDownloadId = -1L,
                    sizeBytes = 0L,
                )
                _uiState.update { it.copy(statusBannerMessage = "Retrying $cleanName...") }
                executeDirectDownloadForRecord(
                    recordId = download.id,
                    url = download.url,
                    fileName = cleanName,
                    mimeType = download.mimeType,
                    userAgent = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36",
                    refererUrl = "",
                    useTorProxy = download.isOnionSource ||
                        _uiState.value.securityConfig.browserMode == BrowserMode.TOR_ONION,
                )
            } else if (download.url.startsWith("data:", ignoreCase = true)) {
                val app = getApplication<Application>()
                val saved = withContext(Dispatchers.IO) {
                    val decoded = DownloadFileHelper.decodeDataUri(download.url)
                    if (decoded == null) {
                        com.example.browser.SavedDownloadResult(false, download.fileName, errorMessage = "Invalid data URI")
                    } else {
                        decoded.bytes.inputStream().use { stream ->
                            DownloadFileHelper.saveStreamToDownloads(app, download.fileName, decoded.mimeType, stream)
                        }
                    }
                }
                libraryRepo.updateDownloadDetails(
                    id = download.id,
                    fileName = saved.savedFileName,
                    url = saved.localUri.ifBlank { download.url },
                    status = if (saved.success) "COMPLETED" else "FAILED",
                    systemDownloadId = -1L,
                    sizeBytes = saved.sizeBytes,
                )
            } else {
                _uiState.update {
                    it.copy(
                        downloadFailureReasons = it.downloadFailureReasons + (
                            download.id to "Temporary browser blob link expired. Re-open the site in a tab to export again."
                        ),
                        statusBannerMessage = "Temporary blob link expired — open the source website to re-download.",
                    )
                }
            }
        }
    }

    private fun describeDownloadManagerReason(reasonCode: Int): String {
        return when (reasonCode) {
            DownloadManager.ERROR_CANNOT_RESUME -> "Server does not support resuming this download."
            DownloadManager.ERROR_DEVICE_NOT_FOUND -> "External Downloads storage is unavailable."
            DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "A file with the same name already exists in Downloads."
            DownloadManager.ERROR_FILE_ERROR -> "Could not write file to Downloads storage."
            DownloadManager.ERROR_HTTP_DATA_ERROR -> "Network connection dropped during download."
            DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough free storage space on device."
            DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Server redirected too many times."
            DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Server blocked or returned an HTTP error."
            in 400..599 -> "Server returned HTTP $reasonCode."
            else -> "Download did not complete (code $reasonCode)."
        }
    }

    fun openOrInstallDownloadedFile(download: DownloadEntity) {
        val app = getApplication<Application>()
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val isApk = TrackerAndUrlEngine.isApkAsset(download.url, download.fileName, download.mimeType)
        val resolvedMime = if (isApk) {
            "application/vnd.android.package-archive"
        } else {
            download.mimeType.ifBlank { "*/*" }
        }

        val targetUri: Uri? = when {
            download.url.startsWith("content://", ignoreCase = true) -> Uri.parse(download.url)
            download.systemDownloadId >= 0L -> runCatching { dm.getUriForDownloadedFile(download.systemDownloadId) }.getOrNull()
            else -> null
        }

        val opened = if (targetUri != null) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(targetUri, resolvedMime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                app.startActivity(intent)
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!opened) {
            openSystemDownloadsFolder()
            _uiState.update {
                it.copy(
                    statusBannerMessage = if (isApk) {
                        "Opening Android Downloads — tap ${download.fileName} to install APK."
                    } else {
                        "Opening Android Downloads folder."
                    },
                )
            }
        }
    }

    fun openSystemDownloadsFolder() {
        val app = getApplication<Application>()
        runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure {
            _uiState.update {
                it.copy(statusBannerMessage = "Check your device's Files / Downloads app to install downloaded APKs.")
            }
        }
    }

    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch { libraryRepo.deleteDownload(id) }
        _uiState.update { it.copy(downloadFailureReasons = it.downloadFailureReasons - id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { libraryRepo.clearDownloads() }
        _uiState.update { it.copy(downloadFailureReasons = emptyMap()) }
    }

    // Security preference mutations
    fun setNoScript(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setNoScript(enabled)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
    }

    fun removeTrustedJsHost(host: String) = viewModelScope.launch {
        prefsRepo.removeTrustedJsHost(host)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
        _uiState.update { it.copy(statusBannerMessage = "Removed JavaScript exception for $host") }
    }

    fun applyPrivacyPreset(maximumPrivacy: Boolean) = viewModelScope.launch {
        prefsRepo.applyPrivacyDefaults(maximumPrivacy)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
        _uiState.update {
            it.copy(
                statusBannerMessage = if (maximumPrivacy) {
                    "Maximum Privacy active: JavaScript blocked, WebRTC & HTTPS-Only locked ON."
                } else {
                    "Recommended privacy defaults restored."
                },
            )
        }
    }

    fun applyServerPrivacyOverrides(serverConfig: com.example.data.repository.AdminServerConfig) = viewModelScope.launch {
        if (serverConfig.emergencyLockdown) {
            prefsRepo.applyPrivacyDefaults(maximumPrivacy = true)
            prefsRepo.setTrackerBlocker(true)
            prefsRepo.setCosmeticAdBlock(true)
        } else if (serverConfig.forceAdBlockSync) {
            prefsRepo.setTrackerBlocker(true)
            prefsRepo.setCosmeticAdBlock(true)
        }
        if (serverConfig.strictTorRequired) {
            prefsRepo.setBrowserMode(BrowserMode.TOR_ONION)
        }
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
        val activeOverrides = buildList {
            if (serverConfig.emergencyLockdown) add("Emergency Lockdown")
            if (serverConfig.strictTorRequired) add("Strict Tor Routing")
            if (serverConfig.forceAdBlockSync) add("Global Ad-Block Sync")
        }
        val summary = if (activeOverrides.isEmpty()) {
            "No strict server overrides currently active."
        } else {
            "Applied server overrides: ${activeOverrides.joinToString(", ")}"
        }
        _uiState.update { it.copy(statusBannerMessage = summary) }
    }

    fun setFingerprintRandomization(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setFingerprintRandomization(enabled)
    }

    fun setHttpsEverywhere(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setHttpsEverywhere(enabled)
    }

    fun setWebRtcLeakProtection(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setWebRtcLeakProtection(enabled)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
    }

    fun setTrackerBlocker(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setTrackerBlocker(enabled)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Ad & Tracker Blocker enabled."
                } else {
                    "Ad & Tracker Blocker paused."
                },
            )
        }
    }

    fun setPopupBlocker(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setPopupBlocker(enabled)
    }

    fun setCosmeticAdBlock(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setCosmeticAdBlock(enabled)
        _uiState.value.activeTab.let { tab ->
            if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
        }
    }

    fun toggleAdBlockWhitelistCurrentSite() = viewModelScope.launch {
        val tab = _uiState.value.activeTab
        if (tab.isStartPage) return@launch
        val host = TrackerAndUrlEngine.normalizeHost(tab.url) ?: return@launch
        val currentlyWhitelisted = _uiState.value.securityConfig.adBlockWhitelistHosts.contains(host)
        prefsRepo.toggleAdBlockWhitelistHost(host)
        _uiState.update {
            it.copy(
                statusBannerMessage = if (currentlyWhitelisted) {
                    "Ad Blocker re-enabled on $host"
                } else {
                    "Ad Blocker paused on $host"
                },
            )
        }
        webViewPool.getWebView(tab.id)?.reload()
    }

    fun toggleAdBlockWhitelistHost(host: String) = viewModelScope.launch {
        prefsRepo.toggleAdBlockWhitelistHost(host)
    }

    fun addCustomBlockedDomain(domain: String) = viewModelScope.launch {
        val clean = domain.trim().lowercase()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore(':')
            .removePrefix("www.")
        if (clean.isBlank() || !clean.contains('.')) {
            _uiState.update { it.copy(statusBannerMessage = "Enter a valid domain like ads.example.com") }
            return@launch
        }
        prefsRepo.addCustomBlockedDomain(clean)
        _uiState.update { it.copy(statusBannerMessage = "Added $clean to Ad Blocklist") }
    }

    fun removeCustomBlockedDomain(domain: String) = viewModelScope.launch {
        prefsRepo.removeCustomBlockedDomain(domain)
    }

    fun setBlockThirdPartyCookies(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setBlockThirdPartyCookies(enabled)
    }

    fun setSaveSurfaceHistory(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setSaveSurfaceHistory(enabled)
    }

    fun updateTorProxyConfig(host: String, port: Int, protocol: ProxyProtocol) = viewModelScope.launch {
        prefsRepo.updateTorProxy(host, port, protocol)
    }

    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch {
        prefsRepo.setSearchEngine(engine)
    }

    fun setForceDarkTheme(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setForceDarkTheme(enabled)
    }

    fun setCircuitPrivacyLevel(level: CircuitPrivacyLevel) = viewModelScope.launch {
        prefsRepo.setCircuitPrivacyLevel(level)
        if (level == CircuitPrivacyLevel.STRICT) {
            _uiState.value.activeTab.let { tab ->
                if (!tab.isStartPage) webViewPool.getWebView(tab.id)?.reload()
            }
            _uiState.update {
                it.copy(statusBannerMessage = "Strict Privacy Level: No-Script, WebRTC, HTTPS & 5s circuit checks locked ON.")
            }
        }
    }

    fun acceptDisclaimer() = viewModelScope.launch {
        val shouldShowOnboarding = !_uiState.value.securityConfig.torVpnOnboardingCompleted
        prefsRepo.acceptDisclaimer()
        _uiState.update { it.copy(showDisclaimerDialog = false) }
        if (shouldShowOnboarding) {
            openTorVpnOnboarding(pendingOnionUrl = null, autoStart = false)
        }
    }

    fun openDisclaimer() {
        _uiState.update { it.copy(showDisclaimerDialog = true) }
    }

    fun updateSessionGuardConfig(
        enabled: Boolean,
        timeLimitMinutes: Int,
        budgetLimit: Double,
        currencyLabel: String,
    ) = viewModelScope.launch {
        prefsRepo.updateSessionGuardConfig(
            enabled = enabled,
            timeLimitMinutes = timeLimitMinutes,
            budgetLimit = budgetLimit,
            currencyLabel = currencyLabel,
        )
        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Session Guard active (${timeLimitMinutes}m • $budgetLimit $currencyLabel limit)."
                } else {
                    "Session Guard paused."
                },
            )
        }
    }

    fun resetSessionGuardTimer() {
        LiveSessionRuntime.resetTimer()
        _uiState.update { it.copy(statusBannerMessage = "Session timer reset to 0 min.") }
    }

    fun logCompletedRound(
        siteHost: String,
        betAmount: Double,
        crashMultiplier: Double,
        cashoutMultiplier: Double?,
        note: String,
    ) = viewModelScope.launch {
        val cleanBet = betAmount.coerceAtLeast(0.0)
        val cleanCrash = crashMultiplier.coerceAtLeast(1.0)
        val validCashout = cashoutMultiplier?.takeIf { it >= 1.0 && it <= cleanCrash }
        val payout = if (validCashout != null) cleanBet * validCashout else 0.0
        val netProfit = payout - cleanBet
        val cleanHost = siteHost.trim().ifBlank {
            TrackerAndUrlEngine.normalizeHost(_uiState.value.activeTab.url) ?: "manual"
        }

        libraryRepo.insertSessionRoundLog(
            SessionRoundLogEntity(
                siteHost = cleanHost,
                betAmount = cleanBet,
                crashMultiplier = cleanCrash,
                cashoutMultiplier = validCashout,
                netProfit = netProfit,
                note = note.trim(),
            ),
        )
    }

    fun deleteSessionRoundLog(id: Long) = viewModelScope.launch {
        val target = sessionRoundLogs.value.firstOrNull { it.id == id }
        libraryRepo.deleteSessionRoundLog(id)
        if (target != null) {
            sessionMonitorSyncService?.deleteRemoteRoundForLocal(target)
        }
    }

    fun clearSessionRoundLogs() = viewModelScope.launch {
        libraryRepo.clearSessionRoundLogs()
    }

    fun setLiveCloudMonitorSync(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setLiveCloudMonitorSync(enabled)
        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Live Remote Monitor Sync enabled (requires Google Sign-In in Cloud Sync)."
                } else {
                    "Live Remote Monitor Sync paused."
                },
            )
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun setBackgroundLiveServiceEnabled(enabled: Boolean) = viewModelScope.launch {
        val app = getApplication<Application>()
        if (enabled) {
            if (!hasNotificationPermission()) {
                prefsRepo.setBackgroundLiveService(false)
                _uiState.update {
                    it.copy(
                        statusBannerMessage = "Notification permission is required to keep the live background service active.",
                    )
                }
                return@launch
            }
            prefsRepo.setBackgroundLiveService(true)
            LiveMonitorForegroundService.start(app)
            _uiState.update {
                it.copy(
                    statusBannerMessage = "Foreground Service active — browser & Tor keep-alive running in background.",
                )
            }
        } else {
            prefsRepo.setBackgroundLiveService(false)
            LiveMonitorForegroundService.stop(app)
            _uiState.update {
                it.copy(statusBannerMessage = "Background live monitor stopped.")
            }
        }
    }

    fun setBackgroundMediaPlayback(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setBackgroundMediaPlayback(enabled)
        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Background YouTube & media playback enabled."
                } else {
                    "Background media keep-alive disabled."
                },
            )
        }
    }

    fun setBatteryPerformanceProfile(profile: BatteryPerformanceProfile) = viewModelScope.launch {
        prefsRepo.setBatteryPerformanceProfile(profile)
        webViewPool.setActiveTab(_uiState.value.activeTabId, profile)
        _uiState.update {
            it.copy(statusBannerMessage = "${profile.label} mode active — ${profile.summary}")
        }
    }

    fun onMemoryTrim(level: Int) {
        val trimMaxKeep = when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> 1
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ->
                _uiState.value.securityConfig.batteryProfile.maxCachedTabs.coerceAtMost(2)
            else -> return
        }
        webViewPool.trimIdleTabs(
            keepTabId = _uiState.value.activeTabId,
            maxKeep = trimMaxKeep,
        )
    }

    fun startLocalAviatorServer(): AviatorServerState {
        val st = LocalAviatorServer.startServer()
        _uiState.update {
            it.copy(statusBannerMessage = "Local Gaming Server ON (${st.endpointUrl})")
        }
        return st
    }

    fun stopLocalAviatorServer() {
        val activeUrl = _uiState.value.activeTab.url
        val wasViewingServer = LocalAviatorServer.isServerUrl(activeUrl)
        LocalAviatorServer.stopServer()
        if (wasViewingServer) {
            openUrlOrSearch(ABOUT_START_URL, _uiState.value.activeTabId)
        }
        _uiState.update {
            it.copy(statusBannerMessage = "Local Gaming Server & Game turned OFF.")
        }
    }

    fun setLocalAviatorGameEnabled(enabled: Boolean) {
        LocalAviatorServer.setGameEnabled(enabled)
        _uiState.update {
            it.copy(
                statusBannerMessage = if (enabled) {
                    "Aviator Game ON — Wave & DC controller active."
                } else {
                    "Aviator Game turned OFF."
                },
            )
        }
    }

    fun placeLocalAviatorBet(amount: Double, autoCashOutX: Float, waveAuto: Boolean) {
        LocalAviatorServer.placeBet(amount, autoCashOutX, waveAuto)
    }

    fun cashOutLocalAviator() {
        LocalAviatorServer.cashOutNow()
    }

    fun updateLocalAviatorConfig(autoCashOutX: Float, waveAuto: Boolean) {
        LocalAviatorServer.updateSettings(autoCashOutX, waveAuto)
    }

    fun resetLocalAviatorBalance() {
        LocalAviatorServer.resetDemoBalance()
    }

    fun openLocalAviatorInBrowserTab() {
        val st = LocalAviatorServer.startServer()
        val currentTab = _uiState.value.activeTab
        if (currentTab.isStartPage || LocalAviatorServer.isServerUrl(currentTab.url)) {
            openUrlOrSearch(st.endpointUrl, currentTab.id)
        } else {
            createNewTab(mode = _uiState.value.securityConfig.browserMode, initialUrl = st.endpointUrl)
        }
    }

    fun onAppBackgrounded() {
        val cfg = _uiState.value.securityConfig
        if (cfg.browserMode == BrowserMode.SURFACE) {
            webViewPool.flushCookies(immediate = true)
        }
        val mediaPlaying = LiveSessionRuntime.isMediaPlaybackActive.value
        val keepAlive = BatteryOptimizationPolicy.shouldKeepBackgroundWebAlive(
            isMediaPlaying = mediaPlaying && cfg.backgroundMediaPlaybackEnabled,
            backgroundLiveServiceEnabled = cfg.backgroundLiveServiceEnabled,
        )
        if (keepAlive) {
            if (!LiveSessionRuntime.isForegroundServiceRunning.value && hasNotificationPermission()) {
                runCatching { LiveMonitorForegroundService.start(getApplication()) }
            }
            webViewPool.onAppBackgrounded(keepMediaAlive = true)
        } else {
            webViewPool.onAppBackgrounded(keepMediaAlive = false)
        }
    }

    fun onAppForegrounded() {
        webViewPool.onAppForegrounded()
        val state = _uiState.value
        val shouldReprobeTor = awaitingExternalTorResume ||
            (state.torVpnOnboarding.isSheetVisible && state.torVpnOnboarding.step != TorOnboardingStep.READY) ||
            (state.securityConfig.browserMode == BrowserMode.TOR_ONION && state.torProxyState is TorProxyState.Unreachable)
        if (shouldReprobeTor) {
            reprobeTorAfterForegroundReturn()
        }
    }

    fun openTorVpnOnboarding(
        pendingOnionUrl: String? = null,
        autoStart: Boolean = false,
    ) {
        val app = getApplication<Application>()
        val installed = TorProxyController.detectInstalledTorProvider(app)
        val vpnNeedsConsent = VpnTunnelRuntime.status.value !is VpnTunnelStatus.Connected &&
            VpnService.prepare(app) != null
        _uiState.update {
            it.copy(
                torVpnOnboarding = TorVpnOnboardingState(
                    isSheetVisible = true,
                    step = TorOnboardingStep.CHECKING,
                    installedProvider = installed,
                    pendingOnionUrl = pendingOnionUrl ?: it.torVpnOnboarding.pendingOnionUrl,
                    vpnNeedsConsent = vpnNeedsConsent,
                    statusDetail = "Checking Encrypted VPN & local Tor ports…",
                ),
            )
        }
        if (autoStart) {
            startAutomaticTorVpnSetup(vpnConsentGrantedNow = false)
        } else {
            refreshTorVpnOnboardingStatus()
        }
    }

    private fun refreshTorVpnOnboardingStatus() {
        torOnboardingJob?.cancel()
        torOnboardingJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val cfg = _uiState.value.securityConfig
            val installed = TorProxyController.detectInstalledTorProvider(app)
            val discovered = TorProxyController.autoDiscoverLocalTorProxy(
                preferredHost = cfg.torProxyHost,
                preferredPort = cfg.torProxyPort,
                preferredProtocol = cfg.torProxyProtocol,
            )
            val vpnNeedsConsent = VpnTunnelRuntime.status.value !is VpnTunnelStatus.Connected &&
                VpnService.prepare(app) != null
            if (discovered != null) {
                completeTorVpnOnboardingWithEndpoint(discovered)
            } else {
                val nextStep = TorOnboardingPolicy.resolveStepAfterDiscovery(
                    discovered = null,
                    installedProvider = installed,
                    silentPollExhausted = true,
                )
                val detail = when (nextStep) {
                    TorOnboardingStep.TOR_APP_NOT_INSTALLED ->
                        "No Tor daemon app installed. Install Orbot for .onion, or enable Encrypted VPN for Surface Web."
                    TorOnboardingStep.AWAITING_TOR_APP_START ->
                        "${installed?.displayName ?: "Tor app"} is installed. Tap Auto-Connect to wake Tor & start VPN."
                    else -> "Ready to configure Tor & Encrypted VPN."
                }
                _uiState.update { state ->
                    state.copy(
                        torVpnOnboarding = state.torVpnOnboarding.copy(
                            step = if (vpnNeedsConsent || VpnTunnelRuntime.status.value is VpnTunnelStatus.Disconnected) {
                                TorOnboardingStep.IDLE
                            } else {
                                nextStep
                            },
                            installedProvider = installed,
                            vpnNeedsConsent = vpnNeedsConsent,
                            statusDetail = detail,
                        ),
                    )
                }
            }
        }
    }

    fun startAutomaticTorVpnSetup(vpnConsentGrantedNow: Boolean = false) {
        torOnboardingJob?.cancel()
        torOnboardingJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val cfg = _uiState.value.securityConfig
            val installed = TorProxyController.detectInstalledTorProvider(app)

            // Step 1: Start Encrypted DoH VPN if consent is already granted (or just granted)
            val currentVpn = VpnTunnelRuntime.status.value
            if (currentVpn !is VpnTunnelStatus.Connected && currentVpn !is VpnTunnelStatus.Connecting) {
                val prepareIntent = runCatching { VpnService.prepare(app) }.getOrNull()
                if (vpnConsentGrantedNow || prepareIntent == null) {
                    _uiState.update { state ->
                        state.copy(
                            torVpnOnboarding = state.torVpnOnboarding.copy(
                                step = TorOnboardingStep.CONNECTING_VPN,
                                installedProvider = installed,
                                vpnNeedsConsent = false,
                                statusDetail = "Starting Encrypted DoH VPN (${cfg.vpnProfile.badge})…",
                            ),
                        )
                    }
                    OnionShieldVpnService.startTunnel(app, cfg.vpnProfile)
                    delay(350)
                }
            }

            // Step 2: Auto-discover any running local Tor socket (9050, 8118, 9150)
            _uiState.update { state ->
                state.copy(
                    torVpnOnboarding = state.torVpnOnboarding.copy(
                        step = TorOnboardingStep.CHECKING,
                        installedProvider = installed,
                        statusDetail = "Probing local Tor ports (9050, 8118, 9150)…",
                    ),
                )
            }
            val immediate = TorProxyController.autoDiscoverLocalTorProxy(
                preferredHost = cfg.torProxyHost,
                preferredPort = cfg.torProxyPort,
                preferredProtocol = cfg.torProxyProtocol,
            )
            if (immediate != null) {
                completeTorVpnOnboardingWithEndpoint(immediate)
                return@launch
            }

            // Step 3: Try silent background Tor daemon start + polling if provider supports it
            if (installed == null) {
                awaitingExternalTorResume = true
                _uiState.update { state ->
                    state.copy(
                        torVpnOnboarding = state.torVpnOnboarding.copy(
                            step = TorOnboardingStep.TOR_APP_NOT_INSTALLED,
                            installedProvider = null,
                            statusDetail = "Orbot / Tor daemon not found. Install Orbot once for .onion sites, or continue with Encrypted VPN.",
                        ),
                    )
                }
                return@launch
            }

            if (installed.supportsSilentStartBroadcast) {
                TorProxyController.sendSilentTorStartBroadcast(app, installed)
                for (attempt in 1..8) {
                    _uiState.update { state ->
                        state.copy(
                            torVpnOnboarding = state.torVpnOnboarding.copy(
                                step = TorOnboardingStep.STARTING_TOR_DAEMON,
                                installedProvider = installed,
                                autoStartAttemptCount = attempt,
                                statusDetail = "Waking ${installed.displayName} in background & checking Tor socket ($attempt/8)…",
                            ),
                        )
                    }
                    delay(900)
                    val polled = TorProxyController.autoDiscoverLocalTorProxy(
                        preferredHost = cfg.torProxyHost,
                        preferredPort = cfg.torProxyPort,
                        preferredProtocol = cfg.torProxyProtocol,
                    )
                    if (polled != null) {
                        completeTorVpnOnboardingWithEndpoint(polled)
                        return@launch
                    }
                }
            }

            // Fallback: prompt user to open installed Tor app once; auto-resume on foreground return
            awaitingExternalTorResume = true
            _uiState.update { state ->
                state.copy(
                    torVpnOnboarding = state.torVpnOnboarding.copy(
                        step = TorOnboardingStep.AWAITING_TOR_APP_START,
                        installedProvider = installed,
                        statusDetail = "Open ${installed.displayName} and tap Start once — OnionShield will auto-connect as soon as you return.",
                    ),
                )
            }
        }
    }

    private fun reprobeTorAfterForegroundReturn() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val cfg = _uiState.value.securityConfig
            val installed = TorProxyController.detectInstalledTorProvider(app)
            val discovered = TorProxyController.autoDiscoverLocalTorProxy(
                preferredHost = cfg.torProxyHost,
                preferredPort = cfg.torProxyPort,
                preferredProtocol = cfg.torProxyProtocol,
            )
            if (discovered != null) {
                completeTorVpnOnboardingWithEndpoint(discovered)
            } else if (_uiState.value.torVpnOnboarding.isSheetVisible) {
                _uiState.update { state ->
                    state.copy(
                        torVpnOnboarding = state.torVpnOnboarding.copy(
                            installedProvider = installed,
                            step = TorOnboardingPolicy.resolveStepAfterDiscovery(
                                discovered = null,
                                installedProvider = installed,
                                silentPollExhausted = true,
                            ),
                        ),
                    )
                }
            }
        }
    }

    private suspend fun completeTorVpnOnboardingWithEndpoint(discovered: DiscoveredTorEndpoint) {
        awaitingExternalTorResume = false
        val cfg = _uiState.value.securityConfig
        if (discovered.changedFromPreferred) {
            prefsRepo.updateTorProxy(discovered.host, discovered.port, discovered.protocol)
        }
        prefsRepo.setBrowserMode(BrowserMode.TOR_ONION)
        prefsRepo.setTorVpnOnboardingCompleted(true)

        val torCfg = cfg.copy(
            browserMode = BrowserMode.TOR_ONION,
            torProxyHost = discovered.host,
            torProxyPort = discovered.port,
            torProxyProtocol = discovered.protocol,
            torVpnOnboardingCompleted = true,
        )
        val proxyState = TorProxyController.applyProxyMode(
            mode = BrowserMode.TOR_ONION,
            host = discovered.host,
            port = discovered.port,
            protocol = discovered.protocol,
        )
        val activeTab = _uiState.value.activeTab
        val profile = PrivacyScripts.profileForSeed(
            seed = activeTab.fingerprintSeed,
            mode = BrowserMode.TOR_ONION,
            isDesktopMode = activeTab.isDesktopMode,
        )
        updateTab(activeTab.id) {
            it.copy(
                mode = BrowserMode.TOR_ONION,
                userAgentLabel = profile.label,
                lastError = null,
            )
        }

        val pendingUrl = _uiState.value.torVpnOnboarding.pendingOnionUrl
        _uiState.update { state ->
            state.copy(
                torProxyState = proxyState,
                torVpnOnboarding = state.torVpnOnboarding.copy(
                    step = TorOnboardingStep.READY,
                    discoveredEndpoint = discovered.endpoint,
                    discoveredLatencyMs = discovered.latencyMs,
                    statusDetail = "Connected to ${discovered.sourceLabel} (${discovered.latencyMs} ms).",
                ),
                statusBannerMessage = "Tor & VPN ready via ${discovered.endpoint} (${discovered.latencyMs} ms).",
            )
        }

        if (!pendingUrl.isNullOrBlank()) {
            _uiState.update { state ->
                state.copy(
                    torVpnOnboarding = state.torVpnOnboarding.copy(
                        isSheetVisible = false,
                        pendingOnionUrl = null,
                    ),
                )
            }
            webViewPool.loadUrlForTab(activeTab.id, activeTab.fingerprintSeed, torCfg, pendingUrl)
        } else {
            reloadWaitingOnionTabIfNeeded()
        }
    }

    private fun reloadWaitingOnionTabIfNeeded() {
        val state = _uiState.value
        val active = state.activeTab
        if (active.lastError != null && (active.isOnionAddress || active.mode == BrowserMode.TOR_ONION)) {
            updateTab(active.id) { it.copy(lastError = null) }
            webViewPool.getWebView(active.id)?.reload() ?: webViewPool.loadUrlForTab(
                active.id,
                active.fingerprintSeed,
                state.securityConfig,
                active.url,
            )
        }
    }

    fun launchInstalledTorAppFromOnboarding() {
        awaitingExternalTorResume = true
        val provider = _uiState.value.torVpnOnboarding.installedProvider
        TorProxyController.openInstalledTorProvider(getApplication(), provider)
    }

    fun installOrbotFromOnboarding() {
        awaitingExternalTorResume = true
        TorProxyController.openInstallOrbotStore(getApplication())
    }

    fun finishOnboardingReady() {
        val pendingUrl = _uiState.value.torVpnOnboarding.pendingOnionUrl
        val activeTab = _uiState.value.activeTab
        val cfg = _uiState.value.securityConfig
        viewModelScope.launch {
            prefsRepo.setTorVpnOnboardingCompleted(true)
        }
        _uiState.update { state ->
            state.copy(
                torVpnOnboarding = state.torVpnOnboarding.copy(
                    isSheetVisible = false,
                    pendingOnionUrl = null,
                ),
            )
        }
        if (!pendingUrl.isNullOrBlank()) {
            openUrlOrSearch(pendingUrl, activeTab.id)
        } else {
            reloadWaitingOnionTabIfNeeded()
        }
    }

    fun continueWithVpnOnlyFromOnboarding() = viewModelScope.launch {
        torOnboardingJob?.cancel()
        awaitingExternalTorResume = false
        prefsRepo.setTorVpnOnboardingCompleted(true)
        prefsRepo.setBrowserMode(BrowserMode.SURFACE)
        val activeTab = _uiState.value.activeTab
        updateTab(activeTab.id) {
            it.copy(
                mode = BrowserMode.SURFACE,
                lastError = null,
            )
        }
        _uiState.update { state ->
            state.copy(
                torVpnOnboarding = state.torVpnOnboarding.copy(
                    isSheetVisible = false,
                    pendingOnionUrl = null,
                ),
                statusBannerMessage = "Surface Mode & Encrypted VPN active.",
            )
        }
    }

    fun dismissTorVpnOnboarding(markCompleted: Boolean = true) {
        torOnboardingJob?.cancel()
        awaitingExternalTorResume = false
        if (markCompleted) {
            viewModelScope.launch { prefsRepo.setTorVpnOnboardingCompleted(true) }
        }
        _uiState.update { state ->
            state.copy(
                torVpnOnboarding = state.torVpnOnboarding.copy(
                    isSheetVisible = false,
                    pendingOnionUrl = null,
                ),
            )
        }
    }

    fun setAutoConnectVpnInTorMode(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAutoConnectVpnInTorMode(enabled)
    }

    fun setAutoDiscoverTorPort(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAutoDiscoverTorPort(enabled)
    }

    fun unlockApp() {
        _uiState.update { it.copy(isAppLocked = false) }
    }

    fun lockAppNow() {
        lockVault()
        _uiState.update { it.copy(isAppLocked = true) }
    }

    fun lockAppIfEnabled() {
        if (AppLockPolicy.shouldLockOnBackground(_uiState.value.securityConfig.biometricAppLockEnabled)) {
            lockVault()
            _uiState.update { it.copy(isAppLocked = true) }
        }
    }

    fun setBiometricAppLockEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setBiometricAppLockEnabled(enabled)
        _uiState.update {
            it.copy(
                isAppLocked = AppLockPolicy.resolveAfterToggle(it.isAppLocked, enabled),
                statusBannerMessage = if (enabled) {
                    "Biometric App Lock enabled — required when opening or returning to OnionShield."
                } else {
                    "Biometric App Lock disabled."
                },
            )
        }
    }

    fun selectVpnProfile(profile: VpnServerProfile) = viewModelScope.launch {
        prefsRepo.setVpnProfile(profile)
        if (VpnTunnelRuntime.status.value is VpnTunnelStatus.Connected ||
            VpnTunnelRuntime.status.value is VpnTunnelStatus.Connecting
        ) {
            OnionShieldVpnService.startTunnel(getApplication(), profile)
        }
        _uiState.update {
            it.copy(statusBannerMessage = "VPN profile set to ${profile.displayName} (${profile.badge}).")
        }
    }

    fun startVpnTunnelAfterConsent(profile: VpnServerProfile = _uiState.value.securityConfig.vpnProfile) {
        OnionShieldVpnService.startTunnel(getApplication(), profile)
        _uiState.update {
            it.copy(statusBannerMessage = "Encrypted VPN connected via ${profile.displayName}.")
        }
    }

    fun stopVpnTunnel() {
        OnionShieldVpnService.stopTunnel(getApplication())
        _uiState.update {
            it.copy(statusBannerMessage = "VPN tunnel disconnected.")
        }
    }

    fun setAiAssistantEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAiAssistantEnabled(enabled)
        if (!enabled) {
            tradeAutoPilotJob?.cancel()
            tradeAutoPilotJob = null
            pendingOutcomeJob?.cancel()
            pendingOutcomeJob = null
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        isPanelExpanded = false,
                        isAutoPilotRunning = false,
                        isAnalyzing = false,
                        isCapturingScreen = false,
                        pendingVerification = null,
                        isVerifyingOutcome = false,
                        lastTapNormX = null,
                        lastTapNormY = null,
                    ),
                    statusBannerMessage = "AI turned OFF",
                )
            }
        } else {
            _uiState.update { it.copy(statusBannerMessage = "AI turned ON") }
        }
    }

    // AI Screen Trade Pilot
    fun toggleTradePilotPanel() {
        val next = !_uiState.value.tradePilot.isPanelExpanded
        if (next && !_uiState.value.securityConfig.aiAssistantEnabled) {
            viewModelScope.launch { prefsRepo.setAiAssistantEnabled(true) }
        }
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    isPanelExpanded = next,
                    lastError = if (next) null else state.tradePilot.lastError,
                ),
            )
        }
    }

    fun closeTradePilotPanel() {
        _uiState.update { state ->
            state.copy(tradePilot = state.tradePilot.copy(isPanelExpanded = false))
        }
    }

    fun setTradeLocalVisionMode(localOnly: Boolean) {
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    useLocalVisionOnly = localOnly,
                    autoSwitchedToLocalDueToBilling = if (!localOnly) false else state.tradePilot.autoSwitchedToLocalDueToBilling,
                    lastError = null,
                    needsAiKeySetup = if (localOnly) false else state.tradePilot.needsAiKeySetup,
                ),
                statusBannerMessage = if (localOnly) {
                    "Trade Pilot: On-Device Vision active (no cloud billing)"
                } else {
                    "Trade Pilot: Cloud Gemini AI selected"
                },
            )
        }
    }

    fun switchTradeToOnDeviceAndRetry() {
        setTradeLocalVisionMode(true)
        analyzeScreenForTrade(lastTradeExecuteRequested)
    }

    fun onAiConnectionUpdated() {
        val stateBefore = _uiState.value
        val hadTradeIssue = stateBefore.tradePilot.needsAiKeySetup ||
            stateBefore.tradePilot.autoSwitchedToLocalDueToBilling ||
            !stateBefore.tradePilot.lastError.isNullOrBlank()
        val pendingAgentGoal = if (stateBefore.autoAgent.needsAiKeySetup) {
            stateBefore.autoAgent.currentGoal.trim()
        } else {
            ""
        }
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    useLocalVisionOnly = false,
                    autoSwitchedToLocalDueToBilling = false,
                    lastError = null,
                    needsAiKeySetup = false,
                ),
                autoAgent = state.autoAgent.copy(
                    lastError = null,
                    needsAiKeySetup = false,
                ),
                statusBannerMessage = "AI connection configuration updated.",
            )
        }
        if (hadTradeIssue && stateBefore.tradePilot.isPanelExpanded && !stateBefore.activeTab.isStartPage) {
            analyzeScreenForTrade(lastTradeExecuteRequested)
        } else if (pendingAgentGoal.isNotEmpty()) {
            startAutonomousTask(pendingAgentGoal)
        }
    }

    fun setTradeMinConfidence(percent: Int) {
        val clamped = percent.coerceIn(50, 95)
        val currentProfile = _uiState.value.tradePilot.learningProfile
        val updatedProfile = currentProfile.copy(adaptedMinConfidence = clamped)
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    minConfidencePercent = clamped,
                    learningProfile = updatedProfile,
                ),
            )
        }
        viewModelScope.launch {
            prefsRepo.saveTradeLearningProfile(updatedProfile)
        }
    }

    fun setTradeCooldownSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(5, 60)
        val currentProfile = _uiState.value.tradePilot.learningProfile
        val updatedProfile = currentProfile.copy(adaptedCooldownSec = clamped)
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    cooldownSeconds = clamped,
                    learningProfile = updatedProfile,
                ),
            )
        }
        viewModelScope.launch {
            prefsRepo.saveTradeLearningProfile(updatedProfile)
        }
    }

    fun toggleTradeSelfAdapt(enabled: Boolean) {
        val updated = _uiState.value.tradePilot.learningProfile.copy(selfAdaptEnabled = enabled)
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(learningProfile = updated),
                statusBannerMessage = if (enabled) {
                    "AI Self-Learning Adaptation ON"
                } else {
                    "AI Self-Learning Adaptation OFF (Tracking still active)"
                },
            )
        }
        viewModelScope.launch {
            prefsRepo.saveTradeLearningProfile(updated)
        }
    }

    fun resetTradeLearning() {
        pendingOutcomeJob?.cancel()
        pendingOutcomeJob = null
        val fresh = TradeLearningProfile()
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    learningProfile = fresh,
                    minConfidencePercent = fresh.adaptedMinConfidence,
                    cooldownSeconds = fresh.adaptedCooldownSec,
                    pendingVerification = null,
                    isVerifyingOutcome = false,
                ),
                statusBannerMessage = "AI Trade Win/Loss Memory reset.",
            )
        }
        viewModelScope.launch {
            prefsRepo.resetTradeLearningProfile()
        }
    }

    fun exportTradeHistoryCsv() {
        val profile = _uiState.value.tradePilot.learningProfile
        if (profile.recentTrades.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        lastError = "No past trades recorded yet to export.",
                    ),
                    statusBannerMessage = "No past trades recorded yet to export.",
                )
            }
            return
        }
        viewModelScope.launch {
            val csvContent = TradeLearningEngine.exportTradesToCsv(profile)
            val fileName = TradeLearningEngine.buildCsvExportFileName()
            val app = getApplication<Application>()
            val saved = withContext(Dispatchers.IO) {
                csvContent.toByteArray(Charsets.UTF_8).inputStream().use { stream ->
                    DownloadFileHelper.saveStreamToDownloads(
                        context = app,
                        fileName = fileName,
                        mimeType = "text/csv",
                        inputStream = stream,
                    )
                }
            }
            if (saved.success) {
                libraryRepo.recordDownload(
                    DownloadEntity(
                        fileName = saved.savedFileName,
                        url = saved.localUri.ifBlank { "trade-export://$fileName" },
                        mimeType = "text/csv",
                        status = "COMPLETED",
                        systemDownloadId = -1L,
                        isOnionSource = false,
                        sizeBytes = saved.sizeBytes,
                    ),
                )
                _uiState.update { state ->
                    state.copy(
                        tradePilot = state.tradePilot.copy(lastError = null),
                        statusBannerMessage = "Exported ${profile.recentTrades.size} trades to Downloads: ${saved.savedFileName}",
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        tradePilot = state.tradePilot.copy(
                            lastError = saved.errorMessage ?: "Unable to export trade CSV.",
                        ),
                        statusBannerMessage = "CSV export failed: ${saved.errorMessage ?: "Storage error"}",
                    )
                }
            }
        }
    }

    fun reportManualTradeOutcome(outcome: TradeOutcome) {
        val pilot = _uiState.value.tradePilot
        val targetPending = pilot.pendingVerification ?: pilot.lastDecision?.takeIf {
            it.decision != TradeDecision.HOLD
        }?.let { dec ->
            PendingTradeSnapshot(
                id = "${System.currentTimeMillis()}_${dec.decision.name}",
                tabId = _uiState.value.activeTabId,
                assetName = dec.assetName,
                accountMode = dec.accountMode,
                decision = dec.decision,
                confidence = dec.confidence,
                marketBias = dec.marketBias,
                reasoning = dec.reasoning,
            )
        } ?: return

        pendingOutcomeJob?.cancel()
        pendingOutcomeJob = null
        viewModelScope.launch {
            applyTradeOutcome(
                pending = targetPending,
                outcome = outcome,
                profitDelta = null,
                aiReflectionLesson = null,
            )
        }
    }

    fun clearLastTapIndicator() {
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    lastTapNormX = null,
                    lastTapNormY = null,
                ),
            )
        }
    }

    fun toggleTradeAutoPilot(enabled: Boolean) {
        if (!enabled) {
            tradeAutoPilotJob?.cancel()
            tradeAutoPilotJob = null
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(isAutoPilotRunning = false),
                    statusBannerMessage = "AI Auto-Click paused.",
                )
            }
            return
        }
        if (!_uiState.value.securityConfig.aiAssistantEnabled) {
            viewModelScope.launch { prefsRepo.setAiAssistantEnabled(true) }
        }
        if (_uiState.value.activeTab.isStartPage) {
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        isAutoPilotRunning = false,
                        lastError = "Open a live trading chart webpage first before starting Auto-Click.",
                    ),
                )
            }
            return
        }
        tradeAutoPilotJob?.cancel()
        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    isPanelExpanded = true,
                    isAutoPilotRunning = true,
                    lastError = null,
                ),
            )
        }
        tradeAutoPilotJob = viewModelScope.launch {
            try {
                while (isActive && _uiState.value.tradePilot.isAutoPilotRunning) {
                    val activeTab = _uiState.value.activeTab
                    if (activeTab.isStartPage) {
                        _uiState.update { s ->
                            s.copy(
                                tradePilot = s.tradePilot.copy(isAutoPilotRunning = false),
                                statusBannerMessage = "Returned to Start Page — Auto-Click stopped.",
                            )
                        }
                        break
                    }
                    runTradeScreenAnalysisInternal(executeClick = true)
                    val delayMs = _uiState.value.tradePilot.cooldownSeconds.coerceIn(5, 60) * 1000L
                    delay(delayMs)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _uiState.update { state ->
                    state.copy(tradePilot = state.tradePilot.copy(isAutoPilotRunning = false))
                }
            }
        }
    }

    fun analyzeScreenForTrade(executeClick: Boolean) {
        if (_uiState.value.tradePilot.isAnalyzing) return
        viewModelScope.launch {
            runTradeScreenAnalysisInternal(executeClick = executeClick)
        }
    }

    fun executeLastTradeDecision() {
        val currentState = _uiState.value
        val activeTab = currentState.activeTab
        val decision = currentState.tradePilot.lastDecision ?: return
        if (activeTab.isStartPage || decision.decision == TradeDecision.HOLD) return
        val target = currentState.tradePilot.lastResolvedTarget ?: TradePilotHelper.resolveClickTarget(
            decision = decision.decision,
            aiNormX = decision.normalizedX,
            aiNormY = decision.normalizedY,
            domButtons = lastDetectedTradeButtons,
        )
        if (target == null) {
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        lastError = "Could not locate ${decision.decision.name} button on this screen. Scan again.",
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            val preSnapshot = probeTradeDomSnapshotSuspend(activeTab.id)
            val clicked = dispatchTradeClick(activeTab.id, target.normX, target.normY)
            val pending = if (clicked) {
                createPendingTradeSnapshot(
                    tabId = activeTab.id,
                    decision = decision,
                    preSnapshot = preSnapshot,
                )
            } else {
                null
            }
            _uiState.update { state ->
                if (clicked && pending != null) {
                    state.copy(
                        tradePilot = state.tradePilot.copy(
                            lastClickedAction = decision.decision.name,
                            lastClickedAtMs = System.currentTimeMillis(),
                            lastTapNormX = target.normX,
                            lastTapNormY = target.normY,
                            totalExecutionsCount = state.tradePilot.totalExecutionsCount + 1,
                            pendingVerification = pending,
                            isVerifyingOutcome = false,
                            lastError = null,
                        ),
                        statusBannerMessage = "Tapped ${decision.decision.name} (${decision.confidence}% confidence)",
                    )
                } else {
                    state.copy(
                        tradePilot = state.tradePilot.copy(
                            lastError = "Unable to dispatch touch tap onto WebView.",
                        ),
                    )
                }
            }
            if (pending != null) {
                scheduleOutcomeVerification(pending)
            }
        }
    }

    private suspend fun runTradeScreenAnalysisInternal(executeClick: Boolean) {
        lastTradeExecuteRequested = executeClick
        val activeTab = _uiState.value.activeTab
        if (activeTab.isStartPage) {
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        isAnalyzing = false,
                        lastError = "Open a webpage with a chart and Buy/Sell buttons first.",
                    ),
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                tradePilot = state.tradePilot.copy(
                    isPanelExpanded = true,
                    isAnalyzing = true,
                    isCapturingScreen = true,
                    lastError = null,
                ),
            )
        }

        var firstFrameBitmap: android.graphics.Bitmap? = null
        var secondFrameBitmap: android.graphics.Bitmap? = null
        try {
            // Brief delay so any floating overlay inside WebView bounds hides cleanly before PixelCopy.
            delay(60L)
            val (frame1, buttons1) = suspendCancellableCoroutine { cont ->
                webViewPool.captureScreenAndTradeControls(activeTab.id, maxDimensionPx = 640) { bmp, buttons ->
                    if (cont.isActive) {
                        cont.resume(bmp to buttons)
                    } else {
                        runCatching { bmp?.recycle() }
                    }
                }
            }
            firstFrameBitmap = frame1

            // Wait ~650ms and capture a second frame so Vision AI verifies live price direction before BUY/SELL.
            delay(650L)
            val (frame2, buttons2) = suspendCancellableCoroutine { cont ->
                webViewPool.captureScreenAndTradeControls(activeTab.id, maxDimensionPx = 768) { bmp, buttons ->
                    if (cont.isActive) {
                        cont.resume(bmp to buttons)
                    } else {
                        runCatching { bmp?.recycle() }
                    }
                }
            }
            secondFrameBitmap = frame2

            _uiState.update { state ->
                state.copy(tradePilot = state.tradePilot.copy(isCapturingScreen = false))
            }

            val currentFrame = frame2 ?: frame1
            val priorFrame = if (frame2 != null && frame1 != null && frame2 !== frame1) frame1 else null
            val detectedButtons = if (buttons2.isNotEmpty()) buttons2 else buttons1
            lastDetectedTradeButtons = detectedButtons

            if (currentFrame == null) {
                _uiState.update { state ->
                    state.copy(
                        tradePilot = state.tradePilot.copy(
                            isAnalyzing = false,
                            lastError = "Could not capture webpage screen yet. Wait for page to render and retry.",
                        ),
                    )
                }
                return
            }

            val controlsSummary = TradePilotHelper.formatControlsSummary(detectedButtons)
            val currentProfile = _uiState.value.tradePilot.learningProfile
            val learningMemoryContext = TradeLearningEngine.buildPromptMemoryContext(currentProfile)
            val useLocalOnly = _uiState.value.tradePilot.useLocalVisionOnly

            var analysisSource = "Gemini AI"
            var autoSwitchedFromBilling = false
            val decision = if (useLocalOnly) {
                analysisSource = "On-Device"
                withContext(Dispatchers.Default) {
                    OnDeviceTradeSignalEngine.analyzeChartFrames(
                        currentFrame = currentFrame,
                        previousFrame = priorFrame,
                        domButtons = detectedButtons,
                        learningProfile = currentProfile,
                        pageTitle = activeTab.title,
                        pageUrl = activeTab.url,
                    )
                }
            } else {
                try {
                    withContext(Dispatchers.IO) {
                        geminiShieldRepository.analyzeScreenForTradeSignal(
                            screenshot = currentFrame,
                            pageUrl = activeTab.url,
                            domControlsSummary = controlsSummary,
                            previousScreenshot = priorFrame,
                            learningContext = learningMemoryContext,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (GeminiShieldRepository.requiresUserAiConnectionAction(e) ||
                        GeminiShieldRepository.isTransientHighDemandError(e)
                    ) {
                        android.util.Log.w("TradePilot", "Cloud AI unavailable (${e.message}); falling back to OnDeviceTradeSignalEngine")
                        analysisSource = "On-Device"
                        autoSwitchedFromBilling = GeminiShieldRepository.requiresUserAiConnectionAction(e)
                        withContext(Dispatchers.Default) {
                            OnDeviceTradeSignalEngine.analyzeChartFrames(
                                currentFrame = currentFrame,
                                previousFrame = priorFrame,
                                domButtons = detectedButtons,
                                learningProfile = currentProfile,
                                pageTitle = activeTab.title,
                                pageUrl = activeTab.url,
                            )
                        }
                    } else {
                        throw e
                    }
                }
            }

            val resolvedTarget = TradePilotHelper.resolveClickTarget(
                decision = decision.decision,
                aiNormX = decision.normalizedX,
                aiNormY = decision.normalizedY,
                domButtons = detectedButtons,
            )

            val minConfidence = _uiState.value.tradePilot.minConfidencePercent
            val shouldClickNow = executeClick && TradePilotHelper.shouldAutoExecuteClick(decision, minConfidence)
            var clicked = false
            var clickFailureReason: String? = null
            var newPending: PendingTradeSnapshot? = null

            if (shouldClickNow) {
                if (resolvedTarget != null) {
                    val preSnapshot = probeTradeDomSnapshotSuspend(activeTab.id)
                    clicked = dispatchTradeClick(activeTab.id, resolvedTarget.normX, resolvedTarget.normY)
                    if (clicked) {
                        newPending = createPendingTradeSnapshot(
                            tabId = activeTab.id,
                            decision = decision,
                            preSnapshot = preSnapshot,
                        )
                    } else {
                        clickFailureReason = "Could not dispatch click on ${decision.decision.name} button."
                    }
                } else {
                    clickFailureReason = "AI chose ${decision.decision.name}, but button position wasn't visible on screen."
                }
            }

            _uiState.update { state ->
                val banner = when {
                    autoSwitchedFromBilling && clicked ->
                        "On-Device AI Clicked ${decision.decision.name} (${decision.confidence}% • Zero Billing)"
                    autoSwitchedFromBilling ->
                        "Cloud billing unavailable — OnionShield On-Device Vision active (${decision.decision.name})"
                    clicked && resolvedTarget != null ->
                        "AI Clicked ${decision.decision.name} (${decision.confidence}% • ${decision.assetName})"
                    executeClick && decision.decision == TradeDecision.HOLD ->
                        "AI chose HOLD (${decision.marketBias}) — waiting for clearer swing"
                    executeClick && decision.decision != TradeDecision.HOLD && decision.confidence < minConfidence ->
                        "Signal ${decision.decision.name} (${decision.confidence}%) below $minConfidence% threshold — skipped"
                    else -> null
                }
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        isAnalyzing = false,
                        isCapturingScreen = false,
                        lastDecision = decision,
                        lastResolvedTarget = resolvedTarget,
                        lastClickedAction = if (clicked) decision.decision.name else state.tradePilot.lastClickedAction,
                        lastClickedAtMs = if (clicked) System.currentTimeMillis() else state.tradePilot.lastClickedAtMs,
                        lastTapNormX = if (clicked && resolvedTarget != null) resolvedTarget.normX else null,
                        lastTapNormY = if (clicked && resolvedTarget != null) resolvedTarget.normY else null,
                        totalExecutionsCount = if (clicked) state.tradePilot.totalExecutionsCount + 1 else state.tradePilot.totalExecutionsCount,
                        pendingVerification = newPending ?: state.tradePilot.pendingVerification,
                        isVerifyingOutcome = if (newPending != null) false else state.tradePilot.isVerifyingOutcome,
                        lastError = clickFailureReason,
                        needsAiKeySetup = autoSwitchedFromBilling,
                        useLocalVisionOnly = if (autoSwitchedFromBilling) true else state.tradePilot.useLocalVisionOnly,
                        autoSwitchedToLocalDueToBilling = if (autoSwitchedFromBilling) true else state.tradePilot.autoSwitchedToLocalDueToBilling,
                        lastAnalysisSource = analysisSource,
                    ),
                    statusBannerMessage = banner ?: state.statusBannerMessage,
                )
            }

            if (newPending != null) {
                scheduleOutcomeVerification(newPending)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("TradePilot", "Screen analysis failed: ${e::class.java.simpleName}: ${e.message}")
            val needsSetup = GeminiShieldRepository.requiresUserAiConnectionAction(e)
            val isTimeout = e is kotlinx.coroutines.TimeoutCancellationException ||
                (e.message?.contains("timeout", ignoreCase = true) == true) ||
                (e.message?.contains("timed out", ignoreCase = true) == true)
            val friendlyMsg = when {
                GeminiShieldRepository.isInvalidApiKeyError(e) ->
                    "Saved Gemini API key is invalid or expired. Tap AI Key to update or switch to On-Device."
                GeminiShieldRepository.isProjectFreeTierOrBillingError(e) ->
                    "Firebase project billing is unavailable. Switched to On-Device mode or tap AI Key."
                GeminiShieldRepository.isFirebaseInitOrConfigError(e) ->
                    "Firebase not active in this APK build. Use On-Device mode or tap AI Key."
                needsSetup ->
                    "Installed APK needs a Personal Gemini Key (App Check HTTP 403). Tap AI Key or use On-Device."
                isTimeout ->
                    "Gemini Vision timed out over current network. Tap Scan & Click again."
                GeminiShieldRepository.isTransientHighDemandError(e) ->
                    "Gemini Vision is temporarily overloaded. Tap Scan & Click again."
                else ->
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Screen analysis failed."
            }
            _uiState.update { state ->
                state.copy(
                    tradePilot = state.tradePilot.copy(
                        isAnalyzing = false,
                        isCapturingScreen = false,
                        isAutoPilotRunning = if (needsSetup) false else state.tradePilot.isAutoPilotRunning,
                        lastError = friendlyMsg,
                        needsAiKeySetup = needsSetup,
                    ),
                )
            }
        } finally {
            _uiState.update { state ->
                state.copy(tradePilot = state.tradePilot.copy(isCapturingScreen = false))
            }
            runCatching { firstFrameBitmap?.recycle() }
            if (secondFrameBitmap !== firstFrameBitmap) {
                runCatching { secondFrameBitmap?.recycle() }
            }
        }
    }

    private fun createPendingTradeSnapshot(
        tabId: String,
        decision: TradeSignalDecision,
        preSnapshot: TradeDomSnapshot,
    ): PendingTradeSnapshot {
        val now = System.currentTimeMillis()
        val expirySec = (preSnapshot.expirySeconds ?: 18).coerceIn(6, 75)
        return PendingTradeSnapshot(
            id = "${now}_${decision.decision.name}",
            tabId = tabId,
            assetName = decision.assetName,
            accountMode = decision.accountMode,
            decision = decision.decision,
            confidence = decision.confidence,
            marketBias = decision.marketBias,
            reasoning = decision.reasoning,
            preClickBalance = preSnapshot.balance,
            expirySeconds = expirySec,
            clickedAtMs = now,
            checkAtMs = now + (expirySec + 4) * 1000L,
        )
    }

    private fun scheduleOutcomeVerification(pending: PendingTradeSnapshot) {
        pendingOutcomeJob?.cancel()
        pendingOutcomeJob = viewModelScope.launch {
            try {
                val initialDelayMs = ((pending.expirySeconds + 4).coerceIn(8, 80)) * 1000L
                delay(initialDelayMs)
                if (!isActive || _uiState.value.tradePilot.pendingVerification?.id != pending.id) return@launch

                _uiState.update { state ->
                    state.copy(tradePilot = state.tradePilot.copy(isVerifyingOutcome = true))
                }

                for (attempt in 0..1) {
                    if (!isActive || _uiState.value.tradePilot.pendingVerification?.id != pending.id) break
                    val domSnap = probeTradeDomSnapshotSuspend(pending.tabId)
                    val domResult = TradeLearningEngine.evaluateOutcomeFromDom(
                        preClickBalance = pending.preClickBalance,
                        snapshot = domSnap,
                    )

                    var visionVerif: TradeOutcomeVerification? = null
                    val shouldRunVision = domResult == null || domResult.first == TradeOutcome.LOSS
                    if (shouldRunVision && _uiState.value.activeTabId == pending.tabId) {
                        var bmp: android.graphics.Bitmap? = null
                        try {
                            bmp = captureTradeBitmapSuspend(pending.tabId)
                            if (bmp != null) {
                                visionVerif = withContext(Dispatchers.IO) {
                                    geminiShieldRepository.verifyTradeOutcomeWithVision(bmp, pending)
                                }
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            android.util.Log.w("TradeLearning", "Outcome Vision verify error: ${e.message}")
                        } finally {
                            runCatching { bmp?.recycle() }
                        }
                    }

                    val resolvedOutcome = domResult?.first ?: visionVerif?.outcome
                    val resolvedDelta = domResult?.second ?: visionVerif?.profitDelta
                    val aiLesson = visionVerif?.lessonLearned?.takeIf { it.isNotBlank() }

                    if (resolvedOutcome != null) {
                        applyTradeOutcome(
                            pending = pending,
                            outcome = resolvedOutcome,
                            profitDelta = resolvedDelta,
                            aiReflectionLesson = aiLesson,
                        )
                        return@launch
                    }
                    if (attempt == 0) {
                        delay(6_000L)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                _uiState.update { state ->
                    if (state.tradePilot.pendingVerification?.id == pending.id) {
                        state.copy(tradePilot = state.tradePilot.copy(isVerifyingOutcome = false))
                    } else {
                        state
                    }
                }
            }
        }
    }

    private suspend fun applyTradeOutcome(
        pending: PendingTradeSnapshot,
        outcome: TradeOutcome,
        profitDelta: Double?,
        aiReflectionLesson: String?,
    ) {
        val currentProfile = _uiState.value.tradePilot.learningProfile
        if (currentProfile.recentTrades.any { it.id == pending.id }) return

        val updated = TradeLearningEngine.recordOutcome(
            profile = currentProfile,
            assetName = pending.assetName,
            accountMode = pending.accountMode,
            decision = pending.decision,
            confidence = pending.confidence,
            marketBias = pending.marketBias,
            reasoning = pending.reasoning,
            outcome = outcome,
            profitDelta = profitDelta,
            aiReflectionLesson = aiReflectionLesson,
            recordId = pending.id,
        )
        prefsRepo.saveTradeLearningProfile(updated)
        _uiState.update { state ->
            val clearPending = state.tradePilot.pendingVerification?.id == pending.id ||
                state.tradePilot.pendingVerification == null
            state.copy(
                tradePilot = state.tradePilot.copy(
                    learningProfile = updated,
                    pendingVerification = if (clearPending) null else state.tradePilot.pendingVerification,
                    isVerifyingOutcome = false,
                    minConfidencePercent = if (updated.selfAdaptEnabled) {
                        updated.adaptedMinConfidence
                    } else {
                        state.tradePilot.minConfidencePercent
                    },
                    cooldownSeconds = if (updated.selfAdaptEnabled) {
                        updated.adaptedCooldownSec
                    } else {
                        state.tradePilot.cooldownSeconds
                    },
                ),
                statusBannerMessage = updated.lastOutcomeMessage ?: state.statusBannerMessage,
            )
        }
    }

    private suspend fun probeTradeDomSnapshotSuspend(tabId: String): TradeDomSnapshot =
        suspendCancellableCoroutine { cont ->
            webViewPool.probeTradeOutcomeDomSnapshot(tabId) { snap ->
                if (cont.isActive) {
                    cont.resume(snap)
                }
            }
        }

    private suspend fun captureTradeBitmapSuspend(tabId: String): android.graphics.Bitmap? =
        suspendCancellableCoroutine { cont ->
            webViewPool.captureScreenAndTradeControls(tabId, maxDimensionPx = 640) { bmp, _ ->
                if (cont.isActive) {
                    cont.resume(bmp)
                } else {
                    runCatching { bmp?.recycle() }
                }
            }
        }

    private suspend fun dispatchTradeClick(tabId: String, normX: Float, normY: Float): Boolean =
        suspendCancellableCoroutine { cont ->
            webViewPool.dispatchWebViewClick(tabId, normX, normY) { ok ->
                if (cont.isActive) {
                    cont.resume(ok)
                }
            }
        }

    // --- Autonomous Core AI Agent ("My AI") ---

    fun toggleAutoAgentPanel() {
        _uiState.update { state ->
            val opening = !state.autoAgent.isPanelExpanded
            state.copy(
                autoAgent = state.autoAgent.copy(isPanelExpanded = opening),
                tradePilot = if (opening) state.tradePilot.copy(isPanelExpanded = false) else state.tradePilot,
            )
        }
    }

    fun openAutoAgentPanel() {
        _uiState.update { state ->
            state.copy(
                autoAgent = state.autoAgent.copy(isPanelExpanded = true),
                tradePilot = state.tradePilot.copy(isPanelExpanded = false),
            )
        }
    }

    fun closeAutoAgentPanel() {
        _uiState.update { state ->
            state.copy(autoAgent = state.autoAgent.copy(isPanelExpanded = false))
        }
    }

    fun clearAutoAgentHistory() {
        if (_uiState.value.autoAgent.isRunning) return
        _uiState.update { state ->
            state.copy(
                autoAgent = state.autoAgent.copy(
                    currentGoal = "",
                    currentStepNumber = 0,
                    statusText = "",
                    finalSummary = null,
                    lastError = null,
                    needsAiKeySetup = false,
                    steps = emptyList(),
                    lastTapNormX = null,
                    lastTapNormY = null,
                    lastTapLabel = null,
                ),
            )
        }
    }

    fun clearAutoAgentTapIndicator() {
        _uiState.update { state ->
            state.copy(
                autoAgent = state.autoAgent.copy(
                    lastTapNormX = null,
                    lastTapNormY = null,
                ),
            )
        }
    }

    fun stopAutonomousTask() {
        autonomousAgentJob?.cancel()
        autonomousAgentJob = null
        _uiState.update { state ->
            state.copy(
                autoAgent = state.autoAgent.copy(
                    isRunning = false,
                    isCapturingScreen = false,
                    statusText = "Autonomous AI stopped by user.",
                ),
                statusBannerMessage = "Autonomous AI paused.",
            )
        }
    }

    fun startAutonomousTask(rawGoal: String, maxSteps: Int = 8) {
        val goal = rawGoal.trim()
        if (goal.isEmpty()) return
        if (!_uiState.value.securityConfig.aiAssistantEnabled) {
            viewModelScope.launch { prefsRepo.setAiAssistantEnabled(true) }
        }
        autonomousAgentJob?.cancel()
        val boundedMaxSteps = maxSteps.coerceIn(2, 12)
        _uiState.update { state ->
            state.copy(
                autoAgent = AutoAgentUiState(
                    isPanelExpanded = true,
                    isRunning = true,
                    currentGoal = goal,
                    currentStepNumber = 0,
                    maxSteps = boundedMaxSteps,
                    statusText = "Observing browser & planning first step…",
                ),
                tradePilot = state.tradePilot.copy(isPanelExpanded = false),
            )
        }

        autonomousAgentJob = viewModelScope.launch {
            val stepRecords = mutableListOf<AgentStepRecord>()
            try {
                for (step in 1..boundedMaxSteps) {
                    if (!isActive) break
                    _uiState.update { state ->
                        state.copy(
                            autoAgent = state.autoAgent.copy(
                                currentStepNumber = step,
                                statusText = "Step $step/$boundedMaxSteps: Observing screen…",
                                lastError = null,
                            ),
                        )
                    }

                    val snapshotState = _uiState.value
                    val tab = snapshotState.activeTab
                    var visibleText = ""
                    var domElements = emptyList<AgentDomElement>()
                    var screenshot: android.graphics.Bitmap? = null

                    if (!tab.isStartPage) {
                        _uiState.update { s ->
                            s.copy(autoAgent = s.autoAgent.copy(isCapturingScreen = true))
                        }
                        delay(60L)
                        val captured = captureAutonomousSnapshotSuspend(tab.id, includeScreenshot = true)
                        visibleText = captured.first
                        domElements = captured.second
                        screenshot = captured.third
                        _uiState.update { s ->
                            s.copy(autoAgent = s.autoAgent.copy(isCapturingScreen = false))
                        }
                    }

                    val cfg = _uiState.value.securityConfig
                    val shieldSummary = listOfNotNull(
                        "NoScript".takeIf { cfg.noScriptEnabled },
                        "AdBlock".takeIf { cfg.trackerBlockerEnabled },
                        "HTTPS-Only".takeIf { cfg.httpsEverywhereEnabled },
                        "WebRTC-Guard".takeIf { cfg.webRtcLeakProtectionEnabled },
                        "Fingerprint".takeIf { cfg.fingerprintRandomizationEnabled },
                    ).joinToString(", ").ifBlank { "Minimal" }

                    val observation = BrowserAgentObservation(
                        url = tab.url,
                        title = tab.title,
                        isStartPage = tab.isStartPage,
                        browserMode = cfg.browserMode,
                        torConnected = snapshotState.torProxyState is TorProxyState.Connected,
                        trackersBlocked = snapshotState.totalTrackersBlocked,
                        scriptsBlocked = snapshotState.totalScriptsBlocked,
                        activeShieldSummary = shieldSummary,
                        openTabsCount = snapshotState.tabs.size,
                        visibleText = visibleText,
                        domElements = domElements,
                        recentSteps = stepRecords.toList(),
                    )

                    _uiState.update { s ->
                        s.copy(
                            autoAgent = s.autoAgent.copy(
                                statusText = "Step $step/$boundedMaxSteps: AI thinking…",
                            ),
                        )
                    }

                    val decision = try {
                        withContext(Dispatchers.IO) {
                            geminiShieldRepository.planNextAutonomousAgentStep(
                                userGoal = goal,
                                observation = observation,
                                screenshot = screenshot,
                                stepNumber = step,
                                maxSteps = boundedMaxSteps,
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val localDecision = if (step == 1 &&
                            (GeminiShieldRepository.requiresUserAiConnectionAction(e) || GeminiShieldRepository.isTransientHighDemandError(e))
                        ) {
                            AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep(goal, observation)
                        } else {
                            null
                        }
                        if (localDecision != null) {
                            val localOutcome = executeAutonomousAgentAction(
                                tabId = _uiState.value.activeTabId,
                                decision = localDecision,
                                domElements = domElements,
                            )
                            val doneAnswer = localDecision.finalAnswer.ifBlank { localOutcome.second }
                            stepRecords.add(
                                AgentStepRecord(
                                    stepNumber = step,
                                    actionLabel = formatAgentActionLabel(localDecision),
                                    thought = localDecision.thought,
                                    outcome = localOutcome.second,
                                    isSuccess = localOutcome.first,
                                ),
                            )
                            _uiState.update { state ->
                                state.copy(
                                    autoAgent = state.autoAgent.copy(
                                        isRunning = false,
                                        isCapturingScreen = false,
                                        isPanelExpanded = if (localDecision.action == AgentActionType.OPEN_TRADE_PILOT) false else true,
                                        statusText = "Completed locally without cloud billing.",
                                        finalSummary = doneAnswer,
                                        steps = stepRecords.toList(),
                                    ),
                                    statusBannerMessage = doneAnswer.take(90),
                                )
                            }
                            return@launch
                        }
                        throw e
                    } finally {
                        runCatching { screenshot?.recycle() }
                    }

                    if (!isActive) break

                    if (decision.action == AgentActionType.DONE) {
                        val answer = decision.finalAnswer.ifBlank {
                            decision.thought.ifBlank { "Task completed." }
                        }
                        stepRecords.add(
                            AgentStepRecord(
                                stepNumber = step,
                                actionLabel = "DONE",
                                thought = decision.thought,
                                outcome = answer,
                                isSuccess = true,
                            ),
                        )
                        _uiState.update { state ->
                            state.copy(
                                autoAgent = state.autoAgent.copy(
                                    isRunning = false,
                                    statusText = "Completed in $step step(s).",
                                    finalSummary = answer,
                                    steps = stepRecords.toList(),
                                ),
                                statusBannerMessage = answer.take(90),
                            )
                        }
                        return@launch
                    }

                    _uiState.update { s ->
                        s.copy(
                            autoAgent = s.autoAgent.copy(
                                statusText = "Step $step: Executing ${decision.action.name}…",
                            ),
                        )
                    }

                    val outcome = executeAutonomousAgentAction(
                        tabId = _uiState.value.activeTabId,
                        decision = decision,
                        domElements = domElements,
                    )

                    stepRecords.add(
                        AgentStepRecord(
                            stepNumber = step,
                            actionLabel = formatAgentActionLabel(decision),
                            thought = decision.thought,
                            outcome = outcome.second,
                            isSuccess = outcome.first,
                        ),
                    )
                    _uiState.update { state ->
                        state.copy(
                            autoAgent = state.autoAgent.copy(
                                steps = stepRecords.toList(),
                            ),
                        )
                    }

                    if (decision.action == AgentActionType.OPEN_TRADE_PILOT) {
                        _uiState.update { state ->
                            state.copy(
                                autoAgent = state.autoAgent.copy(
                                    isRunning = false,
                                    isPanelExpanded = false,
                                    statusText = "Handed over to AI Trade Pilot.",
                                    finalSummary = decision.thought.ifBlank { "AI Trade Pilot opened." },
                                ),
                            )
                        }
                        return@launch
                    }

                    delay(350L)
                }

                val limitSummary = "Completed $boundedMaxSteps autonomous steps. Review results above or give a follow-up instruction."
                _uiState.update { state ->
                    state.copy(
                        autoAgent = state.autoAgent.copy(
                            isRunning = false,
                            statusText = "Reached max step budget ($boundedMaxSteps).",
                            finalSummary = limitSummary,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("AutoAgent", "Autonomous step failed: ${e::class.java.simpleName}: ${e.message}")
                val needsSetup = GeminiShieldRepository.requiresUserAiConnectionAction(e)
                val friendlyMsg = when {
                    GeminiShieldRepository.isProjectFreeTierOrBillingError(e) ->
                        "Firebase project free tier is unavailable. Enable billing at aistudio.google.com/billing or tap Connect AI Key to use a Gemini API key."
                    GeminiShieldRepository.isFirebaseInitOrConfigError(e) ->
                        "Firebase is not initialized in this APK build. Tap Connect AI Key to run AI features directly with your Gemini API key."
                    needsSetup ->
                        "Installed APK needs a Personal Gemini Key (App Check HTTP 403). Tap Connect AI Key to connect."
                    GeminiShieldRepository.isTransientHighDemandError(e) ->
                        "AI service is briefly busy. Please retry your task."
                    else ->
                        e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Autonomous AI encountered an error."
                }
                _uiState.update { state ->
                    state.copy(
                        autoAgent = state.autoAgent.copy(
                            isRunning = false,
                            isCapturingScreen = false,
                            statusText = "Paused due to error.",
                            lastError = friendlyMsg,
                            needsAiKeySetup = needsSetup,
                        ),
                    )
                }
            } finally {
                _uiState.update { state ->
                    state.copy(autoAgent = state.autoAgent.copy(isCapturingScreen = false))
                }
            }
        }
    }

    private suspend fun executeAutonomousAgentAction(
        tabId: String,
        decision: AgentStepDecision,
        domElements: List<AgentDomElement>,
    ): Pair<Boolean, String> {
        return when (decision.action) {
            AgentActionType.OPEN_URL, AgentActionType.SEARCH_WEB -> {
                val target = decision.urlOrQuery.ifBlank { decision.textValue }.trim()
                if (target.isEmpty()) {
                    false to "Empty URL or query."
                } else {
                    openUrlOrSearch(target, tabId)
                    waitForTabLoadSettled(tabId)
                    true to "Loaded: $target"
                }
            }

            AgentActionType.NEW_TAB -> {
                val target = decision.urlOrQuery.trim()
                val mode = if (TrackerAndUrlEngine.isOnionUrl(target)) {
                    BrowserMode.TOR_ONION
                } else {
                    _uiState.value.securityConfig.browserMode
                }
                createNewTab(mode = mode, initialUrl = target.ifBlank { ABOUT_START_URL })
                if (target.isNotBlank()) {
                    waitForTabLoadSettled(_uiState.value.activeTabId)
                }
                true to if (target.isBlank()) "Opened new tab" else "Opened new tab: $target"
            }

            AgentActionType.GO_BACK -> {
                val moved = goBack()
                delay(900L)
                moved to if (moved) "Navigated back" else "Cannot go back further"
            }

            AgentActionType.GO_FORWARD -> {
                goForward()
                delay(900L)
                true to "Navigated forward"
            }

            AgentActionType.RELOAD -> {
                reloadOrStop()
                waitForTabLoadSettled(tabId)
                true to "Reloaded current page"
            }

            AgentActionType.CLICK_ELEMENT -> {
                if (_uiState.value.activeTab.isStartPage) {
                    false to "Not on a webpage yet."
                } else {
                    val (nx, ny) = AutonomousAgentEngine.resolveElementCoordinates(decision, domElements)
                    val label = decision.targetIndex?.let { idx ->
                        domElements.firstOrNull { it.index == idx }?.text?.takeIf { it.isNotBlank() }
                    } ?: "Tap"
                    _uiState.update { state ->
                        state.copy(
                            autoAgent = state.autoAgent.copy(
                                lastTapNormX = nx,
                                lastTapNormY = ny,
                                lastTapLabel = label.take(18),
                            ),
                        )
                    }
                    val ok = clickDomOrTouchSuspend(tabId, nx, ny)
                    delay(1400L)
                    waitForTabLoadSettled(tabId, timeoutMs = 2400L)
                    ok to if (ok) "Clicked \"$label\"" else "Click failed at ($nx, $ny)"
                }
            }

            AgentActionType.TYPE_TEXT -> {
                if (_uiState.value.activeTab.isStartPage) {
                    false to "Open a webpage before typing into form fields."
                } else {
                    val (nx, ny) = AutonomousAgentEngine.resolveElementCoordinates(decision, domElements)
                    val ok = executeDomTypeTextSuspend(
                        tabId = tabId,
                        normX = nx,
                        normY = ny,
                        text = decision.textValue,
                        submitAfterType = decision.submitAfterType,
                    )
                    if (decision.submitAfterType) {
                        delay(1300L)
                        waitForTabLoadSettled(tabId, timeoutMs = 2800L)
                    } else {
                        delay(500L)
                    }
                    ok to if (ok) {
                        "Typed \"${decision.textValue.take(28)}\"${if (decision.submitAfterType) " & submitted" else ""}"
                    } else {
                        "No editable field found at target"
                    }
                }
            }

            AgentActionType.SCROLL_PAGE -> {
                val ok = executeDomScrollSuspend(tabId, decision.scrollDirection)
                delay(650L)
                ok to "Scrolled ${decision.scrollDirection}"
            }

            AgentActionType.SWITCH_MODE -> {
                val wantTor = decision.urlOrQuery.contains("TOR", ignoreCase = true) ||
                    decision.urlOrQuery.contains("ONION", ignoreCase = true)
                val mode = if (wantTor) BrowserMode.TOR_ONION else BrowserMode.SURFACE
                switchBrowserMode(mode)
                delay(500L)
                true to "Switched mode to ${mode.name}"
            }

            AgentActionType.SET_PRIVACY_SHIELD -> {
                val key = decision.urlOrQuery.trim().uppercase()
                val enable = decision.toggleValue
                when (key) {
                    "MAX_PRIVACY" -> applyPrivacyPreset(maximumPrivacy = true)
                    "DEFAULT_PRIVACY" -> applyPrivacyPreset(maximumPrivacy = false)
                    "NOSCRIPT" -> setNoScript(enable)
                    "ADBLOCK" -> setTrackerBlocker(enable)
                    "WEBRTC" -> setWebRtcLeakProtection(enable)
                    "HTTPS" -> setHttpsEverywhere(enable)
                    "FINGERPRINT" -> setFingerprintRandomization(enable)
                    "DARK_THEME" -> setForceDarkTheme(enable)
                    "BG_MEDIA" -> setBackgroundMediaPlayback(enable)
                    else -> applyPrivacyPreset(maximumPrivacy = enable)
                }
                delay(450L)
                true to "Updated setting $key = $enable"
            }

            AgentActionType.BOOKMARK_PAGE -> {
                toggleBookmarkCurrentPage()
                true to "Updated page bookmark"
            }

            AgentActionType.OPEN_TRADE_PILOT -> {
                _uiState.update { state ->
                    state.copy(
                        tradePilot = state.tradePilot.copy(isPanelExpanded = true),
                    )
                }
                true to "Opened AI Trade Pilot HUD"
            }

            AgentActionType.WAIT -> {
                delay(2000L)
                true to "Waited 2s for page response"
            }

            AgentActionType.DONE -> true to "Done"
        }
    }

    private fun formatAgentActionLabel(decision: AgentStepDecision): String {
        return when (decision.action) {
            AgentActionType.OPEN_URL -> "Open ${decision.urlOrQuery.take(32)}"
            AgentActionType.SEARCH_WEB -> "Search \"${decision.urlOrQuery.take(28)}\""
            AgentActionType.NEW_TAB -> "New Tab"
            AgentActionType.GO_BACK -> "Back"
            AgentActionType.GO_FORWARD -> "Forward"
            AgentActionType.RELOAD -> "Reload"
            AgentActionType.CLICK_ELEMENT -> "Click #${decision.targetIndex ?: "?"}"
            AgentActionType.TYPE_TEXT -> "Type \"${decision.textValue.take(20)}\""
            AgentActionType.SCROLL_PAGE -> "Scroll ${decision.scrollDirection}"
            AgentActionType.SWITCH_MODE -> "Mode: ${decision.urlOrQuery}"
            AgentActionType.SET_PRIVACY_SHIELD -> "Shield: ${decision.urlOrQuery}=${decision.toggleValue}"
            AgentActionType.BOOKMARK_PAGE -> "Bookmark"
            AgentActionType.OPEN_TRADE_PILOT -> "Trade Pilot"
            AgentActionType.WAIT -> "Wait"
            AgentActionType.DONE -> "Done"
        }
    }

    private suspend fun waitForTabLoadSettled(tabId: String, timeoutMs: Long = 4200L) {
        delay(450L)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: break
            if (!tab.isLoading && tab.progress >= 90) {
                delay(350L)
                break
            }
            delay(250L)
        }
    }

    private suspend fun captureAutonomousSnapshotSuspend(
        tabId: String,
        includeScreenshot: Boolean,
    ): Triple<String, List<AgentDomElement>, android.graphics.Bitmap?> =
        suspendCancellableCoroutine { cont ->
            webViewPool.captureAutonomousAgentSnapshot(tabId, includeScreenshot) { text, elements, bmp ->
                if (cont.isActive) {
                    cont.resume(Triple(text, elements, bmp))
                } else {
                    runCatching { bmp?.recycle() }
                }
            }
        }

    private suspend fun clickDomOrTouchSuspend(tabId: String, normX: Float, normY: Float): Boolean =
        suspendCancellableCoroutine { cont ->
            webViewPool.clickDomOrTouch(tabId, normX, normY) { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }

    private suspend fun executeDomTypeTextSuspend(
        tabId: String,
        normX: Float,
        normY: Float,
        text: String,
        submitAfterType: Boolean,
    ): Boolean = suspendCancellableCoroutine { cont ->
        webViewPool.executeDomTypeText(tabId, normX, normY, text, submitAfterType) { ok ->
            if (cont.isActive) cont.resume(ok)
        }
    }

    private suspend fun executeDomScrollSuspend(tabId: String, direction: String): Boolean =
        suspendCancellableCoroutine { cont ->
            webViewPool.executeDomScroll(tabId, direction) { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }

    // WebViewEventCallbacks
    override fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                isLoading = true,
                progress = 10,
                isOnionAddress = TrackerAndUrlEngine.isOnionUrl(url),
                isHttpsSecure = url.startsWith("https://", ignoreCase = true) || TrackerAndUrlEngine.isOnionUrl(url),
                lastError = null,
            )
        }
        if (_uiState.value.activeTabId == tabId && !_uiState.value.isOmniboxFocused) {
            _uiState.update { it.copy(omniboxInput = url) }
        }
    }

    override fun onPageFinished(
        tabId: String,
        url: String,
        title: String?,
        canGoBack: Boolean,
        canGoForward: Boolean,
    ) {
        val cleanTitle = title?.takeIf { it.isNotBlank() } ?: url
        updateTab(tabId) { tab ->
            tab.copy(
                url = url,
                title = cleanTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isOnionAddress = TrackerAndUrlEngine.isOnionUrl(url),
                isHttpsSecure = url.startsWith("https://", ignoreCase = true) || TrackerAndUrlEngine.isOnionUrl(url),
            )
        }
        if (_uiState.value.activeTabId == tabId && !_uiState.value.isOmniboxFocused) {
            _uiState.update { it.copy(omniboxInput = url) }
        }

        val cfg = _uiState.value.securityConfig
        if (cfg.saveSurfaceHistory && cfg.browserMode == BrowserMode.SURFACE && url != ABOUT_START_URL) {
            viewModelScope.launch {
                libraryRepo.recordHistory(cleanTitle, url)
            }
        }
    }

    override fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
    }

    override fun onTitleReceived(tabId: String, title: String) {
        updateTab(tabId) { it.copy(title = title) }
    }

    override fun onTrackerBlocked(tabId: String) {
        updateTab(tabId) { it.copy(blockedTrackersCount = it.blockedTrackersCount + 1) }
        _uiState.update { it.copy(totalTrackersBlocked = it.totalTrackersBlocked + 1) }
    }

    override fun onScriptBlocked(tabId: String) {
        updateTab(tabId) { it.copy(blockedScriptsCount = it.blockedScriptsCount + 1) }
        _uiState.update { it.copy(totalScriptsBlocked = it.totalScriptsBlocked + 1) }
    }

    override fun onPageError(tabId: String, url: String, errorDescription: String) {
        updateTab(tabId) {
            it.copy(
                isLoading = false,
                progress = 0,
                lastError = errorDescription,
            )
        }
    }

    override fun onDownloadIntercepted(tabId: String, request: PendingDownloadRequest) {
        _uiState.update { it.copy(pendingDownload = request) }
    }

    override fun onRendererTerminated(tabId: String) {
        updateTab(tabId) {
            it.copy(
                isLoading = false,
                lastError = "WebView renderer process terminated cleanly for isolation. Tap Reload to resume.",
            )
        }
    }

    override fun onOpenNewTab(url: String) {
        val mode = if (TrackerAndUrlEngine.isOnionUrl(url)) {
            BrowserMode.TOR_ONION
        } else {
            _uiState.value.securityConfig.browserMode
        }
        createNewTab(mode = mode, initialUrl = url)
    }

    override fun onShowCustomView(view: View?, callback: WebChromeClient.CustomViewCallback?) {
        if (view == null) {
            callback?.onCustomViewHidden()
            return
        }
        customVideoCallback = callback
        _fullscreenCustomView.value = view
    }

    override fun onHideCustomView() {
        customVideoCallback = null
        _fullscreenCustomView.value = null
    }

    override fun onLinkLongPressed(tabId: String, url: String, title: String?) {
        showLinkActionSheet(url = url, title = title.orEmpty(), fromExternalShare = false)
    }

    override fun onAuthenticatedSiteDetected(host: String) {
        viewModelScope.launch {
            prefsRepo.addAuthenticatedSessionHost(host)
        }
    }

    override fun onOpenPopupWebView(popupWebView: WebView) {
        val previous = _popupWebView.value
        if (previous != null && previous !== popupWebView) {
            runCatching {
                (previous as? BackgroundCapableWebView)?.dismissActiveActionMode()
                previous.clearFocus()
                (previous.parent as? ViewGroup)?.removeView(previous)
                previous.stopLoading()
                previous.destroy()
            }
        }
        _popupWebView.value = popupWebView
    }

    override fun onClosePopupWebView(popupWebView: WebView) {
        if (_popupWebView.value === popupWebView || _popupWebView.value == null) {
            dismissPopupWebView()
        } else {
            runCatching {
                (popupWebView as? BackgroundCapableWebView)?.dismissActiveActionMode()
                popupWebView.clearFocus()
                (popupWebView.parent as? ViewGroup)?.removeView(popupWebView)
                popupWebView.stopLoading()
                popupWebView.destroy()
            }
        }
    }

    fun dismissPopupWebView() {
        if (_uiState.value.securityConfig.browserMode == BrowserMode.SURFACE) {
            webViewPool.flushCookies()
        }
        val active = _popupWebView.value ?: return
        _popupWebView.value = null
        runCatching {
            (active as? BackgroundCapableWebView)?.dismissActiveActionMode()
            active.clearFocus()
            (active.parent as? ViewGroup)?.removeView(active)
            active.stopLoading()
            active.destroy()
        }
    }

    fun exitFullscreenVideo() {
        customVideoCallback?.onCustomViewHidden()
        customVideoCallback = null
        _fullscreenCustomView.value = null
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) transform(tab) else tab
                },
            )
        }
    }

    // Web Aviator Assist (External Web Platforms)
    fun toggleAviatorAssistPanel() {
        _uiState.update { state ->
            val next = !state.aviatorAssist.isPanelExpanded
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    isPanelExpanded = next,
                    isPinningTapSpot = if (next) state.aviatorAssist.isPinningTapSpot else false,
                ),
            )
        }
    }

    fun closeAviatorAssistPanel() {
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    isPanelExpanded = false,
                    isPinningTapSpot = false,
                ),
            )
        }
    }

    fun setAviatorAssistTargetX(targetX: Float) {
        val clamped = targetX.coerceIn(1.10f, 50.00f)
        val rounded = (clamped * 100f).let { kotlin.math.round(it) / 100f }
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    targetCashOutX = rounded,
                    statusMessage = "Target Cash Out set to ${"%.2f".format(rounded)}x.",
                ),
            )
        }
    }

    fun setAviatorAssistAutoTap(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    autoTapEnabled = enabled,
                    statusMessage = if (enabled) {
                        "Auto-Tap ON: will tap Cash Out at ${"%.2f".format(state.aviatorAssist.targetCashOutX)}x."
                    } else {
                        "Auto-Tap OFF (live multiplier monitor only)."
                    },
                ),
            )
        }
    }

    fun toggleAviatorPinCashOutSpot() {
        _uiState.update { state ->
            val nextPin = !state.aviatorAssist.isPinningTapSpot
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    isPinningTapSpot = nextPin,
                    statusMessage = if (nextPin) {
                        "Tap directly on the game's Cash Out button to lock Auto-Tap spot."
                    } else {
                        "Spot pinning cancelled."
                    },
                ),
            )
        }
    }

    fun pinCustomAviatorCashOutSpot(normX: Float, normY: Float) {
        val nx = normX.coerceIn(0.03f, 0.97f)
        val ny = normY.coerceIn(0.05f, 0.97f)
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    pinnedCustomNormX = nx,
                    pinnedCustomNormY = ny,
                    isPinningTapSpot = false,
                    statusMessage = "Cash Out spot pinned. Ready to Auto-Tap at ${"%.2f".format(state.aviatorAssist.targetCashOutX)}x.",
                ),
                statusBannerMessage = "Aviator Cash Out spot pinned.",
            )
        }
    }

    fun clearAviatorAssistTapIndicator() {
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    lastTapNormX = null,
                    lastTapNormY = null,
                ),
            )
        }
    }

    fun startAviatorWebAssist() {
        val currentTab = _uiState.value.activeTab
        if (currentTab.isStartPage) {
            _uiState.update { state ->
                state.copy(
                    aviatorAssist = state.aviatorAssist.copy(
                        isPanelExpanded = true,
                        isMonitoring = false,
                        statusMessage = "Open an external web game tab first, then tap Start Assist.",
                    ),
                )
            }
            return
        }
        aviatorAssistJob?.cancel()
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    isPanelExpanded = true,
                    isMonitoring = true,
                    isPinningTapSpot = false,
                    triggeredThisRound = false,
                    statusMessage = "Scanning live DOM multiplier & Cash Out button…",
                ),
            )
        }
        aviatorAssistJob = viewModelScope.launch {
            var lastSampleTimeMs = 0L
            var previousObserved: Float? = null
            while (isActive) {
                val snapState = _uiState.value
                val tab = snapState.activeTab
                if (tab.isStartPage) {
                    stopAviatorWebAssist()
                    break
                }
                val dom = scanAviatorWebDomSuspend(tab.id)
                val nowMs = System.currentTimeMillis()
                val newMult = dom.observedMultiplier
                val dtSec = if (lastSampleTimeMs > 0L) {
                    ((nowMs - lastSampleTimeMs).coerceAtLeast(100L)) / 1000f
                } else {
                    0.25f
                }
                val climbRate = if (newMult != null && previousObserved != null && newMult > previousObserved!!) {
                    ((newMult - previousObserved!!) / dtSec).coerceIn(0f, 50f)
                } else {
                    0f
                }
                val resetRound = AviatorWebAssistEngine.shouldResetRoundTrigger(previousObserved, newMult)
                if (newMult != null) {
                    lastSampleTimeMs = nowMs
                }
                previousObserved = newMult

                var justTapped = false
                var tapNormPair: Pair<Float, Float>? = null
                val curAssist = _uiState.value.aviatorAssist
                val effectiveTriggered = if (resetRound) false else curAssist.triggeredThisRound

                val nextCashLabel = dom.cashOutButton?.label ?: curAssist.detectedCashOutLabel
                val nextCashX = dom.cashOutButton?.normX ?: curAssist.detectedCashOutNormX
                val nextCashY = dom.cashOutButton?.normY ?: curAssist.detectedCashOutNormY
                val candidateAssist = curAssist.copy(
                    detectedCashOutLabel = nextCashLabel,
                    detectedCashOutNormX = nextCashX,
                    detectedCashOutNormY = nextCashY,
                    triggeredThisRound = effectiveTriggered,
                )

                val shouldTrigger = candidateAssist.autoTapEnabled &&
                    AviatorWebAssistEngine.evaluateTargetHit(
                        observedMultiplier = newMult,
                        targetCashOutX = candidateAssist.targetCashOutX,
                        alreadyTriggeredThisRound = effectiveTriggered,
                    )
                if (shouldTrigger) {
                    val targetPair = AviatorWebAssistEngine.resolveTapTarget(candidateAssist)
                    if (targetPair != null) {
                        val tapped = tapAviatorCashOutSuspend(tab.id, targetPair.first, targetPair.second)
                        if (tapped) {
                            justTapped = true
                            tapNormPair = targetPair
                        }
                    }
                }

                _uiState.update { state ->
                    val prev = state.aviatorAssist
                    val newStatus = when {
                        justTapped && newMult != null ->
                            "Auto-Tapped Cash Out @ ${"%.2f".format(newMult)}x (target ${"%.2f".format(prev.targetCashOutX)}x)!"
                        shouldTrigger && AviatorWebAssistEngine.resolveTapTarget(candidateAssist) == null ->
                            "Target ${"%.2f".format(prev.targetCashOutX)}x reached! Tap Pin Spot on game button for Canvas auto-tap."
                        resetRound ->
                            "New round ready • Target ${"%.2f".format(prev.targetCashOutX)}x"
                        newMult != null ->
                            "Live ${"%.2f".format(newMult)}x • Target ${"%.2f".format(prev.targetCashOutX)}x"
                        AviatorWebAssistEngine.resolveTapTarget(candidateAssist) == null ->
                            "Waiting for multiplier & Cash Out button (use Pin Spot for Canvas games)."
                        else ->
                            "Monitoring live page • Waiting for round multiplier…"
                    }
                    state.copy(
                        aviatorAssist = prev.copy(
                            observedMultiplier = newMult,
                            measuredClimbRatePerSec = climbRate,
                            detectedCashOutLabel = dom.cashOutButton?.label ?: prev.detectedCashOutLabel,
                            detectedCashOutNormX = dom.cashOutButton?.normX ?: prev.detectedCashOutNormX,
                            detectedCashOutNormY = dom.cashOutButton?.normY ?: prev.detectedCashOutNormY,
                            triggeredThisRound = if (justTapped) true else effectiveTriggered,
                            lastTriggeredMultiplier = if (justTapped) newMult else prev.lastTriggeredMultiplier,
                            lastTapNormX = tapNormPair?.first ?: prev.lastTapNormX,
                            lastTapNormY = tapNormPair?.second ?: prev.lastTapNormY,
                            triggerCountThisSession = if (justTapped) prev.triggerCountThisSession + 1 else prev.triggerCountThisSession,
                            statusMessage = newStatus,
                        ),
                    )
                }
                delay(220L)
            }
        }
    }

    fun stopAviatorWebAssist() {
        aviatorAssistJob?.cancel()
        aviatorAssistJob = null
        _uiState.update { state ->
            state.copy(
                aviatorAssist = state.aviatorAssist.copy(
                    isMonitoring = false,
                    isPinningTapSpot = false,
                    triggeredThisRound = false,
                    statusMessage = "Web Aviator Assist turned OFF.",
                ),
            )
        }
    }

    fun triggerManualAviatorCashOutNow() {
        val state = _uiState.value
        val tab = state.activeTab
        if (tab.isStartPage) return
        val targetPair = AviatorWebAssistEngine.resolveTapTarget(state.aviatorAssist) ?: run {
            _uiState.update {
                it.copy(
                    aviatorAssist = it.aviatorAssist.copy(
                        statusMessage = "No Cash Out button detected yet — tap Pin Spot first.",
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            val tapped = tapAviatorCashOutSuspend(tab.id, targetPair.first, targetPair.second)
            _uiState.update { cur ->
                cur.copy(
                    aviatorAssist = cur.aviatorAssist.copy(
                        lastTapNormX = if (tapped) targetPair.first else cur.aviatorAssist.lastTapNormX,
                        lastTapNormY = if (tapped) targetPair.second else cur.aviatorAssist.lastTapNormY,
                        triggerCountThisSession = if (tapped) cur.aviatorAssist.triggerCountThisSession + 1 else cur.aviatorAssist.triggerCountThisSession,
                        statusMessage = if (tapped) {
                            "Manual Cash Out tap dispatched!"
                        } else {
                            "Unable to dispatch tap on current tab."
                        },
                    ),
                )
            }
        }
    }

    private suspend fun scanAviatorWebDomSuspend(tabId: String): AviatorWebDomSnapshot =
        suspendCancellableCoroutine { cont ->
            webViewPool.scanAviatorWebDom(tabId) { snap ->
                if (cont.isActive) cont.resume(snap)
            }
        }

    private suspend fun tapAviatorCashOutSuspend(tabId: String, normX: Float, normY: Float): Boolean =
        suspendCancellableCoroutine { cont ->
            webViewPool.tapAviatorCashOut(tabId, normX, normY) { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }

    override fun onCleared() {
        tradeAutoPilotJob?.cancel()
        pendingOutcomeJob?.cancel()
        autonomousAgentJob?.cancel()
        aviatorAssistJob?.cancel()
        unlockedVaultKey = null
        sessionMonitorSyncService?.stop()
        LocalAviatorServer.stopServer()
        dismissPopupWebView()
        exitFullscreenVideo()
        webViewPool.releaseAllViewsPreservingSession()
        super.onCleared()
    }
}
