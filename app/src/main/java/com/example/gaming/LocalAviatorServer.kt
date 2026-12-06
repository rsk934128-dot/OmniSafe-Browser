package com.example.gaming

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class AviatorRoundPhase {
    OFFLINE,
    BETTING,
    PAUSED,
    FLYING,
    CRASHED,
}

enum class DcCashOutSignal(
    val label: String,
    val description: String,
) {
    WAIT("Standby", "Preparing next Wave & DC window"),
    CLIMBING("Building Wave", "Early ascent — let multiplier build"),
    SAFE_WINDOW("Safe Wave Zone", "Stable Wave & DC slope — good cash-out band"),
    CASH_OUT_NOW("CASH OUT NOW!", "Wave peak & DC ceiling reached — cash out immediately!"),
    HIGH_RISK("High Volatility", "Beyond DC safe ceiling — crash risk rising"),
    CRASHED("Flew Away", "Round crashed — preparing next takeoff"),
    STOPPED("Game OFF", "Stopped manually via game control button"),
}

data class AviatorWaveSample(
    val timeSec: Float,
    val multiplier: Float,
    val waveEnergy: Int,
)

data class AviatorRoundRecord(
    val roundNumber: Int,
    val crashAt: Float,
    val suggestedCashOut: Float,
    val userCashedAt: Float?,
    val profitDelta: Double,
)

data class AviatorServerState(
    val serverRunning: Boolean = false,
    val gameEnabled: Boolean = true,
    val port: Int = 8787,
    val endpointUrl: String = "http://127.0.0.1:8787",
    val phase: AviatorRoundPhase = AviatorRoundPhase.OFFLINE,
    val roundNumber: Int = 0,
    val multiplier: Float = 1.00f,
    val suggestedCashOutX: Float = 1.85f,
    val waveEnergy: Int = 0,
    val dcSignal: DcCashOutSignal = DcCashOutSignal.WAIT,
    val countdownMs: Long = 0L,
    val balance: Double = 10_000.0,
    val activeBet: Double = 0.0,
    val autoCashOutX: Float = 2.00f,
    val waveAutoCashOut: Boolean = true,
    val cashedOutAt: Float? = null,
    val lastPayout: Double = 0.0,
    val statusNote: String = "Tap Start Server to launch your local Wave & DC gaming node.",
    val wavePoints: List<AviatorWaveSample> = emptyList(),
    val history: List<AviatorRoundRecord> = emptyList(),
)

/**
 * Pure Wave & Decision Controller (DC) crash calculation helpers for the local sandbox Aviator engine.
 * Designed strictly for virtual demo credits on our local 127.0.0.1 gaming server.
 */
object AviatorWaveDcEngine {

    private const val GROWTH_RATE = 0.125f

    fun multiplierAtElapsed(elapsedSec: Float): Float {
        if (elapsedSec <= 0f) return 1.00f
        val raw = exp((GROWTH_RATE * elapsedSec).toDouble()).toFloat()
        return ((raw * 100f).roundToInt() / 100f).coerceAtLeast(1.00f)
    }

    /**
     * Generates a crash point in [1.14x .. 18.00x] plus the DC safe Wave cash-out window.
     */
    fun generateRoundEnvelope(random: Random = Random.Default): Pair<Float, Float> {
        val u = random.nextDouble().coerceIn(0.02, 0.992)
        val rawCrash = (1.08 / (1.0 - u * 0.91)).toFloat().coerceIn(1.14f, 18.00f)
        val crashAt = ((rawCrash * 100f).roundToInt() / 100f)
        // DC Wave optimal target stays below crashAt on standard flights so Wave signals give a clean exit window
        val ratio = (0.72f + random.nextFloat() * 0.14f).coerceIn(0.68f, 0.87f)
        val suggested = ((crashAt * ratio).coerceAtLeast(1.12f) * 100f).roundToInt() / 100f
        val safeTarget = if (suggested >= crashAt) {
            ((crashAt * 0.85f).coerceAtLeast(1.08f) * 100f).roundToInt() / 100f
        } else {
            suggested
        }
        return crashAt to safeTarget
    }

