package com.example.browser

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure on-device computer-vision and price-action signal engine for OnionShield Trade Pilot.
 *
 * Inspects real captured WebView chart frames (Frame A ~0.7s earlier & Frame B current live screen),
 * real DOM-detected BUY/SELL controls, and the persisted [TradeLearningProfile] without requiring
 * any cloud API billing.
 */
object OnDeviceTradeSignalEngine {

    data class ChartPixelTelemetry(
        val validColumns: Int,
        val frameToFrameDeltaNorm: Float,
        val slopeScore: Float,
        val greenRatio: Float,
        val redRatio: Float,
        val rangePosition: Float,
    )

    data class VisualButtonCandidate(
        val action: String,
        val normX: Float,
        val normY: Float,
    )

    fun analyzeChartFrames(
        currentFrame: Bitmap,
        previousFrame: Bitmap?,
        domButtons: List<DetectedTradeButton>,
        learningProfile: TradeLearningProfile,
        pageTitle: String = "",
        pageUrl: String = "",
    ): TradeSignalDecision {
        val visualButtons = if (domButtons.none { it.enabled }) {
            detectVisualTradeButtons(currentFrame)
        } else {
            emptyList()
        }

        val hasBuyControl = domButtons.any { it.enabled && it.action.equals("BUY", ignoreCase = true) } ||
            visualButtons.any { it.action == "BUY" }
        val hasSellControl = domButtons.any { it.enabled && it.action.equals("SELL", ignoreCase = true) } ||
            visualButtons.any { it.action == "SELL" }

        val inferredAsset = inferAssetName(pageTitle, pageUrl)
        val inferredMode = inferAccountMode(pageTitle, pageUrl)

        if (!hasBuyControl && !hasSellControl) {
            return TradeSignalDecision(
                decision = TradeDecision.HOLD,
                confidence = 0,
                assetName = inferredAsset,
                accountMode = inferredMode,
                marketBias = "No Chart Controls",
                reasoning = "No live Buy/Sell buttons or active trading chart detected on this page.",
                targetLabel = "NONE",
                normalizedX = 0.5f,
                normalizedY = 0.5f,
            )
        }

        val telemetry = extractChartTelemetry(currentFrame, previousFrame)
        val baseSignal = evaluateTechnicalSignals(
            telemetry = telemetry,
            learningProfile = learningProfile,
            hasChartControls = true,
            assetName = inferredAsset,
            accountMode = inferredMode,
        )

        if (baseSignal.decision == TradeDecision.HOLD) {
            return baseSignal
        }

        val desiredAction = baseSignal.decision.name
        val domTarget = domButtons
            .filter { it.enabled && it.action.equals(desiredAction, ignoreCase = true) }
            .sortedWith(
                compareByDescending<DetectedTradeButton> { it.normY >= 0.45f }
                    .thenByDescending { it.widthRatio * it.heightRatio },
            )
            .firstOrNull()
        val visualTarget = visualButtons.firstOrNull { it.action == desiredAction }

        val targetX = domTarget?.normX ?: visualTarget?.normX ?: if (desiredAction == "BUY") 0.72f else 0.28f
        val targetY = domTarget?.normY ?: visualTarget?.normY ?: 0.88f
        val targetLabel = domTarget?.label ?: desiredAction

        return baseSignal.copy(
            targetLabel = targetLabel,
            normalizedX = targetX.coerceIn(0.03f, 0.97f),
            normalizedY = targetY.coerceIn(0.05f, 0.97f),
        )
    }

