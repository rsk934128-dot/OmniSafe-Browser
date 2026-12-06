package com.example.browser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.example.data.BrowserMode
import com.example.data.ProxyProtocol
import com.example.data.TorAppProvider
import com.example.data.TorProxyState
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

data class TorProxyCandidate(
    val host: String,
    val port: Int,
    val protocol: ProxyProtocol,
    val sourceLabel: String,
) {
    val endpoint: String
        get() = "${protocol.scheme}://$host:$port"
}

data class DiscoveredTorEndpoint(
    val host: String,
    val port: Int,
    val protocol: ProxyProtocol,
    val latencyMs: Long,
    val sourceLabel: String,
    val changedFromPreferred: Boolean,
) {
    val endpoint: String
        get() = "${protocol.scheme}://$host:$port"
}

object TorProxyController {

    private val mainExecutor: Executor = Executor { runnable -> runnable.run() }

    private const val ORBOT_PACKAGE = "org.torproject.android"
    private const val ACTION_START_TOR = "org.torproject.android.intent.action.START"

    fun buildTorProbeCandidates(
        preferredHost: String,
        preferredPort: Int,
        preferredProtocol: ProxyProtocol,
    ): List<TorProxyCandidate> {
        val cleanHost = preferredHost.trim().ifBlank { "127.0.0.1" }
        val cleanPort = preferredPort.coerceIn(1, 65535)
        val raw = buildList {
            add(
                TorProxyCandidate(
                    host = cleanHost,
                    port = cleanPort,
                    protocol = preferredProtocol,
                    sourceLabel = "Configured",
                ),
            )
            add(
                TorProxyCandidate(
                    host = "127.0.0.1",
                    port = 9050,
                    protocol = ProxyProtocol.SOCKS5,
                    sourceLabel = "Orbot / Local Tor SOCKS5",
                ),
            )
            add(
                TorProxyCandidate(
                    host = "127.0.0.1",
                    port = 8118,
                    protocol = ProxyProtocol.HTTP,
                    sourceLabel = "Orbot / Privoxy HTTP",
                ),
            )
            add(
                TorProxyCandidate(
                    host = "127.0.0.1",
                    port = 9150,
                    protocol = ProxyProtocol.SOCKS5,
                    sourceLabel = "Tor Browser SOCKS5",
                ),
            )
            if (cleanHost != "127.0.0.1") {
                add(
                    TorProxyCandidate(
                        host = cleanHost,
                        port = 9050,
                        protocol = ProxyProtocol.SOCKS5,
                        sourceLabel = "Custom Host SOCKS5",
                    ),
                )
                add(
                    TorProxyCandidate(
                        host = cleanHost,
                        port = 8118,
                        protocol = ProxyProtocol.HTTP,
                        sourceLabel = "Custom Host HTTP",
                    ),
                )
            }
        }
        return raw.distinctBy { "${it.host.lowercase()}:${it.port}:${it.protocol.name}" }
    }

    suspend fun applyProxyMode(
        mode: BrowserMode,
        host: String,
        port: Int,
        protocol: ProxyProtocol,
    ): TorProxyState {
        val supported = runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        }.getOrDefault(false)
        if (!supported) {
            return if (mode == BrowserMode.TOR_ONION) {
                TorProxyState.UnsupportedApi("WebView PROXY_OVERRIDE is not supported on this Android WebView version.")
            } else {
                TorProxyState.Inactive
            }
        }