    /**
     * Evaluates instantaneous Wave Energy [0..100] and DC Cash-Out Signal for a flying multiplier.
     */
    fun evaluateWaveAndDc(
        elapsedSec: Float,
        currentMultiplier: Float,
        suggestedCashOutX: Float,
    ): Pair<Int, DcCashOutSignal> {
        val harmonic = sin((elapsedSec * 2.4).toDouble()).toFloat() * 8f
        val progress = if (suggestedCashOutX > 1.05f) {
            ((currentMultiplier - 1.0f) / (suggestedCashOutX - 1.0f)).coerceIn(0f, 1.35f)
        } else {
            1.0f
        }
        val baseEnergy = when {
            progress < 0.45f -> 48f + progress * 65f
            progress <= 1.02f -> 78f + (1f - kotlin.math.abs(progress - 0.88f)) * 20f
            else -> 94f - (progress - 1.02f) * 120f
        }
        val waveEnergy = (baseEnergy + harmonic).roundToInt().coerceIn(8, 100)

        val signal = when {
            currentMultiplier < 1.18f && currentMultiplier < suggestedCashOutX * 0.72f ->
                DcCashOutSignal.CLIMBING
            currentMultiplier < suggestedCashOutX * 0.90f ->
                DcCashOutSignal.SAFE_WINDOW
            currentMultiplier <= suggestedCashOutX * 1.12f ->
                DcCashOutSignal.CASH_OUT_NOW
            else ->
                DcCashOutSignal.HIGH_RISK
        }
        return waveEnergy to signal
    }

    fun shouldAutoCashOut(
        currentMultiplier: Float,
        autoCashOutX: Float,
        waveAutoCashOut: Boolean,
        dcSignal: DcCashOutSignal,
    ): Boolean {
        if (autoCashOutX >= 1.05f && currentMultiplier >= autoCashOutX) return true
        return waveAutoCashOut && dcSignal == DcCashOutSignal.CASH_OUT_NOW
    }
}

/**
 * Embedded local HTTP server (`127.0.0.1`) running the Aviator Wave & DC gaming simulation.
 * Can be started and turned completely OFF at any moment via button controls.
 */
object LocalAviatorServer {

    private const val DEFAULT_PORT = 8787
    private const val BETTING_DURATION_MS = 3800L
    private const val CRASHED_DURATION_MS = 2200L
    private const val FLIGHT_TICK_MS = 80L

    private val lock = Any()
    private val _state = MutableStateFlow(AviatorServerState())
    val state: StateFlow<AviatorServerState> = _state.asStateFlow()

    private var serverScope: CoroutineScope? = null
    private var gameLoopJob: Job? = null
    private var acceptJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private val clientExecutor = Executors.newCachedThreadPool()

    @Volatile
    private var currentCrashTargetX: Float = 2.40f
    private var flightStartMs: Long = 0L