    /**
     * Deterministic, unit-testable signal scoring over measured chart pixel telemetry and
     * [TradeLearningProfile] self-learning stats.
     */
    fun evaluateTechnicalSignals(
        telemetry: ChartPixelTelemetry,
        learningProfile: TradeLearningProfile,
        hasChartControls: Boolean,
        assetName: String = "Live Chart",
        accountMode: String = "UNKNOWN",
    ): TradeSignalDecision {
        if (!hasChartControls || telemetry.validColumns < 4) {
            return TradeSignalDecision(
                decision = TradeDecision.HOLD,
                confidence = 0,
                assetName = assetName,
                accountMode = accountMode,
                marketBias = "Waiting for Chart",
                reasoning = "Chart plot signal too sparse (${telemetry.validColumns} cols). Wait for chart to render.",
                targetLabel = "NONE",
                normalizedX = 0.5f,
                normalizedY = 0.5f,
            )
        }

        // Positive = bullish (BUY), Negative = bearish (SELL)
        val deltaSignal = (telemetry.frameToFrameDeltaNorm * 14.0f).coerceIn(-1.2f, 1.2f)
        val slopeSignal = (telemetry.slopeScore * 3.0f).coerceIn(-1.2f, 1.2f)
        val candlePressure = ((telemetry.greenRatio - telemetry.redRatio) * 1.6f).coerceIn(-0.9f, 0.9f)

        // Range extremes: rangePosition 0.0 = top resistance, 1.0 = bottom support
        val extremeBias = when {
            telemetry.rangePosition >= 0.70f && telemetry.frameToFrameDeltaNorm >= -0.005f -> 0.55f
            telemetry.rangePosition <= 0.30f && telemetry.frameToFrameDeltaNorm <= 0.005f -> -0.55f
            else -> 0f
        }

        var compositeScore = deltaSignal * 0.42f + slopeSignal * 0.33f + candlePressure * 0.15f + extremeBias * 0.10f

        // Break exact neutral ties using recent candle imbalance or range position
        if (abs(compositeScore) < 0.04f) {
            compositeScore = when {
                abs(candlePressure) >= 0.05f -> candlePressure * 0.45f
                telemetry.rangePosition >= 0.55f -> 0.18f
                else -> -0.18f
            }
        }

        val isBuy = compositeScore >= 0f
        val decision = if (isBuy) TradeDecision.BUY else TradeDecision.SELL

        val marketBias = when {
            isBuy && telemetry.slopeScore > 0.22f -> "Strong Uptrend"
            !isBuy && telemetry.slopeScore < -0.22f -> "Strong Downtrend"
            isBuy && telemetry.rangePosition >= 0.68f -> "Support Bounce"
            !isBuy && telemetry.rangePosition <= 0.32f -> "Resistance Rejection"
            isBuy -> "Pullback Bounce"
            else -> "Downside Pullback"
        }

        // Factor in self-learning performance profile for this direction and setup
        val dirTotal = if (isBuy) learningProfile.buyTotal else learningProfile.sellTotal
        val dirWr = if (isBuy) learningProfile.buyWinRatePercent else learningProfile.sellWinRatePercent
        val dirBonus = when {
            dirTotal >= 3 && dirWr >= 65 -> 5
            dirTotal >= 3 && dirWr <= 38 -> -6
            else -> 0
        }
        val patternKey = TradeLearningEngine.normalizePatternKey(marketBias)
        val patternStat = learningProfile.patternStats[patternKey]
        val patternBonus = when {
            patternStat != null && patternStat.total >= 2 && patternStat.winRatePercent >= 65 -> 4
            patternStat != null && patternStat.total >= 2 && patternStat.losses > patternStat.wins -> -5
            else -> 0
        }

        val rawMagnitude = abs(compositeScore).coerceIn(0f, 1.35f)
        val baseConfidence = (61f + rawMagnitude * 21f).roundToInt()
        val finalConfidence = (baseConfidence + dirBonus + patternBonus).coerceIn(56, 89)

        val deltaPct = (telemetry.frameToFrameDeltaNorm * 100f).let { String.format(java.util.Locale.US, "%+.1f%%", it) }
        val slopePct = (telemetry.slopeScore * 100f).let { String.format(java.util.Locale.US, "%+.0f", it) }
        val candleDom = if (telemetry.greenRatio >= telemetry.redRatio) {
            "green ${(telemetry.greenRatio * 100).roundToInt()}%"
        } else {
            "red ${(telemetry.redRatio * 100).roundToInt()}%"
        }

        val reasoning = "On-device vision: $marketBias (frame Δ=$deltaPct, slope=$slopePct, $candleDom)."

        return TradeSignalDecision(
            decision = decision,
            confidence = finalConfidence,
            assetName = assetName,
            accountMode = accountMode,
            marketBias = marketBias,
            reasoning = reasoning,
            targetLabel = decision.name,
            normalizedX = if (isBuy) 0.72f else 0.28f,
            normalizedY = 0.88f,
        )
    }

