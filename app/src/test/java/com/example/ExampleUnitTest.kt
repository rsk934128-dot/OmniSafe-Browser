package com.example

import com.example.browser.DetectedTradeButton
import com.example.browser.DownloadFileHelper
import com.example.browser.OnDeviceTradeSignalEngine
import com.example.browser.PrivacyScripts
import com.example.browser.TradeDecision
import com.example.browser.TradeDomSnapshot
import com.example.browser.TradeLearningEngine
import com.example.browser.TradeLearningProfile
import com.example.browser.TradeOutcome
import com.example.browser.TradePilotHelper
import com.example.browser.TradeSignalDecision
import com.example.browser.WebsiteLogoCache
import com.example.data.DownloadEntity
import com.example.data.repository.GeminiPersonalRestClient
import com.example.data.repository.GeminiShieldRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun extractNormalizedHost_stripsWwwAndIgnoresInternalSchemes() {
        assertEquals("youtube.com", WebsiteLogoCache.extractNormalizedHost("https://www.YouTube.com/watch?v=123"))
        assertEquals("m.youtube.com", WebsiteLogoCache.extractNormalizedHost("https://m.youtube.com/feed"))
        assertNull(WebsiteLogoCache.extractNormalizedHost("about:start"))
        assertNull(WebsiteLogoCache.extractNormalizedHost("javascript:void(0)"))
        assertNull(WebsiteLogoCache.extractNormalizedHost(""))
    }

    @Test
    fun extractRootHost_handlesSubdomainsAndCountryTlds() {
        assertEquals("wikipedia.org", WebsiteLogoCache.extractRootHost("en.m.wikipedia.org"))
        assertEquals("youtube.com", WebsiteLogoCache.extractRootHost("m.youtube.com"))
        assertEquals("bbc.co.uk", WebsiteLogoCache.extractRootHost("news.bbc.co.uk"))
        assertEquals("github.com", WebsiteLogoCache.extractRootHost("github.com"))
    }

    @Test
    fun buildFaviconCandidateUrls_blocksOnionLocalhostAndTorModeFetch() {
        val onionUrl = "http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion/"
        assertTrue(WebsiteLogoCache.isOnionHostOrUrl(onionUrl))
        assertTrue(WebsiteLogoCache.buildFaviconCandidateUrls(onionUrl, allowNetworkFetch = true).isEmpty())
        assertTrue(WebsiteLogoCache.buildFaviconCandidateUrls("https://localhost:8080/app", allowNetworkFetch = true).isEmpty())
        assertTrue(WebsiteLogoCache.buildFaviconCandidateUrls("http://127.0.0.1:9050", allowNetworkFetch = true).isEmpty())
        assertTrue(WebsiteLogoCache.buildFaviconCandidateUrls("https://github.com", allowNetworkFetch = false).isEmpty())
    }

    @Test
    fun buildFaviconCandidateUrls_buildsHighResAndDirectFallbacksForSurfaceUrls() {
        val candidates = WebsiteLogoCache.buildFaviconCandidateUrls(
            url = "https://m.youtube.com/watch?v=abc",
            allowNetworkFetch = true,
        )
        assertTrue(candidates.any { it.contains("google.com/s2/favicons") && it.contains("sz=128") })
        assertTrue(candidates.any { it.contains("icons.duckduckgo.com/ip3/m.youtube.com.ico") })
        assertTrue(candidates.any { it == "https://m.youtube.com/apple-touch-icon.png" })
        assertTrue(candidates.any { it == "https://m.youtube.com/favicon.ico" })
        assertTrue(candidates.any { it.contains("domain=youtube.com") })
    }

    @Test
    fun parseHtmlIconUrls_prioritizesAppleTouchAndPngAndSkipsOnionOrData() {
        val html = """
            <html><head>
              <link rel="shortcut icon" href="/favicon.ico">
              <link rel="icon" type="image/png" href="/assets/logo-192.png">
              <link rel="apple-touch-icon" href="https://cdn.example.com/apple-icon.png">
              <link rel="icon" href="data:image/png;base64,AAA">
              <link rel="icon" href="http://hidden123456.onion/icon.png">
            </head></html>
        """.trimIndent()
        val parsed = WebsiteLogoCache.parseHtmlIconUrls(html, "https://example.com/home")
        assertEquals(
            listOf(
                "https://cdn.example.com/apple-icon.png",
                "https://example.com/assets/logo-192.png",
                "https://example.com/favicon.ico",
            ),
            parsed,
        )
        assertFalse(parsed.any { it.contains(".onion") || it.startsWith("data:") })
    }

    @Test
    fun buildDiskFileName_isDeterministicPngSha256() {
        val a = WebsiteLogoCache.buildDiskFileName("youtube.com")
        val b = WebsiteLogoCache.buildDiskFileName("youtube.com")
        val c = WebsiteLogoCache.buildDiskFileName("github.com")
        assertEquals(a, b)
        assertTrue(a.endsWith(".png"))
        assertTrue(a != c)
    }

    @Test
    fun privacyScripts_protectYouTubeShortsFromConcurrentResumeAndGuardHooksOnce() {
        val script = PrivacyScripts.buildHardeningScript(
            seed = "SHORTS99",
            enableWebRtcGuard = true,
            enableFingerprintRandomization = true,
            enableCosmeticAdBlock = true,
            enablePopupGuard = true,
            enableBackgroundMediaPlayback = true,
        )
        assertTrue(script.contains("__osWebRtcGuardInstalled"))
        assertTrue(script.contains("__osFingerprintGuardInstalled"))
        assertTrue(script.contains("OnionShield Virtual GPU (SHORTS99)"))
        assertTrue(script.contains("WebGL2RenderingContext"))
        assertTrue(script.contains("isShortsRoute"))
        assertTrue(script.contains("isElementInViewport"))
        assertTrue(script.contains("visibleMediaArea"))
        assertTrue(script.contains("__osSetAppBackground"))
        assertTrue(script.contains("ytm-reel-player-overlay-renderer"))
        assertTrue(script.contains("if (/^\\/shorts(\\/|$)/i.test(location.pathname || ''))"))

        val blobScript = PrivacyScripts.buildBlobDownloadHelperScript()
        assertTrue(blobScript.contains("__osBlobDownloadHelperInstalled"))
        assertTrue(blobScript.contains("__osPeekBlobHint"))
        assertTrue(blobScript.contains("__osFetchBlobForDownload"))
        assertTrue(blobScript.contains("OnionShieldDownloadBridge"))

        val webGlGuardScript = PrivacyScripts.buildWebGlMipmapGuardScript()
        assertTrue(webGlGuardScript.contains("__osWebGlMipmapGuardInstalled"))
        assertTrue(webGlGuardScript.contains("generateMipmap"))
        assertTrue(webGlGuardScript.contains("texStorage2D"))
        assertTrue(webGlGuardScript.contains("UNSUPPORTED_MIPMAP_FORMATS"))
    }

    @Test
    fun downloadFileHelper_replacesUuidBlobNamesAndSanitizesDispositions() {
        assertTrue(DownloadFileHelper.isUuidLikeName("760cb5e9-3e14-43c3-a130-fd1234567890"))
        assertTrue(DownloadFileHelper.isUuidLikeName("760cb5e9-3e14-43c3-a130-fd1234567890.bin"))
        assertFalse(DownloadFileHelper.isUuidLikeName("NetPulse-WiFi-v1.0.1-debug.apk"))

        assertEquals(
            "download_export.zip",
            DownloadFileHelper.resolveDownloadFileName(
                rawGuessedName = "760cb5e9-3e14-43c3-a130-fd1234567890.bin",
                url = "blob:https://example.com/760cb5e9-3e14-43c3-a130-fd1234567890",
                contentDisposition = null,
                mimeType = "application/zip",
            ),
        )
        assertEquals(
            "my app build.apk",
            DownloadFileHelper.resolveDownloadFileName(
                rawGuessedName = "download.bin",
                url = "https://github.com/org/repo/releases/download/v1/app.apk",
                contentDisposition = "attachment; filename*=UTF-8''my%20app%20build.apk",
                mimeType = "application/vnd.android.package-archive",
            ),
        )
        assertEquals(
            "report_2026_.pdf",
            DownloadFileHelper.sanitizeFileName("report:2026?.pdf"),
        )
    }

    @Test
    fun downloadFileHelper_formatsSizesAndExplainsFailuresClearly() {
        assertEquals("", DownloadFileHelper.formatByteSize(0L))
        assertEquals("512 B", DownloadFileHelper.formatByteSize(512L))
        assertEquals("250 KB", DownloadFileHelper.formatByteSize(250 * 1024L))
        assertEquals("14.5 MB", DownloadFileHelper.formatByteSize((14.5 * 1024 * 1024).toLong()))

        val uuidFailed = DownloadEntity(
            id = 1L,
            fileName = "760cb5e9-3e14-43c3-a130-fd1234567890",
            url = "blob:https://example.com/760cb5e9-3e14-43c3-a130-fd1234567890",
            mimeType = "application/octet-stream",
            status = "FAILED",
        )
        val blobReason = DownloadFileHelper.describeFailureReason(uuidFailed, null)
        assertTrue(blobReason!!.contains("blob", ignoreCase = true))

        val completed = uuidFailed.copy(status = "COMPLETED", fileName = "app.apk")
        assertNull(DownloadFileHelper.describeFailureReason(completed, null))
    }

    @Test
    fun tradePilotHelper_parsesDomButtonsAndResolvesClickTargetsSafely() {
        val rawEvalJson = "\"[{\\\"action\\\":\\\"SELL\\\",\\\"label\\\":\\\"SELL 86%\\\",\\\"normX\\\":0.28,\\\"normY\\\":0.88,\\\"widthRatio\\\":0.42,\\\"heightRatio\\\":0.09,\\\"enabled\\\":true},{\\\"action\\\":\\\"BUY\\\",\\\"label\\\":\\\"BUY 86%\\\",\\\"normX\\\":0.72,\\\"normY\\\":0.88,\\\"widthRatio\\\":0.42,\\\"heightRatio\\\":0.09,\\\"enabled\\\":true}]\""
        val parsed = TradePilotHelper.parseDetectedButtonsJson(rawEvalJson)
        assertEquals(2, parsed.size)
        assertEquals("SELL", parsed[0].action)
        assertEquals("BUY", parsed[1].action)

        val buyTarget = TradePilotHelper.resolveClickTarget(
            decision = TradeDecision.BUY,
            aiNormX = 0.65f,
            aiNormY = 0.80f,
            domButtons = parsed,
        )
        assertNotNull(buyTarget)
        assertEquals("DOM", buyTarget!!.source)
        assertEquals(0.72f, buyTarget.normX, 0.001f)
        assertEquals(0.88f, buyTarget.normY, 0.001f)

        val canvasFallbackTarget = TradePilotHelper.resolveClickTarget(
            decision = TradeDecision.SELL,
            aiNormX = 0.25f,
            aiNormY = 0.87f,
            domButtons = emptyList(),
        )
        assertNotNull(canvasFallbackTarget)
        assertEquals("VISION", canvasFallbackTarget!!.source)
        assertEquals(0.25f, canvasFallbackTarget.normX, 0.001f)

        assertNull(
            TradePilotHelper.resolveClickTarget(
                decision = TradeDecision.HOLD,
                aiNormX = 0.5f,
                aiNormY = 0.5f,
                domButtons = parsed,
            ),
        )
    }

    @Test
    fun tradePilot_parsesVisionDecisionAndEnforcesConfidenceThreshold() {
        val sampleJson = """
            {
              "decision": "BUY",
              "confidence": 84,
              "assetName": "EUR / USD (OTC)",
              "accountMode": "DEMO",
              "marketBias": "Strong Uptrend",
              "reasoning": "Higher lows breaking above resistance with upward slope.",
              "targetLabel": "BUY 86%",
              "normalizedX": 0.72,
              "normalizedY": 0.89
            }
        """.trimIndent()
        val parsed = GeminiShieldRepository.parseTradeDecisionJson(sampleJson)
        assertEquals(TradeDecision.BUY, parsed.decision)
        assertEquals(84, parsed.confidence)
        assertEquals("EUR / USD (OTC)", parsed.assetName)
        assertEquals("DEMO", parsed.accountMode)
        assertTrue(TradePilotHelper.shouldAutoExecuteClick(parsed, minConfidencePercent = 75))
        assertFalse(TradePilotHelper.shouldAutoExecuteClick(parsed, minConfidencePercent = 90))

        val holdDecision = GeminiShieldRepository.parseTradeDecisionJson(
            """{"decision":"HOLD","confidence":95,"normalizedX":1.4,"normalizedY":-0.2}""",
        )
        assertEquals(TradeDecision.HOLD, holdDecision.decision)
        assertEquals(1.0f, holdDecision.normalizedX, 0.001f)
        assertEquals(0.0f, holdDecision.normalizedY, 0.001f)
        assertFalse(TradePilotHelper.shouldAutoExecuteClick(holdDecision, minConfidencePercent = 50))

        val prompt = GeminiShieldRepository.buildTradeAnalysisPrompt(
            pageUrl = "https://m.expertoption.com",
            domControlsSummary = TradePilotHelper.formatControlsSummary(emptyList()),
            hasTwoFrames = true,
        )
        assertTrue(prompt.contains("https://m.expertoption.com"))
        assertTrue(prompt.contains("BUY or SELL"))
        assertTrue(prompt.contains("FRAME A"))
        assertTrue(prompt.contains("FRAME B"))
        assertTrue(GeminiShieldRepository.TRADE_ANALYST_SYSTEM_INSTRUCTION.contains("Never default to HOLD"))
        assertNotNull(GeminiShieldRepository.TRADE_VISION_SCHEMA)
    }

    @Test
    fun geminiRepository_detectsAppCheckErrorsDistinctFromTransientLoadErrors() {
        assertTrue(GeminiShieldRepository.isAppCheckOrAttestationError(RuntimeException("HTTP 403 App Check token is invalid")))
        assertTrue(GeminiShieldRepository.isAppCheckOrAttestationError(RuntimeException("PERMISSION_DENIED: missing attestation")))
        assertTrue(GeminiShieldRepository.isAppCheckOrAttestationError(IllegalStateException("Play Integrity check failed")))
        assertFalse(GeminiShieldRepository.isAppCheckOrAttestationError(RuntimeException("Socket timeout after 15000ms")))
        assertFalse(GeminiShieldRepository.isAppCheckOrAttestationError(RuntimeException("HTTP 503 Service Unavailable: high demand")))
        assertFalse(GeminiShieldRepository.isTransientHighDemandError(RuntimeException("HTTP 403 App Check token is invalid")))
        assertTrue(GeminiShieldRepository.isTransientHighDemandError(RuntimeException("HTTP 503 Service Unavailable")))
        assertTrue(GeminiShieldRepository.isTransientHighDemandError(RuntimeException("The service is currently unavailable.")))
        assertTrue(GeminiShieldRepository.isTransientHighDemandError(java.net.SocketTimeoutException("read timed out")))

        val billingError = RuntimeException(
            "The Gemini API free tier is not available for this project. To use the Gemini API, " +
                "please set up billing to upgrade to the paid tier at https://aistudio.google.com/billing. " +
                "For more information, see https://ai.google.dev/gemini-api/docs/troubleshooting#project-unavailable.",
        )
        assertTrue(GeminiShieldRepository.isProjectFreeTierOrBillingError(billingError))
        assertTrue(GeminiShieldRepository.requiresUserAiConnectionAction(billingError))
        assertFalse(GeminiShieldRepository.isAppCheckOrAttestationError(billingError))
        assertFalse(GeminiShieldRepository.isTransientHighDemandError(billingError))
    }

    @Test
    fun geminiPersonalRestClient_picksBestActiveFlashModelAndStripsJsonFences() {
        val sampleModelsJson = """
            {
              "models": [
                {"name": "models/text-embedding-004", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-flash-latest", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
        """.trimIndent()
        val picked = GeminiPersonalRestClient.pickBestFlashModelName(sampleModelsJson)
        assertEquals("gemini-3.8-flash", picked)
        assertNull(GeminiPersonalRestClient.pickBestFlashModelName(""))

        val fenced = """
            ```json
            {"decision": "SELL", "confidence": 82}
            ```
        """.trimIndent()
        assertEquals(
            """{"decision": "SELL", "confidence": 82}""",
            GeminiPersonalRestClient.stripJsonCodeFences(fenced),
        )
    }

    @Test
    fun tradeLearningEngine_tracksWinsLossesAdaptsThresholdsAndSerializesCleanly() {
        val snap = TradeLearningEngine.parseDomSnapshot(
            """{"balanceText":"৳1,107.50","timerText":"00:00:30","outcomeHint":"WIN","profitDelta":"107.5"}""",
        )
        assertEquals(1107.50, snap.balance ?: 0.0, 0.01)
        assertEquals(30, snap.expirySeconds)
        assertEquals("WIN", snap.outcomeHint)
        assertEquals(107.5, snap.profitDelta ?: 0.0, 0.01)

        val domWin = TradeLearningEngine.evaluateOutcomeFromDom(1000.0, snap)
        assertNotNull(domWin)
        assertEquals(TradeOutcome.WIN, domWin?.first)

        val domLoss = TradeLearningEngine.evaluateOutcomeFromDom(
            1000.0,
            TradeDomSnapshot(balance = 875.0),
        )
        assertEquals(TradeOutcome.LOSS, domLoss?.first)
        assertEquals(-125.0, domLoss?.second ?: 0.0, 0.01)

        val neutralDom = TradeLearningEngine.evaluateOutcomeFromDom(
            1000.0,
            TradeDomSnapshot(balance = 1000.0),
        )
        assertNull(neutralDom)

        var profile = TradeLearningProfile()
        profile = TradeLearningEngine.recordOutcome(
            profile = profile,
            assetName = "EUR / USD (OTC)",
            accountMode = "DEMO",
            decision = TradeDecision.BUY,
            confidence = 62,
            marketBias = "Sideways",
            reasoning = "Choppy mid-range entry",
            outcome = TradeOutcome.LOSS,
            profitDelta = -50.0,
            aiReflectionLesson = "Avoid mid-range sideways BUY without clear breakout confirmation.",
            timestampMs = 1_000L,
            recordId = "trade_1",
        )
        assertEquals(0, profile.totalWins)
        assertEquals(1, profile.totalLosses)
        assertEquals(1, profile.buyLosses)
        assertEquals(1, profile.currentLossStreak)
        assertEquals(62, profile.adaptedMinConfidence)
        assertEquals(10, profile.adaptedCooldownSec)

        profile = TradeLearningEngine.recordOutcome(
            profile = profile,
            assetName = "EUR / USD (OTC)",
            accountMode = "DEMO",
            decision = TradeDecision.SELL,
            confidence = 78,
            marketBias = "Resistance Rejection",
            reasoning = "Lower high rejection off ceiling",
            outcome = TradeOutcome.WIN,
            profitDelta = 93.0,
            timestampMs = 2_000L,
            recordId = "trade_2",
        )
        profile = TradeLearningEngine.recordOutcome(
            profile = profile,
            assetName = "EUR / USD (OTC)",
            accountMode = "DEMO",
            decision = TradeDecision.SELL,
            confidence = 82,
            marketBias = "Resistance Rejection",
            reasoning = "Follow-through drop in Frame B",
            outcome = TradeOutcome.WIN,
            profitDelta = 93.0,
            timestampMs = 3_000L,
            recordId = "trade_3",
        )
        assertEquals(2, profile.totalWins)
        assertEquals(1, profile.totalLosses)
        assertEquals(67, profile.winRatePercent)
        assertEquals(2, profile.currentWinStreak)
        assertEquals(2, profile.bestWinStreak)
        assertEquals(60, profile.adaptedMinConfidence)

        val memory = TradeLearningEngine.buildPromptMemoryContext(profile)
        assertTrue(memory.contains("2 Wins / 1 Losses"))
        assertTrue(memory.contains("sideways"))
        assertTrue(memory.contains("resistance_reject"))
        assertTrue(memory.contains("Avoid mid-range sideways BUY"))

        val promptWithMemory = GeminiShieldRepository.buildTradeAnalysisPrompt(
            pageUrl = "https://m.expertoption.com",
            domControlsSummary = "",
            hasTwoFrames = true,
            learningContext = memory,
        )
        assertTrue(promptWithMemory.contains("Self-Learning Performance Memory"))

        val serialized = TradeLearningEngine.serializeProfile(profile)
        val restored = TradeLearningEngine.deserializeProfile(serialized)
        assertEquals(profile.totalWins, restored.totalWins)
        assertEquals(profile.totalLosses, restored.totalLosses)
        assertEquals(profile.sellWins, restored.sellWins)
        assertEquals(profile.buyLosses, restored.buyLosses)
        assertEquals(profile.adaptedMinConfidence, restored.adaptedMinConfidence)
        assertEquals(profile.learnedLessons, restored.learnedLessons)
        assertEquals(profile.recentTrades.size, restored.recentTrades.size)
        assertEquals(profile.patternStats["resistance_reject"]?.wins, restored.patternStats["resistance_reject"]?.wins)

        val verified = GeminiShieldRepository.parseTradeOutcomeVerificationJson(
            """{"outcome":"LOSS","profitDeltaText":"-৳125.00","lessonLearned":"Wait for candle close above support before BUY."}""",
        )
        assertEquals(TradeOutcome.LOSS, verified.outcome)
        assertEquals(125.0, kotlin.math.abs(verified.profitDelta ?: 0.0), 0.01)
        assertTrue(verified.lessonLearned.contains("Wait for candle close"))

        // Verify Profit/Loss time-series curve generation
        val emptySeries = TradeLearningEngine.buildProfitLossSeries(TradeLearningProfile())
        assertTrue(emptySeries.points.isEmpty())

        val currencySeries = TradeLearningEngine.buildProfitLossSeries(profile)
        assertTrue(currencySeries.isCurrencySeries)
        assertEquals(4, currencySeries.points.size) // baseline 0 + 3 trades
        assertEquals(0.0, currencySeries.points[0].cumulativeValue, 0.01)
        assertEquals(-50.0, currencySeries.points[1].cumulativeValue, 0.01)
        assertEquals(43.0, currencySeries.points[2].cumulativeValue, 0.01)
        assertEquals(136.0, currencySeries.points[3].cumulativeValue, 0.01)
        assertEquals(136.0, currencySeries.netValue, 0.01)
        assertEquals(136.0, currencySeries.peakValue, 0.01)
        assertEquals(50.0, currencySeries.maxDrawdown, 0.01)

        val manualProfile = TradeLearningEngine.recordOutcome(
            profile = profile,
            assetName = "GBP / USD",
            accountMode = "DEMO",
            decision = TradeDecision.BUY,
            confidence = 72,
            marketBias = "Pullback Bounce",
            reasoning = "Manual loss tag",
            outcome = TradeOutcome.LOSS,
            profitDelta = null,
            timestampMs = 4_000L,
            recordId = "trade_4",
        )
        val unitSeries = TradeLearningEngine.buildProfitLossSeries(manualProfile)
        assertFalse(unitSeries.isCurrencySeries)
        assertEquals(5, unitSeries.points.size)
        assertEquals(-1.0, unitSeries.points[1].cumulativeValue, 0.01)
        assertEquals(0.0, unitSeries.points[2].cumulativeValue, 0.01)
        assertEquals(1.0, unitSeries.points[3].cumulativeValue, 0.01)
        assertEquals(0.0, unitSeries.points[4].cumulativeValue, 0.01)
        assertEquals(1.0, unitSeries.peakValue, 0.01)
        assertEquals(1.0, unitSeries.maxDrawdown, 0.01)

        // Verify CSV export content, ordering, and escaping
        val emptyCsv = TradeLearningEngine.exportTradesToCsv(TradeLearningProfile())
        assertTrue(emptyCsv.startsWith("Trade #,Timestamp,Asset,Account Mode,Decision,Confidence %,Market Bias,Outcome,Profit/Loss,Cumulative P/L"))
        assertEquals(1, emptyCsv.trim().lines().size)

        val csv = TradeLearningEngine.exportTradesToCsv(profile)
        val csvLines = csv.trim().lines()
        assertEquals(4, csvLines.size) // header + 3 trades in chronological order
        assertTrue(csvLines[1].startsWith("1,"))
        assertTrue(csvLines[1].contains("EUR / USD (OTC),DEMO,BUY,62,Sideways,LOSS,-50.00,-50.00"))
        assertTrue(csvLines[2].startsWith("2,"))
        assertTrue(csvLines[2].contains(",SELL,78,Resistance Rejection,WIN,93.00,43.00"))
        assertTrue(csvLines[3].startsWith("3,"))
        assertTrue(csvLines[3].contains(",SELL,82,Resistance Rejection,WIN,93.00,136.00"))

        val trickyProfile = TradeLearningEngine.recordOutcome(
            profile = TradeLearningProfile(),
            assetName = "BTC, \"USD\"",
            accountMode = "REAL",
            decision = TradeDecision.BUY,
            confidence = 85,
            marketBias = "Breakout",
            reasoning = "Clean breakout, then\nretest",
            outcome = TradeOutcome.WIN,
            profitDelta = 120.5,
            timestampMs = 5_000L,
            recordId = "tricky_1",
        )
        val trickyCsv = TradeLearningEngine.exportTradesToCsv(trickyProfile)
        assertTrue(trickyCsv.contains("\"BTC, \"\"USD\"\"\""))
        assertTrue(trickyCsv.contains("\"Clean breakout, then retest\""))
        assertTrue(TradeLearningEngine.buildCsvExportFileName(0L).endsWith(".csv"))
    }

    @Test
    fun developerProfile_exposesCreatorIdentityAndValidContactUris() {
        assertEquals("SHEIKH FARID", com.example.ui.components.DeveloperProfile.NAME)
        assertEquals("SF", com.example.ui.components.DeveloperProfile.INITIALS)
        assertEquals("+8801761869921", com.example.ui.components.DeveloperProfile.PHONE)
        assertEquals("rubels1k994@gmail.com", com.example.ui.components.DeveloperProfile.EMAIL)
        assertEquals("tel:+8801761869921", com.example.ui.components.DeveloperProfile.buildDialUriString())
        assertTrue(com.example.ui.components.DeveloperProfile.formattedSummary().contains("SHEIKH FARID"))
        assertTrue(com.example.ui.components.DeveloperProfile.formattedSummary().contains("+8801761869921"))
        assertTrue(com.example.ui.components.DeveloperProfile.formattedSummary().contains("rubels1k994@gmail.com"))
    }

    @Test
    fun autonomousAgentEngine_parsesDomElementsAndStepDecisionsCleanly() {
        val rawDom = "\"[{\\\"index\\\":0,\\\"tag\\\":\\\"input\\\",\\\"role\\\":\\\"\\\",\\\"text\\\":\\\"Search YouTube\\\",\\\"inputType\\\":\\\"search\\\",\\\"value\\\":\\\"\\\",\\\"normX\\\":0.48,\\\"normY\\\":0.12,\\\"isEditable\\\":true},{\\\"index\\\":1,\\\"tag\\\":\\\"button\\\",\\\"role\\\":\\\"button\\\",\\\"text\\\":\\\"Sign in\\\",\\\"inputType\\\":\\\"\\\",\\\"value\\\":\\\"\\\",\\\"normX\\\":0.88,\\\"normY\\\":0.12,\\\"isEditable\\\":false}]\""
        val elements = com.example.browser.AutonomousAgentEngine.parseDomElementsJson(rawDom)
        assertEquals(2, elements.size)
        assertTrue(elements[0].isEditable)
        assertEquals("Search YouTube", elements[0].text)
        assertEquals(0.48f, elements[0].normX, 0.001f)
        assertFalse(elements[1].isEditable)

        val stepJson = """
            {
              "action": "TYPE_TEXT",
              "thought": "Typing query into the search field.",
              "targetIndex": 0,
              "textValue": "Bangla Lo-Fi",
              "urlOrQuery": "",
              "toggleValue": true,
              "scrollDirection": "DOWN",
              "normalizedX": 0.5,
              "normalizedY": 0.5,
              "submitAfterType": true,
              "finalAnswer": ""
            }
        """.trimIndent()
        val parsed = com.example.browser.AutonomousAgentEngine.parseAgentStepDecisionJson(stepJson)
        assertEquals(com.example.browser.AgentActionType.TYPE_TEXT, parsed.action)
        assertEquals(0, parsed.targetIndex)
        assertEquals("Bangla Lo-Fi", parsed.textValue)
        assertTrue(parsed.submitAfterType)

        val (resolvedX, resolvedY) = com.example.browser.AutonomousAgentEngine.resolveElementCoordinates(parsed, elements)
        assertEquals(0.48f, resolvedX, 0.001f)
        assertEquals(0.12f, resolvedY, 0.001f)

        val formattedDom = com.example.browser.AutonomousAgentEngine.formatDomElementsForPrompt(elements)
        assertTrue(formattedDom.contains("[0] input[search]{EDITABLE} \"Search YouTube\""))
        assertTrue(formattedDom.contains("[1] button(button) \"Sign in\""))
    }

    @Test
    fun actionModeGuard_preventsDoubleFinishAndHandlesDestroyCallback() {
        var delegateFinishCalls = 0
        val fakeDelegate = object : android.view.ActionMode() {
            override fun setTitle(title: CharSequence?) = Unit
            override fun setTitle(resId: Int) = Unit
            override fun setSubtitle(subtitle: CharSequence?) = Unit
            override fun setSubtitle(resId: Int) = Unit
            override fun setCustomView(view: android.view.View?) = Unit
            override fun invalidate() = Unit
            override fun finish() {
                delegateFinishCalls += 1
            }
            override fun getMenu(): android.view.Menu? = null
            override fun getTitle(): CharSequence? = null
            override fun getSubtitle(): CharSequence? = null
            override fun getCustomView(): android.view.View? = null
            override fun getMenuInflater(): android.view.MenuInflater? = null
        }

        val guard = java.util.concurrent.atomic.AtomicBoolean(false)
        val wrapper = com.example.ui.components.IdempotentActionMode(fakeDelegate, guard)
        wrapper.finish()
        wrapper.finish()
        wrapper.finish()
        assertEquals(1, delegateFinishCalls)

        val secondGuard = java.util.concurrent.atomic.AtomicBoolean(false)
        val secondWrapper = com.example.ui.components.IdempotentActionMode(fakeDelegate, secondGuard)
        var destroyedNotified = false
        val cb = com.example.ui.components.SafeActionModeCallback2(
            delegate = object : android.view.ActionMode.Callback {
                override fun onCreateActionMode(mode: android.view.ActionMode?, menu: android.view.Menu?) = true
                override fun onPrepareActionMode(mode: android.view.ActionMode?, menu: android.view.Menu?) = false
                override fun onActionItemClicked(mode: android.view.ActionMode?, item: android.view.MenuItem?) = false
                override fun onDestroyActionMode(mode: android.view.ActionMode?) {
                    destroyedNotified = true
                }
            },
            onDestroyed = { secondGuard.set(true) },
        )
        cb.onDestroyActionMode(fakeDelegate)
        assertTrue(destroyedNotified)
        secondWrapper.finish()
        assertEquals(1, delegateFinishCalls)
    }

    @Test
    fun directDeviceFallback_handlesLocalCommandsAndLeavesOpenEndedAiToCloud() {
        val obs = com.example.browser.BrowserAgentObservation(
            url = "https://duckduckgo.com",
            title = "DuckDuckGo",
            isStartPage = false,
            browserMode = com.example.data.BrowserMode.SURFACE,
            torConnected = false,
            trackersBlocked = 2,
            scriptsBlocked = 1,
            activeShieldSummary = "AdBlock",
            openTabsCount = 1,
            visibleText = "",
            domElements = emptyList(),
            recentSteps = emptyList(),
        )
        val openUrl = com.example.browser.AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep("youtube.com ওপেন করো", obs)
        assertEquals(com.example.browser.AgentActionType.OPEN_URL, openUrl?.action)
        assertEquals("youtube.com", openUrl?.urlOrQuery)

        val torSwitch = com.example.browser.AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep("Tor চালু করো", obs)
        assertEquals(com.example.browser.AgentActionType.SWITCH_MODE, torSwitch?.action)
        assertEquals("TOR_ONION", torSwitch?.urlOrQuery)

        val searchCmd = com.example.browser.AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep("বাংলা খবর সার্চ করো", obs)
        assertEquals(com.example.browser.AgentActionType.SEARCH_WEB, searchCmd?.action)
        assertEquals("বাংলা খবর", searchCmd?.urlOrQuery)

        val ytBanglaSearch = com.example.browser.AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep(
            "YouTube এ বাংলা নতুন গান সার্চ করে খোলো",
            obs,
        )
        assertEquals(com.example.browser.AgentActionType.OPEN_URL, ytBanglaSearch?.action)
        assertTrue(ytBanglaSearch?.urlOrQuery?.startsWith("https://m.youtube.com/results?search_query=") == true)

        val openEnded = com.example.browser.AutonomousAgentEngine.tryPlanDirectDeviceFallbackStep(
            "এই ওয়েবপেজটি পড়ে বিস্তারিত সারাংশ বলো",
            obs,
        )
        assertNull(openEnded)

        val ranked = GeminiPersonalRestClient.pickRankedFlashModelNames(
            """{"models":[{"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent"]},{"name":"models/gemini-3.8-flash","supportedGenerationMethods":["generateContent"]}]}""",
        )
        assertEquals(listOf("gemini-3.8-flash", "gemini-3.5-flash-lite"), ranked)

        val invalidKeyErr = RuntimeException("API key not valid. Please pass a valid API key.")
        assertTrue(GeminiShieldRepository.isInvalidApiKeyError(invalidKeyErr))
        assertTrue(GeminiShieldRepository.requiresUserAiConnectionAction(invalidKeyErr))
        assertFalse(GeminiShieldRepository.isTransientHighDemandError(invalidKeyErr))

        val uninitErr = IllegalStateException(
            "Default FirebaseApp is not initialized in this process com.aistudio.onionshield.kxrqzm. Make sure to call FirebaseApp.initializeApp(Context) first.",
        )
        assertTrue(GeminiShieldRepository.isFirebaseInitOrConfigError(uninitErr))
        assertTrue(GeminiShieldRepository.requiresUserAiConnectionAction(uninitErr))
        assertFalse(GeminiShieldRepository.isTransientHighDemandError(uninitErr))
    }

    @Test
    fun onDeviceTradeSignalEngine_evaluatesChartMomentumAndMissingControlsCleanly() {
        val profile = TradeLearningProfile()
        val noControls = OnDeviceTradeSignalEngine.evaluateTechnicalSignals(
            telemetry = OnDeviceTradeSignalEngine.ChartPixelTelemetry(
                validColumns = 24,
                frameToFrameDeltaNorm = 0.05f,
                slopeScore = 0.4f,
                greenRatio = 0.7f,
                redRatio = 0.3f,
                rangePosition = 0.6f,
            ),
            learningProfile = profile,
            hasChartControls = false,
        )
        assertEquals(TradeDecision.HOLD, noControls.decision)

        val bullish = OnDeviceTradeSignalEngine.evaluateTechnicalSignals(
            telemetry = OnDeviceTradeSignalEngine.ChartPixelTelemetry(
                validColumns = 24,
                frameToFrameDeltaNorm = 0.06f,
                slopeScore = 0.45f,
                greenRatio = 0.78f,
                redRatio = 0.22f,
                rangePosition = 0.74f,
            ),
            learningProfile = profile,
            hasChartControls = true,
            assetName = "EUR / USD (OTC)",
            accountMode = "DEMO",
        )
        assertEquals(TradeDecision.BUY, bullish.decision)
        assertTrue(bullish.confidence in 60..89)
        assertTrue(bullish.reasoning.contains("On-device vision"))

        val bearish = OnDeviceTradeSignalEngine.evaluateTechnicalSignals(
            telemetry = OnDeviceTradeSignalEngine.ChartPixelTelemetry(
                validColumns = 24,
                frameToFrameDeltaNorm = -0.06f,
                slopeScore = -0.45f,
                greenRatio = 0.20f,
                redRatio = 0.80f,
                rangePosition = 0.20f,
            ),
            learningProfile = profile,
            hasChartControls = true,
            assetName = "EUR / USD (OTC)",
            accountMode = "DEMO",
        )
        assertEquals(TradeDecision.SELL, bearish.decision)
        assertTrue(bearish.confidence in 60..89)

        val domLossHint = TradeLearningEngine.parseDomSnapshot(
            """{"balanceText":"৳950.00","timerText":"00:00:30","outcomeHint":"LOSS","profitDelta":"-50.0"}""",
        )
        assertEquals("LOSS", domLossHint.outcomeHint)
        assertEquals(-50.0, domLossHint.profitDelta ?: 0.0, 0.01)
    }

    @Test
    fun desktopMode_selectsDesktopUserAgentInjectsViewportAndMapsKnownMobileHosts() {
        val mobileSurface = PrivacyScripts.profileForSeed("SEED01", com.example.data.BrowserMode.SURFACE, isDesktopMode = false)
        assertTrue(mobileSurface.userAgent.contains("Mobile"))

        val desktopSurface = PrivacyScripts.profileForSeed("SEED01", com.example.data.BrowserMode.SURFACE, isDesktopMode = true)
        assertFalse(desktopSurface.userAgent.contains("Mobile"))
        assertTrue(
            desktopSurface.platform == "Linux x86_64" ||
                desktopSurface.platform == "Win32" ||
                desktopSurface.platform == "MacIntel",
        )

        val desktopTor = PrivacyScripts.profileForSeed("TOR99", com.example.data.BrowserMode.TOR_ONION, isDesktopMode = true)
        assertFalse(desktopTor.userAgent.contains("Mobile"))

        val desktopScriptOnly = PrivacyScripts.buildHardeningScript(
            seed = "SEED01",
            enableWebRtcGuard = false,
            enableFingerprintRandomization = false,
            mode = com.example.data.BrowserMode.SURFACE,
            enableCosmeticAdBlock = false,
            enablePopupGuard = false,
            enableBackgroundMediaPlayback = false,
            isDesktopMode = true,
        )
        assertTrue(desktopScriptOnly.contains("__osDesktopModeInstalled"))
        assertTrue(desktopScriptOnly.contains("width=1280"))
        assertTrue(desktopScriptOnly.contains("maxTouchPoints"))
        assertTrue(desktopScriptOnly.contains(desktopSurface.platform))

        assertEquals(
            "https://www.youtube.com/watch?v=abc",
            PrivacyScripts.resolveDesktopReloadUrl("https://m.youtube.com/watch?v=abc"),
        )
        assertEquals(
            "https://en.wikipedia.org/wiki/Tor",
            PrivacyScripts.resolveDesktopReloadUrl("https://en.m.wikipedia.org/wiki/Tor"),
        )
        assertNull(PrivacyScripts.resolveDesktopReloadUrl("https://m.expertoption.com/trade"))
        assertNull(PrivacyScripts.resolveDesktopReloadUrl("https://github.com/trending"))
        assertNull(PrivacyScripts.resolveDesktopReloadUrl("about:start"))
    }

    @Test
    fun torProxyCandidates_prioritizesPreferredAndDeduplicatesStandardPorts() {
        val defaultCandidates = com.example.browser.TorProxyController.buildTorProbeCandidates(
            preferredHost = "127.0.0.1",
            preferredPort = 9050,
            preferredProtocol = com.example.data.ProxyProtocol.SOCKS5,
        )
        assertEquals(3, defaultCandidates.size)
        assertEquals("socks5://127.0.0.1:9050", defaultCandidates[0].endpoint)
        assertEquals("http://127.0.0.1:8118", defaultCandidates[1].endpoint)
        assertEquals("socks5://127.0.0.1:9150", defaultCandidates[2].endpoint)

        val customCandidates = com.example.browser.TorProxyController.buildTorProbeCandidates(
            preferredHost = "192.168.1.50",
            preferredPort = 9999,
            preferredProtocol = com.example.data.ProxyProtocol.HTTP,
        )
        assertEquals("http://192.168.1.50:9999", customCandidates.first().endpoint)
        assertTrue(customCandidates.any { it.endpoint == "socks5://127.0.0.1:9050" })
        assertTrue(customCandidates.any { it.endpoint == "socks5://192.168.1.50:9050" })
    }

    @Test
    fun torOnboardingPolicy_resolvesCorrectStepForDiscoveredAndInstalledProviders() {
        val discovered = com.example.browser.DiscoveredTorEndpoint(
            host = "127.0.0.1",
            port = 8118,
            protocol = com.example.data.ProxyProtocol.HTTP,
            latencyMs = 4L,
            sourceLabel = "Orbot / Privoxy HTTP",
            changedFromPreferred = true,
        )
        assertEquals(
            com.example.data.TorOnboardingStep.READY,
            com.example.browser.TorOnboardingPolicy.resolveStepAfterDiscovery(
                discovered = discovered,
                installedProvider = null,
            ),
        )
        assertEquals(
            com.example.data.TorOnboardingStep.TOR_APP_NOT_INSTALLED,
            com.example.browser.TorOnboardingPolicy.resolveStepAfterDiscovery(
                discovered = null,
                installedProvider = null,
            ),
        )
        assertEquals(
            com.example.data.TorOnboardingStep.STARTING_TOR_DAEMON,
            com.example.browser.TorOnboardingPolicy.resolveStepAfterDiscovery(
                discovered = null,
                installedProvider = com.example.data.TorAppProvider.ORBOT,
                silentPollExhausted = false,
            ),
        )
        assertEquals(
            com.example.data.TorOnboardingStep.AWAITING_TOR_APP_START,
            com.example.browser.TorOnboardingPolicy.resolveStepAfterDiscovery(
                discovered = null,
                installedProvider = com.example.data.TorAppProvider.ORBOT,
                silentPollExhausted = true,
            ),
        )
        assertEquals(
            com.example.data.TorOnboardingStep.AWAITING_TOR_APP_START,
            com.example.browser.TorOnboardingPolicy.resolveStepAfterDiscovery(
                discovered = null,
                installedProvider = com.example.data.TorAppProvider.INVIZIBLE_PRO_GP,
                silentPollExhausted = false,
            ),
        )
    }

    @Test
    fun batteryOptimizationPolicy_controlsBackgroundKeepAlivePowerLocksAndLruEviction() {
        assertFalse(
            com.example.browser.BatteryOptimizationPolicy.shouldKeepBackgroundWebAlive(
                isMediaPlaying = false,
                backgroundLiveServiceEnabled = false,
            ),
        )
        assertTrue(
            com.example.browser.BatteryOptimizationPolicy.shouldKeepBackgroundWebAlive(
                isMediaPlaying = true,
                backgroundLiveServiceEnabled = false,
            ),
        )
        assertTrue(
            com.example.browser.BatteryOptimizationPolicy.shouldKeepBackgroundWebAlive(
                isMediaPlaying = false,
                backgroundLiveServiceEnabled = true,
            ),
        )

        assertFalse(
            com.example.browser.BatteryOptimizationPolicy.shouldAcquirePowerLocks(
                isMediaPlaying = false,
                backgroundLiveServiceEnabled = false,
            ),
        )
        assertTrue(
            com.example.browser.BatteryOptimizationPolicy.shouldAcquirePowerLocks(
                isMediaPlaying = true,
                backgroundLiveServiceEnabled = false,
            ),
        )

        // With 5 tabs and maxCachedTabs = 2, keep activeTabId & playingMediaTabIds, evict oldest idle tabs first
        val evicted = com.example.browser.BatteryOptimizationPolicy.selectEvictableTabIds(
            accessOrderOldestFirst = listOf("tab_1", "tab_2", "tab_3", "tab_4", "tab_5"),
            activeTabId = "tab_2",
            playingMediaTabIds = setOf("tab_3"),
            maxCachedTabs = 2,
        )
        assertEquals(listOf("tab_1", "tab_4", "tab_5"), evicted)

        val underLimit = com.example.browser.BatteryOptimizationPolicy.selectEvictableTabIds(
            accessOrderOldestFirst = listOf("tab_1", "tab_2"),
            activeTabId = "tab_2",
            playingMediaTabIds = emptySet(),
            maxCachedTabs = 4,
        )
        assertTrue(underLimit.isEmpty())
    }

    @Test
    fun aviatorWaveDcEngine_evaluatesWaveSignalsAndAutoCashOutCleanly() {
        repeat(20) {
            val (crashAt, suggestedX) = com.example.gaming.AviatorWaveDcEngine.generateRoundEnvelope()
            assertTrue(crashAt >= 1.14f)
            assertTrue(suggestedX >= 1.08f && suggestedX < crashAt)
        }

        val (_, earlySig) = com.example.gaming.AviatorWaveDcEngine.evaluateWaveAndDc(
            elapsedSec = 0.8f,
            currentMultiplier = 1.10f,
            suggestedCashOutX = 2.00f,
        )
        assertEquals(com.example.gaming.DcCashOutSignal.CLIMBING, earlySig)

        val (peakEnergy, peakSig) = com.example.gaming.AviatorWaveDcEngine.evaluateWaveAndDc(
            elapsedSec = 5.5f,
            currentMultiplier = 2.00f,
            suggestedCashOutX = 2.00f,
        )
        assertEquals(com.example.gaming.DcCashOutSignal.CASH_OUT_NOW, peakSig)
        assertTrue(peakEnergy in 8..100)

        val (_, riskSig) = com.example.gaming.AviatorWaveDcEngine.evaluateWaveAndDc(
            elapsedSec = 8.0f,
            currentMultiplier = 2.60f,
            suggestedCashOutX = 2.00f,
        )
        assertEquals(com.example.gaming.DcCashOutSignal.HIGH_RISK, riskSig)

        assertTrue(
            com.example.gaming.AviatorWaveDcEngine.shouldAutoCashOut(
                currentMultiplier = 1.98f,
                autoCashOutX = 5.00f,
                waveAutoCashOut = true,
                dcSignal = com.example.gaming.DcCashOutSignal.CASH_OUT_NOW,
            ),
        )
        assertTrue(
            com.example.gaming.AviatorWaveDcEngine.shouldAutoCashOut(
                currentMultiplier = 2.50f,
                autoCashOutX = 2.50f,
                waveAutoCashOut = false,
                dcSignal = com.example.gaming.DcCashOutSignal.SAFE_WINDOW,
            ),
        )
    }

    @Test
    fun localAviatorServer_startsServesHttpHtmlJsonAndStopsCleanlyOnOffButton() {
        val started = com.example.gaming.LocalAviatorServer.startServer(preferredPort = 0)
        try {
            assertTrue(started.serverRunning)
            assertTrue(started.gameEnabled)
            assertTrue(com.example.gaming.LocalAviatorServer.isServerUrl(started.endpointUrl))

            // Verify HTML5 game bundle is served locally on 127.0.0.1
            val htmlConn = (java.net.URL(started.endpointUrl).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
            }
            assertEquals(200, htmlConn.responseCode)
            val html = htmlConn.inputStream.bufferedReader().use { it.readText() }
            assertTrue(html.contains("Aviator Local Gaming Server"))
            assertTrue(html.contains("waveCanvas"))
            htmlConn.disconnect()

            // Verify JSON /api/state works
            val stateConn = (java.net.URL("${started.endpointUrl}/api/state").openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
            }
            assertEquals(200, stateConn.responseCode)
            val stateJson = stateConn.inputStream.bufferedReader().use { it.readText() }
            assertTrue(stateJson.contains("\"serverRunning\":true"))
            stateConn.disconnect()

            // Verify Place Bet + Game OFF refunds active stake & sets PAUSED
            val afterBet = com.example.gaming.LocalAviatorServer.placeBet(amount = 200.0, autoCashOutX = 2.0f, waveAutoCashOut = true)
            assertEquals(9800.0, afterBet.balance, 0.01)
            assertEquals(200.0, afterBet.activeBet, 0.01)

            com.example.gaming.LocalAviatorServer.setGameEnabled(false)
            val paused = com.example.gaming.LocalAviatorServer.state.value
            assertFalse(paused.gameEnabled)
            assertEquals(com.example.gaming.AviatorRoundPhase.PAUSED, paused.phase)
            assertEquals(10000.0, paused.balance, 0.01)
            assertEquals(0.0, paused.activeBet, 0.01)
        } finally {
            com.example.gaming.LocalAviatorServer.stopServer()
        }

        val stopped = com.example.gaming.LocalAviatorServer.state.value
        assertFalse(stopped.serverRunning)
        assertEquals(com.example.gaming.AviatorRoundPhase.OFFLINE, stopped.phase)
        assertFalse(com.example.gaming.LocalAviatorServer.isServerUrl(started.endpointUrl))
    }

    @Test
    fun aviatorWebAssistEngine_parsesDomSnapshotTracksTargetsAndResetsBetweenRounds() {
        assertEquals(2.45f, com.example.gaming.AviatorWebAssistEngine.parseMultiplierText("2.45x") ?: 0f, 0.001f)
        assertEquals(10.0f, com.example.gaming.AviatorWebAssistEngine.parseMultiplierText("10×") ?: 0f, 0.001f)
        assertNull(com.example.gaming.AviatorWebAssistEngine.parseMultiplierText("0.50x"))
        assertNull(com.example.gaming.AviatorWebAssistEngine.parseMultiplierText("hello"))

        val wrappedEvalJson = "\"{\\\"observedMultiplier\\\":1.85,\\\"cashOutButton\\\":{\\\"action\\\":\\\"CASHOUT\\\",\\\"label\\\":\\\"CASH OUT\\\",\\\"normX\\\":0.28,\\\"normY\\\":0.84,\\\"enabled\\\":true},\\\"betButton\\\":{\\\"action\\\":\\\"BET\\\",\\\"label\\\":\\\"BET\\\",\\\"normX\\\":0.72,\\\"normY\\\":0.84,\\\"enabled\\\":false}}\""
        val snap = com.example.gaming.AviatorWebAssistEngine.parseDomSnapshotJson(wrappedEvalJson)
        assertEquals(1.85f, snap.observedMultiplier ?: 0f, 0.001f)
        assertNotNull(snap.cashOutButton)
        assertEquals("CASH OUT", snap.cashOutButton?.label)
        assertEquals(0.28f, snap.cashOutButton?.normX ?: 0f, 0.001f)
        assertTrue(snap.cashOutButton?.enabled == true)
        assertNotNull(snap.betButton)
        assertFalse(snap.betButton?.enabled ?: true)

        assertFalse(
            com.example.gaming.AviatorWebAssistEngine.evaluateTargetHit(
                observedMultiplier = 1.85f,
                targetCashOutX = 2.00f,
                alreadyTriggeredThisRound = false,
            ),
        )
        assertTrue(
            com.example.gaming.AviatorWebAssistEngine.evaluateTargetHit(
                observedMultiplier = 2.02f,
                targetCashOutX = 2.00f,
                alreadyTriggeredThisRound = false,
            ),
        )
        assertFalse(
            com.example.gaming.AviatorWebAssistEngine.evaluateTargetHit(
                observedMultiplier = 2.50f,
                targetCashOutX = 2.00f,
                alreadyTriggeredThisRound = true,
            ),
        )

        assertTrue(
            com.example.gaming.AviatorWebAssistEngine.shouldResetRoundTrigger(
                previousMultiplier = 2.40f,
                currentMultiplier = 1.02f,
            ),
        )
        assertFalse(
            com.example.gaming.AviatorWebAssistEngine.shouldResetRoundTrigger(
                previousMultiplier = 1.85f,
                currentMultiplier = 1.98f,
            ),
        )

        // Prefers DOM-detected Cash Out button over pinned spot; falls back cleanly to pinned spot for Canvas games
        val domAndPinned = com.example.gaming.AviatorWebAssistUiState(
            detectedCashOutNormX = 0.30f,
            detectedCashOutNormY = 0.85f,
            pinnedCustomNormX = 0.55f,
            pinnedCustomNormY = 0.90f,
        )
        assertEquals(0.30f to 0.85f, com.example.gaming.AviatorWebAssistEngine.resolveTapTarget(domAndPinned))

        val canvasOnly = com.example.gaming.AviatorWebAssistUiState(
            detectedCashOutNormX = null,
            detectedCashOutNormY = null,
            pinnedCustomNormX = 0.55f,
            pinnedCustomNormY = 0.90f,
        )
        assertEquals(0.55f to 0.90f, com.example.gaming.AviatorWebAssistEngine.resolveTapTarget(canvasOnly))
        assertNull(com.example.gaming.AviatorWebAssistEngine.resolveTapTarget(com.example.gaming.AviatorWebAssistUiState()))
    }
}
