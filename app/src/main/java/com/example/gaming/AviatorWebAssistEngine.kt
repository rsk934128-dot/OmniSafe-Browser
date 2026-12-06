package com.example.gaming

import com.example.browser.TradePilotHelper
import kotlin.math.roundToInt

data class AviatorDetectedButton(
    val action: String, // "CASHOUT" or "BET"
    val label: String,
    val normX: Float,
    val normY: Float,
    val enabled: Boolean,
)

data class AviatorWebDomSnapshot(
    val observedMultiplier: Float? = null,
    val cashOutButton: AviatorDetectedButton? = null,
    val betButton: AviatorDetectedButton? = null,
)

data class AviatorWebAssistUiState(
    val isPanelExpanded: Boolean = false,
    val isMonitoring: Boolean = false,
    val autoTapEnabled: Boolean = true,
    val targetCashOutX: Float = 2.00f,
    val observedMultiplier: Float? = null,
    val measuredClimbRatePerSec: Float = 0f,
    val detectedCashOutLabel: String? = null,
    val detectedCashOutNormX: Float? = null,
    val detectedCashOutNormY: Float? = null,
    val pinnedCustomNormX: Float? = null,
    val pinnedCustomNormY: Float? = null,
    val isPinningTapSpot: Boolean = false,
    val triggeredThisRound: Boolean = false,
    val lastTriggeredMultiplier: Float? = null,
    val lastTapNormX: Float? = null,
    val lastTapNormY: Float? = null,
    val triggerCountThisSession: Int = 0,
    val statusMessage: String = "Set your target multiplier & tap Start Assist on any web game tab.",
)

/**
 * On-device DOM multiplier reader & user-target auto-tap helper for third-party web crash games.
 * Works purely locally inside OnionShield WebView — does NOT claim to predict external server RNG.
 */
object AviatorWebAssistEngine {

    val AVIATOR_WEB_DOM_SCAN_SCRIPT: String = """
        (function() {
            try {
                var vw = window.innerWidth || document.documentElement.clientWidth || 1;
                var vh = window.innerHeight || document.documentElement.clientHeight || 1;
                var cashOutBtn = null;
                var betBtn = null;

                var clickables = document.querySelectorAll('button, [role="button"], a, [class*="btn"], [class*="button"]');
                for (var i = 0; i < clickables.length; i++) {
                    var el = clickables[i];
                    if (!el || !el.getBoundingClientRect) continue;
                    var raw = (el.innerText || el.textContent || el.getAttribute('aria-label') || '').replace(/\s+/g, ' ').trim();
                    if (!raw || raw.length > 48) continue;
                    var upper = raw.toUpperCase();
                    var rect = el.getBoundingClientRect();
                    if (!rect || rect.width < 24 || rect.height < 20) continue;
                    var cx = (rect.left + rect.width * 0.5) / vw;
                    var cy = (rect.top + rect.height * 0.5) / vh;
                    if (cx < 0.02 || cx > 0.98 || cy < 0.05 || cy > 0.98) continue;
                    var style = window.getComputedStyle ? window.getComputedStyle(el) : null;
                    if (style && (style.display === 'none' || style.visibility === 'hidden' || parseFloat(style.opacity || '1') < 0.1)) continue;
                    var disabled = !!(el.disabled || el.getAttribute('aria-disabled') === 'true' || /disabled/.test((el.className || '').toLowerCase()));

                    if (!cashOutBtn && /\b(CASH\s*OUT|CASHOUT|COLLECT|TAKE|WITHDRAW)\b/.test(upper)) {
                        cashOutBtn = {
                            action: 'CASHOUT',
                            label: raw.slice(0, 32),
                            normX: Number(cx.toFixed(4)),
                            normY: Number(cy.toFixed(4)),
                            enabled: !disabled
                        };
                    } else if (!betBtn && /\b(BET|PLACE\s*BET)\b/.test(upper) && !/CANCEL/.test(upper)) {
                        betBtn = {
                            action: 'BET',
                            label: raw.slice(0, 32),
                            normX: Number(cx.toFixed(4)),
                            normY: Number(cy.toFixed(4)),
                            enabled: !disabled
                        };
                    }
                    if (cashOutBtn && betBtn) break;
                }

                var bestMult = null;
                var bestScore = -1;
                var multNodes = document.querySelectorAll('div, span, p, strong, b, h1, h2, h3, h4');
                for (var j = 0; j < multNodes.length && j < 450; j++) {
                    var n = multNodes[j];
                    if (!n || !n.getBoundingClientRect) continue;
                    var t = (n.innerText || n.textContent || '').replace(/\s+/g, ' ').trim();
                    if (!t || t.length > 16) continue;
                    var match = t.match(/^(\d{1,3}(?:\.\d{1,2})?)\s*[xX×]$/);
                    if (!match) continue;
                    var val = parseFloat(match[1]);
                    if (!isFinite(val) || val < 1.0 || val > 999.0) continue;
                    var nr = n.getBoundingClientRect();
                    if (!nr || nr.width <= 0 || nr.height <= 0) continue;
                    var st = window.getComputedStyle ? window.getComputedStyle(n) : null;
                    if (st && (st.display === 'none' || st.visibility === 'hidden')) continue;
                    var fontSize = st ? (parseFloat(st.fontSize) || 14) : 14;
                    var ncy = (nr.top + nr.height * 0.5) / vh;
                    if (ncy < 0.08 || ncy > 0.85) continue;
                    var clsStr = (n.className && typeof n.className === 'string') ? n.className.toLowerCase() : '';
                    var score = fontSize + (/(mult|coef|crash|payout|factor|flight|odds)/.test(clsStr) ? 30 : 0) + (fontSize >= 24 ? 20 : 0);
                    if (score > bestScore) {
                        bestScore = score;
                        bestMult = val;
                    }
                }

                return JSON.stringify({
                    observedMultiplier: bestMult,
                    cashOutButton: cashOutBtn,
                    betButton: betBtn
                });
            } catch (e) {
                return '{"observedMultiplier":null,"cashOutButton":null,"betButton":null}';
            }
        })();
    """.trimIndent()