    private fun extractChartTelemetry(
        currentFrame: Bitmap,
        previousFrame: Bitmap?,
    ): ChartPixelTelemetry {
        val w = currentFrame.width
        val h = currentFrame.height
        if (w < 32 || h < 32) {
            return ChartPixelTelemetry(0, 0f, 0f, 0f, 0f, 0.5f)
        }

        val plotLeft = (w * 0.08f).toInt().coerceIn(0, w - 1)
        val plotRight = (w * 0.84f).toInt().coerceIn(plotLeft + 1, w)
        val plotTop = (h * 0.14f).toInt().coerceIn(0, h - 1)
        val plotBottom = (h * 0.74f).toInt().coerceIn(plotTop + 1, h)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1)

        val numCols = 32
        val colStep = ((plotRight - plotLeft) / numCols).coerceAtLeast(1)
        val rowStep = (plotHeight / 52).coerceAtLeast(1)

        val colYs = ArrayList<Pair<Int, Float>>(numCols)
        var greenPixels = 0
        var redPixels = 0
        var totalSampledAccent = 0

        var colIdx = 0
        var x = plotLeft
        while (x < plotRight) {
            var weightedY = 0f
            var weightSum = 0f
            var y = plotTop
            while (y < plotBottom) {
                val pixel = currentFrame.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val sat = maxC - minC
                val lum = (r * 3 + g * 6 + b) / 10

                val isGreenCandle = g - maxOf(r, b) >= 18 && g >= 85
                val isRedCandle = r - maxOf(g, b) >= 18 && r >= 85
                val isBrightLine = (sat >= 28 && maxC >= 125) || lum >= 185

                if (isGreenCandle) greenPixels++
                if (isRedCandle) redPixels++
                if (isGreenCandle || isRedCandle || isBrightLine) {
                    totalSampledAccent++
                    val normY = (y - plotTop).toFloat() / plotHeight.toFloat()
                    val weight = if (isBrightLine && sat >= 45) 1.8f else 1.0f
                    weightedY += normY * weight
                    weightSum += weight
                }
                y += rowStep
            }
            if (weightSum > 0f) {
                colYs.add(colIdx to (weightedY / weightSum))
            }
            colIdx++
            x += colStep
        }

        val validCols = colYs.size
        if (validCols < 3) {
            return ChartPixelTelemetry(validCols, 0f, 0f, 0f, 0f, 0.5f)
        }

        // Linear regression slope over the trailing 14 valid columns.
        // Because y=0 is TOP of screen, negative dY/dX means price moved UPWARD -> invert sign.
        val tail = colYs.takeLast(14)
        val meanX = tail.map { it.first.toFloat() }.average().toFloat()
        val meanY = tail.map { it.second }.average().toFloat()
        var num = 0f
        var den = 0f
        for ((cx, cy) in tail) {
            val dx = cx - meanX
            num += dx * (cy - meanY)
            den += dx * dx
        }
        val rawSlope = if (den > 0.001f) -(num / den) else 0f
        val slopeScore = (rawSlope * 18f).coerceIn(-1f, 1f)

        val currentLeadingY = tail.takeLast(4).map { it.second }.average().toFloat()
        val minY = colYs.minOf { it.second }
        val maxY = colYs.maxOf { it.second }
        val spanY = (maxY - minY).coerceAtLeast(0.08f)
        val rangePosition = ((currentLeadingY - minY) / spanY).coerceIn(0f, 1f)

        // Compare Frame A vs Frame B at the trailing chart edge
        val frameDeltaNorm = if (previousFrame != null && previousFrame.width >= 32 && previousFrame.height >= 32) {
            val prevTrailingY = estimateTrailingEdgeY(previousFrame)
            if (prevTrailingY != null) {
                // Positive = current price is higher on screen (smaller Y) than previous frame
                (prevTrailingY - currentLeadingY).coerceIn(-0.25f, 0.25f)
            } else {
                0f
            }
        } else {
            0f
        }

        val colorDenom = (greenPixels + redPixels).coerceAtLeast(1).toFloat()
        val greenRatio = greenPixels / colorDenom
        val redRatio = redPixels / colorDenom