        val controller = runCatching { ProxyController.getInstance() }.getOrElse { err ->
            return if (mode == BrowserMode.TOR_ONION) {
                TorProxyState.UnsupportedApi(err.localizedMessage ?: "WebView ProxyController unavailable.")
            } else {
                TorProxyState.Inactive
            }
        }
        return if (mode == BrowserMode.SURFACE) {
            runCatching {
                suspendCancellableCoroutine { cont ->
                    controller.clearProxyOverride(mainExecutor) {
                        if (cont.isActive) cont.resume(TorProxyState.Inactive)
                    }
                }
            }.getOrDefault(TorProxyState.Inactive)
        } else {
            val endpoint = "${protocol.scheme}://$host:$port"
            val config = ProxyConfig.Builder()
                .addProxyRule(endpoint)
                .addBypassRule("127.0.0.1")
                .addBypassRule("localhost")
                .build()

            runCatching {
                suspendCancellableCoroutine { cont ->
                    controller.setProxyOverride(config, mainExecutor) {
                        if (cont.isActive) {
                            cont.resume(TorProxyState.Checking)
                        }
                    }
                }
            }.onFailure { err ->
                return TorProxyState.UnsupportedApi(
                    err.localizedMessage ?: "Unable to configure WebView Tor proxy.",
                )
            }
            checkProxyReachability(host, port, protocol)
        }
    }

    suspend fun checkProxyReachability(
        host: String,
        port: Int,
        protocol: ProxyProtocol,
        timeoutMs: Int = 1800,
    ): TorProxyState = withContext(Dispatchers.IO) {
        val endpoint = "${protocol.scheme}://$host:$port"
        val startNanos = System.nanoTime()
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            TorProxyState.Connected(endpoint = endpoint, latencyMs = elapsedMs)
        } catch (e: Exception) {
            TorProxyState.Unreachable(
                endpoint = endpoint,
                reason = e.localizedMessage ?: "No local Tor/Orbot daemon listening on $host:$port",
            )
        }
    }

    suspend fun autoDiscoverLocalTorProxy(
        preferredHost: String,
        preferredPort: Int,
        preferredProtocol: ProxyProtocol,
        timeoutMs: Int = 900,
    ): DiscoveredTorEndpoint? = withContext(Dispatchers.IO) {
        val candidates = buildTorProbeCandidates(preferredHost, preferredPort, preferredProtocol)
        val first = candidates.firstOrNull() ?: return@withContext null

        val preferredState = checkProxyReachability(first.host, first.port, first.protocol, timeoutMs)
        if (preferredState is TorProxyState.Connected) {
            return@withContext DiscoveredTorEndpoint(
                host = first.host,
                port = first.port,
                protocol = first.protocol,
                latencyMs = preferredState.latencyMs,
                sourceLabel = first.sourceLabel,
                changedFromPreferred = false,
            )
        }

        val others = candidates.drop(1)
        if (others.isEmpty()) return@withContext null

        val results = coroutineScope {
            others.map { candidate ->
                async {
                    val state = checkProxyReachability(
                        host = candidate.host,
                        port = candidate.port,
                        protocol = candidate.protocol,
                        timeoutMs = timeoutMs,
                    )
                    if (state is TorProxyState.Connected) {
                        DiscoveredTorEndpoint(
                            host = candidate.host,
                            port = candidate.port,
                            protocol = candidate.protocol,
                            latencyMs = state.latencyMs,
                            sourceLabel = candidate.sourceLabel,
                            changedFromPreferred = true,
                        )
                    } else {
                        null
                    }
                }
            }.awaitAll()
        }
        results.filterNotNull().minByOrNull { it.latencyMs }
    }

    fun detectInstalledTorProvider(context: Context): TorAppProvider? {
        val pm = context.packageManager
        return TorAppProvider.entries.firstOrNull { provider ->
            isPackageInstalled(pm, provider.packageName)
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false) || runCatching {
            pm.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    fun isOrbotInstalled(context: Context): Boolean {
        return isPackageInstalled(context.packageManager, ORBOT_PACKAGE)
    }

    fun sendSilentTorStartBroadcast(
        context: Context,
        provider: TorAppProvider? = detectInstalledTorProvider(context),
    ): Boolean {
        val target = provider ?: return false
        if (!target.supportsSilentStartBroadcast) return false
        val startIntent = Intent(ACTION_START_TOR).apply {
            setPackage(target.packageName)
            putExtra("org.torproject.android.intent.extra.PACKAGE_NAME", context.packageName)
        }
        return runCatching {
            context.sendBroadcast(startIntent)
            true
        }.getOrDefault(false)
    }

    fun openInstalledTorProvider(
        context: Context,
        provider: TorAppProvider? = detectInstalledTorProvider(context),
    ): Boolean {
        val target = provider ?: return openInstallOrbotStore(context)
        if (target.supportsSilentStartBroadcast) {
            sendSilentTorStartBroadcast(context, target)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(target.packageName)
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }.isSuccess
        } else {
            openInstallOrbotStore(context)
        }
    }

    fun openInstallOrbotStore(context: Context): Boolean {
        val uris = listOf(
            "market://details?id=$ORBOT_PACKAGE",
            "https://play.google.com/store/apps/details?id=$ORBOT_PACKAGE",
            "https://guardianproject.info/apps/org.torproject.android/",
        )
        for (rawUri in uris) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    fun requestOrbotStart(context: Context): Boolean {
        val provider = detectInstalledTorProvider(context)
        if (provider == null) {
            return openInstallOrbotStore(context)
        }
        val broadcastSent = sendSilentTorStartBroadcast(context, provider)
        val launched = openInstalledTorProvider(context, provider)
        return broadcastSent || launched
    }

    fun launchOrbot(context: Context): Boolean {
        return openInstalledTorProvider(context)
    }
}

object TorOnboardingPolicy {
    fun resolveStepAfterDiscovery(
        discovered: DiscoveredTorEndpoint?,
        installedProvider: TorAppProvider?,
        silentPollExhausted: Boolean = false,
    ): com.example.data.TorOnboardingStep {
        return when {
            discovered != null -> com.example.data.TorOnboardingStep.READY
            installedProvider == null -> com.example.data.TorOnboardingStep.TOR_APP_NOT_INSTALLED
            installedProvider.supportsSilentStartBroadcast && !silentPollExhausted ->
                com.example.data.TorOnboardingStep.STARTING_TOR_DAEMON
            else -> com.example.data.TorOnboardingStep.AWAITING_TOR_APP_START
        }
    }
}