    fun isServerUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val st = _state.value
        if (!st.serverRunning) return false
        val portStr = ":${st.port}"
        return url.startsWith("http://127.0.0.1$portStr", ignoreCase = true) ||
            url.startsWith("http://localhost$portStr", ignoreCase = true)
    }

    fun startServer(preferredPort: Int = DEFAULT_PORT): AviatorServerState {
        synchronized(lock) {
            if (_state.value.serverRunning && serverSocket != null && !serverSocket!!.isClosed) {
                if (!_state.value.gameEnabled) {
                    resumeGameLocked()
                }
                return _state.value
            }

            val boundSocket = bindLoopbackSocket(preferredPort)
            serverSocket = boundSocket
            val actualPort = boundSocket.localPort
            val endpoint = "http://127.0.0.1:$actualPort"

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            serverScope = scope

            _state.update {
                it.copy(
                    serverRunning = true,
                    gameEnabled = true,
                    port = actualPort,
                    endpointUrl = endpoint,
                    phase = AviatorRoundPhase.BETTING,
                    countdownMs = BETTING_DURATION_MS,
                    multiplier = 1.00f,
                    dcSignal = DcCashOutSignal.WAIT,
                    waveEnergy = 0,
                    wavePoints = emptyList(),
                    statusNote = "Local gaming server running on $endpoint",
                )
            }

            acceptJob = scope.launch { acceptConnectionsLoop(boundSocket) }
            gameLoopJob = scope.launch { runGameLoop() }
            return _state.value
        }
    }

    fun stopServer() {
        synchronized(lock) {
            val st = _state.value
            val refund = if (st.activeBet > 0.0 && st.cashedOutAt == null && st.phase != AviatorRoundPhase.CRASHED) {
                st.activeBet
            } else {
                0.0
            }
            gameLoopJob?.cancel()
            gameLoopJob = null
            acceptJob?.cancel()
            acceptJob = null
            runCatching { serverSocket?.close() }
            serverSocket = null
            serverScope = null

            _state.update {
                it.copy(
                    serverRunning = false,
                    gameEnabled = false,
                    phase = AviatorRoundPhase.OFFLINE,
                    multiplier = 1.00f,
                    waveEnergy = 0,
                    dcSignal = DcCashOutSignal.STOPPED,
                    balance = it.balance + refund,
                    activeBet = 0.0,
                    cashedOutAt = null,
                    countdownMs = 0L,
                    wavePoints = emptyList(),
                    statusNote = "Local gaming server turned OFF.",
                )
            }
        }
    }

    fun setGameEnabled(enabled: Boolean) {
        synchronized(lock) {
            if (!_state.value.serverRunning) {
                if (enabled) startServer()
                return
            }
            if (enabled) {
                resumeGameLocked()
            } else {
                pauseGameLocked()
            }
        }
    }

    private fun resumeGameLocked() {
        _state.update {
            it.copy(
                gameEnabled = true,
                phase = AviatorRoundPhase.BETTING,
                countdownMs = BETTING_DURATION_MS,
                multiplier = 1.00f,
                dcSignal = DcCashOutSignal.WAIT,
                waveEnergy = 0,
                wavePoints = emptyList(),
                statusNote = "Game resumed — ready for takeoff.",
            )
        }
    }

    private fun pauseGameLocked() {
        val st = _state.value
        val refund = if (st.activeBet > 0.0 && st.cashedOutAt == null && st.phase != AviatorRoundPhase.CRASHED) {
            st.activeBet
        } else {
            0.0
        }
        _state.update {
            it.copy(
                gameEnabled = false,
                phase = AviatorRoundPhase.PAUSED,
                balance = it.balance + refund,
                activeBet = 0.0,
                cashedOutAt = null,
                dcSignal = DcCashOutSignal.STOPPED,
                countdownMs = 0L,
                statusNote = "Game turned OFF by user button.",
            )
        }
    }

    fun placeBet(
        amount: Double,
        autoCashOutX: Float? = null,
        waveAutoCashOut: Boolean? = null,
    ): AviatorServerState {
        synchronized(lock) {
            val st = _state.value
            if (!st.serverRunning) return st
            if (!st.gameEnabled) {
                resumeGameLocked()
            }
            val current = _state.value
            val cleanAuto = (autoCashOutX ?: current.autoCashOutX).coerceIn(1.05f, 50.0f)
            val cleanWaveAuto = waveAutoCashOut ?: current.waveAutoCashOut

            if (current.activeBet > 0.0 || current.balance < amount || amount <= 0.0) {
                _state.update {
                    it.copy(
                        autoCashOutX = cleanAuto,
                        waveAutoCashOut = cleanWaveAuto,
                    )
                }
                return _state.value
            }

            if (current.phase == AviatorRoundPhase.BETTING || current.phase == AviatorRoundPhase.CRASHED) {
                _state.update {
                    it.copy(
                        balance = it.balance - amount,
                        activeBet = amount,
                        cashedOutAt = null,
                        lastPayout = 0.0,
                        autoCashOutX = cleanAuto,
                        waveAutoCashOut = cleanWaveAuto,
                        statusNote = "Bet placed: ${amount.toInt()} CR • Wave Auto ${if (cleanWaveAuto) "ON" else "OFF"}",
                    )
                }
            }
            return _state.value
        }
    }

    fun cashOutNow(): AviatorServerState {
        synchronized(lock) {
            val st = _state.value
            if (!st.serverRunning || !st.gameEnabled || st.phase != AviatorRoundPhase.FLYING) return st
            if (st.activeBet <= 0.0 || st.cashedOutAt != null) return st
            val mult = st.multiplier.coerceAtLeast(1.00f)
            val payout = ((st.activeBet * mult) * 100.0).roundToInt() / 100.0
            _state.update {
                it.copy(
                    balance = it.balance + payout,
                    cashedOutAt = mult,
                    lastPayout = payout,
                    statusNote = "Cashed out @ ${"%.2f".format(mult)}x (+${payout.toInt()} CR)",
                )
            }
            return _state.value
        }
    }

    fun updateSettings(autoCashOutX: Float, waveAutoCashOut: Boolean): AviatorServerState {
        synchronized(lock) {
            _state.update {
                it.copy(
                    autoCashOutX = autoCashOutX.coerceIn(1.05f, 50.0f),
                    waveAutoCashOut = waveAutoCashOut,
                )
            }
            return _state.value
        }
    }

    fun resetDemoBalance(): AviatorServerState {
        synchronized(lock) {
            _state.update {
                it.copy(
                    balance = 10_000.0,
                    statusNote = "Virtual demo balance reset to 10,000 CR.",
                )
            }
            return _state.value
        }
    }

    private suspend fun runGameLoop() {
        while (serverScope?.isActive == true && _state.value.serverRunning) {
            if (!_state.value.gameEnabled) {
                delay(150L)
                continue
            }

            // Phase 1: BETTING countdown
            var remaining = BETTING_DURATION_MS
            val (crashAt, suggestedX) = AviatorWaveDcEngine.generateRoundEnvelope()
            val nextRound = _state.value.roundNumber + 1
            synchronized(lock) {
                currentCrashTargetX = crashAt
                _state.update {
                    it.copy(
                        phase = AviatorRoundPhase.BETTING,
                        roundNumber = nextRound,
                        multiplier = 1.00f,
                        suggestedCashOutX = suggestedX,
                        waveEnergy = 20,
                        dcSignal = DcCashOutSignal.WAIT,
                        countdownMs = remaining,
                        cashedOutAt = null,
                        lastPayout = 0.0,
                        wavePoints = listOf(AviatorWaveSample(0f, 1.00f, 20)),
                        statusNote = "Place bet — DC safe zone projected near ${"%.2f".format(suggestedX)}x",
                    )
                }
            }
            while (remaining > 0L && _state.value.serverRunning && _state.value.gameEnabled) {
                delay(100L)
                remaining = (remaining - 100L).coerceAtLeast(0L)
                _state.update { it.copy(countdownMs = remaining) }
            }
            if (!_state.value.serverRunning || !_state.value.gameEnabled) continue

            // Phase 2: FLYING
            flightStartMs = System.currentTimeMillis()
            _state.update {
                it.copy(
                    phase = AviatorRoundPhase.FLYING,
                    countdownMs = 0L,
                    dcSignal = DcCashOutSignal.CLIMBING,
                    statusNote = "Plane climbing — watch Wave & DC Cash-Out signal",
                )
            }

            while (_state.value.serverRunning && _state.value.gameEnabled) {
                delay(FLIGHT_TICK_MS)
                if (!_state.value.serverRunning || !_state.value.gameEnabled) break
                val elapsedSec = ((System.currentTimeMillis() - flightStartMs) / 1000f).coerceAtLeast(0f)
                val mult = AviatorWaveDcEngine.multiplierAtElapsed(elapsedSec)
                if (mult >= currentCrashTargetX) {
                    handleCrash(currentCrashTargetX)
                    break
                }
                val (waveEnergy, dcSignal) = AviatorWaveDcEngine.evaluateWaveAndDc(
                    elapsedSec = elapsedSec,
                    currentMultiplier = mult,
                    suggestedCashOutX = suggestedX,
                )
                synchronized(lock) {
                    val current = _state.value
                    var nextBalance = current.balance
                    var nextCashed = current.cashedOutAt
                    var nextPayout = current.lastPayout
                    var nextNote = current.statusNote

                    if (current.activeBet > 0.0 && current.cashedOutAt == null &&
                        AviatorWaveDcEngine.shouldAutoCashOut(
                            currentMultiplier = mult,
                            autoCashOutX = current.autoCashOutX,
                            waveAutoCashOut = current.waveAutoCashOut,
                            dcSignal = dcSignal,
                        )
                    ) {
                        nextCashed = mult
                        nextPayout = ((current.activeBet * mult) * 100.0).roundToInt() / 100.0
                        nextBalance += nextPayout
                        nextNote = "Auto Cashed @ ${"%.2f".format(mult)}x (+${nextPayout.toInt()} CR)"
                    }

                    val updatedPoints = (current.wavePoints + AviatorWaveSample(elapsedSec, mult, waveEnergy))
                        .takeLast(80)
                    _state.update {
                        it.copy(
                            multiplier = mult,
                            waveEnergy = waveEnergy,
                            dcSignal = dcSignal,
                            balance = nextBalance,
                            cashedOutAt = nextCashed,
                            lastPayout = nextPayout,
                            wavePoints = updatedPoints,
                            statusNote = nextNote,
                        )
                    }
                }
            }

            if (_state.value.serverRunning && _state.value.gameEnabled) {
                delay(CRASHED_DURATION_MS)
            }
        }
    }

    private fun handleCrash(crashMultiplier: Float) {
        synchronized(lock) {
            val st = _state.value
            if (!st.serverRunning || !st.gameEnabled) return
            val profit = if (st.activeBet > 0.0) {
                if (st.cashedOutAt != null) st.lastPayout - st.activeBet else -st.activeBet
            } else {
                0.0
            }
            val record = AviatorRoundRecord(
                roundNumber = st.roundNumber,
                crashAt = crashMultiplier,
                suggestedCashOut = st.suggestedCashOutX,
                userCashedAt = st.cashedOutAt,
                profitDelta = profit,
            )
            _state.update {
                it.copy(
                    phase = AviatorRoundPhase.CRASHED,
                    multiplier = crashMultiplier,
                    dcSignal = DcCashOutSignal.CRASHED,
                    waveEnergy = 0,
                    activeBet = 0.0,
                    history = (listOf(record) + it.history).take(20),
                    statusNote = "Flew away @ ${"%.2f".format(crashMultiplier)}x",
                )
            }
        }
    }

    private fun bindLoopbackSocket(preferredPort: Int): ServerSocket {
        val loopback = InetAddress.getByName("127.0.0.1")
        return runCatching {
            ServerSocket(preferredPort, 32, loopback)
        }.getOrElse {
            ServerSocket(0, 32, loopback)
        }
    }

    private fun acceptConnectionsLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: break
            clientExecutor.execute {
                handleHttpClient(client)
            }
        }
    }

    private fun handleHttpClient(client: Socket) {
        client.use { sock ->
            runCatching {
                sock.soTimeout = 4000
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val rawPath = parts[1].substringBefore('?')

                var contentLength = 0
                while (true) {
                    val headerLine = reader.readLine() ?: break
                    if (headerLine.isEmpty()) break
                    if (headerLine.startsWith("Content-Length:", ignoreCase = true)) {
                        contentLength = headerLine.substringAfter(':').trim().toIntOrNull() ?: 0
                    }
                }

                val bodyText = if (contentLength in 1..65536) {
                    val buf = CharArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = reader.read(buf, read, contentLength - read)
                        if (n <= 0) break
                        read += n
                    }
                    String(buf, 0, read)
                } else {
                    ""
                }

                val out = sock.getOutputStream()
                when {
                    method == "GET" && (rawPath == "/" || rawPath == "/index.html") -> {
                        writeHttpResponse(
                            out = out,
                            status = "200 OK",
                            contentType = "text/html; charset=utf-8",
                            body = LocalAviatorWebAssets.buildIndexHtml(),
                        )
                    }
                    method == "GET" && rawPath == "/api/state" -> {
                        writeHttpResponse(
                            out = out,
                            status = "200 OK",
                            contentType = "application/json; charset=utf-8",
                            body = stateToJson(_state.value),
                        )
                    }
                    method == "POST" && rawPath == "/api/bet" -> {
                        val amount = extractJsonNumber(bodyText, "amount") ?: 100.0
                        val autoX = (extractJsonNumber(bodyText, "autoCashOutX") ?: _state.value.autoCashOutX.toDouble()).toFloat()
                        val waveAuto = extractJsonBoolean(bodyText, "waveAutoCashOut") ?: _state.value.waveAutoCashOut
                        val updated = placeBet(amount, autoX, waveAuto)
                        writeHttpResponse(out, "200 OK", "application/json; charset=utf-8", stateToJson(updated))
                    }
                    method == "POST" && rawPath == "/api/cashout" -> {
                        val updated = cashOutNow()
                        writeHttpResponse(out, "200 OK", "application/json; charset=utf-8", stateToJson(updated))
                    }
                    method == "POST" && rawPath == "/api/config" -> {
                        val autoX = (extractJsonNumber(bodyText, "autoCashOutX") ?: _state.value.autoCashOutX.toDouble()).toFloat()
                        val waveAuto = extractJsonBoolean(bodyText, "waveAutoCashOut") ?: _state.value.waveAutoCashOut
                        val updated = updateSettings(autoX, waveAuto)
                        writeHttpResponse(out, "200 OK", "application/json; charset=utf-8", stateToJson(updated))
                    }
                    method == "POST" && rawPath == "/api/power" -> {
                        val action = extractJsonString(bodyText, "action").lowercase()
                        when (action) {
                            "stop_game" -> setGameEnabled(false)
                            "start_game" -> setGameEnabled(true)
                            "reset_balance" -> resetDemoBalance()
                            "stop_server" -> {
                                val offSnapshot = _state.value.copy(
                                    serverRunning = false,
                                    gameEnabled = false,
                                    phase = AviatorRoundPhase.OFFLINE,
                                    dcSignal = DcCashOutSignal.STOPPED,
                                )
                                writeHttpResponse(out, "200 OK", "application/json; charset=utf-8", stateToJson(offSnapshot))
                                stopServer()
                                return
                            }
                        }
                        writeHttpResponse(out, "200 OK", "application/json; charset=utf-8", stateToJson(_state.value))
                    }
                    else -> {
                        writeHttpResponse(out, "404 Not Found", "text/plain; charset=utf-8", "Not Found")
                    }
                }
            }
        }
    }

    private fun extractJsonNumber(body: String, key: String): Double? {
        val regex = Regex(""""${Regex.escape(key)}"\s*:\s*(-?\d+(?:\.\d+)?)""")
        return regex.find(body)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
    }

    private fun extractJsonBoolean(body: String, key: String): Boolean? {
        val regex = Regex(""""${Regex.escape(key)}"\s*:\s*(true|false)""", RegexOption.IGNORE_CASE)
        return regex.find(body)?.groupValues?.getOrNull(1)?.lowercase()?.toBooleanStrictOrNull()
    }

    private fun extractJsonString(body: String, key: String): String {
        val regex = Regex(""""${Regex.escape(key)}"\s*:\s*"([^"\\]*)"""")
        return regex.find(body)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun escapeJson(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun writeHttpResponse(
        out: OutputStream,
        status: String,
        contentType: String,
        body: String,
    ) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)
        out.write(headers)
        out.write(bytes)
        out.flush()
    }

    fun stateToJson(st: AviatorServerState): String = buildString(2048) {
        append('{')
        append("\"serverRunning\":").append(st.serverRunning).append(',')
        append("\"gameEnabled\":").append(st.gameEnabled).append(',')
        append("\"port\":").append(st.port).append(',')
        append("\"endpointUrl\":\"").append(escapeJson(st.endpointUrl)).append("\",")
        append("\"phase\":\"").append(st.phase.name).append("\",")
        append("\"roundNumber\":").append(st.roundNumber).append(',')
        append("\"multiplier\":").append(st.multiplier).append(',')
        append("\"suggestedCashOutX\":").append(st.suggestedCashOutX).append(',')
        append("\"waveEnergy\":").append(st.waveEnergy).append(',')
        append("\"dcSignal\":\"").append(st.dcSignal.name).append("\",")
        append("\"dcSignalLabel\":\"").append(escapeJson(st.dcSignal.label)).append("\",")
        append("\"countdownMs\":").append(st.countdownMs).append(',')
        append("\"balance\":").append(st.balance).append(',')
        append("\"activeBet\":").append(st.activeBet).append(',')
        append("\"autoCashOutX\":").append(st.autoCashOutX).append(',')
        append("\"waveAutoCashOut\":").append(st.waveAutoCashOut).append(',')
        append("\"cashedOutAt\":").append(st.cashedOutAt?.toString() ?: "null").append(',')
        append("\"lastPayout\":").append(st.lastPayout).append(',')
        append("\"statusNote\":\"").append(escapeJson(st.statusNote)).append("\",")

        append("\"wavePoints\":[")
        st.wavePoints.forEachIndexed { idx, pt ->
            if (idx > 0) append(',')
            append("{\"t\":").append(pt.timeSec)
                .append(",\"m\":").append(pt.multiplier)
                .append(",\"w\":").append(pt.waveEnergy)
                .append('}')
        }
        append("],")

        append("\"history\":[")
        st.history.forEachIndexed { idx, rec ->
            if (idx > 0) append(',')
            append("{\"roundNumber\":").append(rec.roundNumber)
                .append(",\"crashAt\":").append(rec.crashAt)
                .append(",\"suggestedCashOut\":").append(rec.suggestedCashOut)
                .append('}')
        }
        append(']')
        append('}')
    }
}