        return ChartPixelTelemetry(
            validColumns = validCols,
            frameToFrameDeltaNorm = frameDeltaNorm,
            slopeScore = slopeScore,
            greenRatio = greenRatio,
            redRatio = redRatio,
            rangePosition = rangePosition,
        )
    }

    private fun estimateTrailingEdgeY(frame: Bitmap): Float? {
        val w = frame.width
        val h = frame.height
        val xStart = (w * 0.56f).toInt().coerceIn(0, w - 1)
        val xEnd = (w * 0.84f).toInt().coerceIn(xStart + 1, w)
        val plotTop = (h * 0.14f).toInt().coerceIn(0, h - 1)
        val plotBottom = (h * 0.74f).toInt().coerceIn(plotTop + 1, h)
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1)

        val xStep = ((xEnd - xStart) / 10).coerceAtLeast(1)
        val yStep = (plotHeight / 48).coerceAtLeast(1)

        var weightedY = 0f
        var weightSum = 0f
        var x = xStart
        while (x < xEnd) {
            var y = plotTop
            while (y < plotBottom) {
                val pixel = frame.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val sat = maxC - minC
                val lum = (r * 3 + g * 6 + b) / 10
                val isGreen = g - maxOf(r, b) >= 18 && g >= 85
                val isRed = r - maxOf(g, b) >= 18 && r >= 85
                val isBright = (sat >= 28 && maxC >= 125) || lum >= 185
                if (isGreen || isRed || isBright) {
                    val wgt = if (isBright && sat >= 45) 1.8f else 1.0f
                    weightedY += ((y - plotTop).toFloat() / plotHeight.toFloat()) * wgt
                    weightSum += wgt
                }
                y += yStep
            }
            x += xStep
        }
        return if (weightSum > 0f) weightedY / weightSum else null
    }

    private fun detectVisualTradeButtons(frame: Bitmap): List<VisualButtonCandidate> {
        val w = frame.width
        val h = frame.height
        if (w < 32 || h < 32) return emptyList()

        val yStart = (h * 0.62f).toInt().coerceIn(0, h - 1)
        val yEnd = (h * 0.96f).toInt().coerceIn(yStart + 1, h)
        val xStep = (w / 48).coerceAtLeast(1)
        val yStep = ((yEnd - yStart) / 24).coerceAtLeast(1)

        var greenX = 0f
        var greenY = 0f
        var greenCount = 0

        var redX = 0f
        var redY = 0f
        var redCount = 0

        var y = yStart
        while (y < yEnd) {
            var x = (w * 0.04f).toInt()
            val xMax = (w * 0.96f).toInt()
            while (x < xMax) {
                val p = frame.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                if (g - maxOf(r, b) >= 35 && g >= 95) {
                    greenX += x.toFloat() / w
                    greenY += y.toFloat() / h
                    greenCount++
                } else if (r - maxOf(g, b) >= 35 && r >= 105) {
                    redX += x.toFloat() / w
                    redY += y.toFloat() / h
                    redCount++
                }
                x += xStep
            }
            y += yStep
        }

        val candidates = mutableListOf<VisualButtonCandidate>()
        if (greenCount >= 8) {
            candidates += VisualButtonCandidate(
                action = "BUY",
                normX = (greenX / greenCount).coerceIn(0.05f, 0.95f),
                normY = (greenY / greenCount).coerceIn(0.55f, 0.96f),
            )
        }
        if (redCount >= 8) {
            candidates += VisualButtonCandidate(
                action = "SELL",
                normX = (redX / redCount).coerceIn(0.05f, 0.95f),
                normY = (redY / redCount).coerceIn(0.55f, 0.96f),
            )
        }
        return candidates
    }

    private fun inferAssetName(pageTitle: String, pageUrl: String): String {
        val pairMatch = Regex("""([A-Z]{3}\s*/\s*[A-Z]{3}(?:\s*\(OTC\))?)""").find(pageTitle)
        if (pairMatch != null) return pairMatch.groupValues[1].trim()
        val host = TrackerAndUrlEngine.normalizeHost(pageUrl)
        return when {
            !host.isNullOrBlank() -> host.substringBefore('.').replaceFirstChar { it.uppercase() }
            pageTitle.isNotBlank() -> pageTitle.take(22)
            else -> "Live Chart"
        }
    }

    private fun inferAccountMode(pageTitle: String, pageUrl: String): String {
        val combined = "$pageTitle $pageUrl".uppercase()
        return when {
            combined.contains("DEMO") -> "DEMO"
            combined.contains("REAL") -> "REAL"
            else -> "LIVE"
        }
    }
}