    fun parseMultiplierText(raw: String): Float? {
        val cleaned = raw.trim()
        val match = Regex("""^(\d{1,3}(?:\.\d{1,2})?)\s*[xX×]$""").matchEntire(cleaned) ?: return null
        val value = match.groupValues[1].toFloatOrNull() ?: return null
        return if (value in 1.00f..999.0f) (value * 100f).roundToInt() / 100f else null
    }

    fun parseDomSnapshotJson(rawEvalResult: String?): AviatorWebDomSnapshot {
        val unwrapped = TradePilotHelper.unwrapJsEvalString(rawEvalResult)
        if (unwrapped.isBlank() || !unwrapped.startsWith("{")) {
            return AviatorWebDomSnapshot()
        }
        val observed = Regex(""""observedMultiplier"\s*:\s*(\d+(?:\.\d+)?)""")
            .find(unwrapped)?.groupValues?.getOrNull(1)?.toFloatOrNull()
            ?.takeIf { it in 1.00f..999.0f }

        val cashOut = parseButtonObject(unwrapped, "cashOutButton", "CASHOUT")
        val bet = parseButtonObject(unwrapped, "betButton", "BET")
        return AviatorWebDomSnapshot(
            observedMultiplier = observed,
            cashOutButton = cashOut,
            betButton = bet,
        )
    }

    private fun parseButtonObject(json: String, fieldName: String, defaultAction: String): AviatorDetectedButton? {
        val block = Regex(""""$fieldName"\s*:\s*\{([^}]*)\}""")
            .find(json)?.groupValues?.getOrNull(1) ?: return null
        val normX = Regex(""""normX"\s*:\s*(-?\d+(?:\.\d+)?)""")
            .find(block)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return null
        val normY = Regex(""""normY"\s*:\s*(-?\d+(?:\.\d+)?)""")
            .find(block)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return null
        val enabled = Regex(""""enabled"\s*:\s*(true|false)""", RegexOption.IGNORE_CASE)
            .find(block)?.groupValues?.getOrNull(1)?.lowercase()?.toBooleanStrictOrNull() ?: true
        val label = Regex(""""label"\s*:\s*"([^"\\]*)"""")
            .find(block)?.groupValues?.getOrNull(1).orEmpty().ifBlank { defaultAction }
        return AviatorDetectedButton(
            action = defaultAction,
            label = label,
            normX = normX.coerceIn(0.02f, 0.98f),
            normY = normY.coerceIn(0.05f, 0.98f),
            enabled = enabled,
        )
    }

    fun evaluateTargetHit(
        observedMultiplier: Float?,
        targetCashOutX: Float,
        alreadyTriggeredThisRound: Boolean,
    ): Boolean {
        if (alreadyTriggeredThisRound || observedMultiplier == null) return false
        return observedMultiplier >= targetCashOutX.coerceAtLeast(1.05f)
    }

    fun shouldResetRoundTrigger(
        previousMultiplier: Float?,
        currentMultiplier: Float?,
    ): Boolean {
        if (previousMultiplier == null) return false
        if (currentMultiplier == null) return previousMultiplier > 1.05f
        return currentMultiplier < 1.10f && previousMultiplier > 1.25f
    }

    fun resolveTapTarget(state: AviatorWebAssistUiState): Pair<Float, Float>? {
        val dx = state.detectedCashOutNormX
        val dy = state.detectedCashOutNormY
        if (dx != null && dy != null) return dx to dy
        val px = state.pinnedCustomNormX
        val py = state.pinnedCustomNormY
        if (px != null && py != null) return px to py
        return null
    }
}
