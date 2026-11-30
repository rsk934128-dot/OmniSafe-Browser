package com.example.browser

import com.example.data.BrowserMode

enum class AgentActionType {
    OPEN_URL,
    SEARCH_WEB,
    NEW_TAB,
    GO_BACK,
    GO_FORWARD,
    RELOAD,
    CLICK_ELEMENT,
    TYPE_TEXT,
    SCROLL_PAGE,
    SWITCH_MODE,
    SET_PRIVACY_SHIELD,
    BOOKMARK_PAGE,
    OPEN_TRADE_PILOT,
    WAIT,
    DONE,
}

data class AgentDomElement(
    val index: Int,
    val tag: String,
    val role: String,
    val text: String,
    val inputType: String,
    val value: String,
    val normX: Float,
    val normY: Float,
    val isEditable: Boolean,
)

data class AgentStepDecision(
    val action: AgentActionType = AgentActionType.DONE,
    val thought: String = "",
    val targetIndex: Int? = null,
    val textValue: String = "",
    val urlOrQuery: String = "",
    val toggleValue: Boolean = true,
    val scrollDirection: String = "DOWN",
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val submitAfterType: Boolean = true,
    val finalAnswer: String = "",
)

data class AgentStepRecord(
    val stepNumber: Int,
    val actionLabel: String,
    val thought: String,
    val outcome: String,
    val isSuccess: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class BrowserAgentObservation(
    val url: String,
    val title: String,
    val isStartPage: Boolean,
    val browserMode: BrowserMode,
    val torConnected: Boolean,
    val trackersBlocked: Int,
    val scriptsBlocked: Int,
    val activeShieldSummary: String,
    val openTabsCount: Int,
    val visibleText: String,
    val domElements: List<AgentDomElement>,
    val recentSteps: List<AgentStepRecord>,
)

object AutonomousAgentEngine {

    const val AGENT_SYSTEM_INSTRUCTION: String =
        "You are OnionShield Core AI, an autonomous browser and privacy automation agent built directly inside the OnionShield app. " +
            "Your job is to complete the user's goal step-by-step on your own using the browser tools available to you. " +
            "Always match the user's language (if the user writes in Bengali, write your thoughts and finalAnswer in natural Bengali; if English, write in clear English). " +
            "Rules:\n" +
            "1. Inspect the current URL, active mode (Surface vs Tor .onion), privacy shields, visible webpage text, numbered DOM interactive elements [0..N], and screenshot.\n" +
            "2. Choose ONE concrete next action per step:\n" +
            "   - OPEN_URL: Open an exact URL (https://... or .onion) in urlOrQuery.\n" +
            "   - SEARCH_WEB: Search the web for a query in urlOrQuery (uses active browser search engine).\n" +
            "   - NEW_TAB: Open a new tab (optionally with urlOrQuery).\n" +
            "   - CLICK_ELEMENT: Click an interactive DOM element on the current page by setting targetIndex (from the numbered DOM list) and/or normalizedX/normalizedY (0.0-1.0).\n" +
            "   - TYPE_TEXT: Type textValue into an editable DOM field specified by targetIndex (or normalizedX/normalizedY); set submitAfterType=true to submit/press Enter when appropriate.\n" +
            "   - SCROLL_PAGE: Scroll the webpage (scrollDirection: DOWN, UP, TOP, or BOTTOM).\n" +
            "   - GO_BACK / GO_FORWARD / RELOAD: Browser history navigation.\n" +
            "   - SWITCH_MODE: Switch between SURFACE and TOR_ONION (put 'TOR_ONION' or 'SURFACE' in urlOrQuery).\n" +
            "   - SET_PRIVACY_SHIELD: Configure privacy/browser settings. Put target setting in urlOrQuery ('MAX_PRIVACY', 'DEFAULT_PRIVACY', 'NOSCRIPT', 'ADBLOCK', 'WEBRTC', 'HTTPS', 'FINGERPRINT', 'DARK_THEME', 'BG_MEDIA') and toggleValue=true/false.\n" +
            "   - BOOKMARK_PAGE: Bookmark the current page.\n" +
            "   - OPEN_TRADE_PILOT: Open the AI Screen Trade Pilot HUD on the current trading page.\n" +
            "   - WAIT: Wait briefly for page load or JS updates before continuing.\n" +
            "   - DONE: Call ONLY when the user's goal has been fulfilled (or cannot proceed further). Put a clear, helpful finalAnswer summarizing what you completed or found.\n" +
            "3. Never repeat the exact same failing action twice in a row — adapt by scrolling, picking another element, or navigating directly.\n" +
            "4. Keep thoughts concise (1 sentence) so the user can follow your autonomous progress live."

    val DOM_INTERACTABLES_SCAN_SCRIPT: String = """
        (function(){
          try {
            var vw = Math.max(window.innerWidth || 0, document.documentElement.clientWidth || 0, 360);
            var vh = Math.max(window.innerHeight || 0, document.documentElement.clientHeight || 0, 640);
            var selector = 'a[href],button,input,textarea,select,[role="button"],[role="link"],[role="textbox"],[contenteditable="true"],summary';
            var nodes = Array.prototype.slice.call(document.querySelectorAll(selector));
            var out = [];
            for (var i = 0; i < nodes.length && out.length < 45; i++) {
              var el = nodes[i];
              var rect = el.getBoundingClientRect();
              if (!rect || rect.width < 10 || rect.height < 10) continue;
              if (rect.bottom < -40 || rect.top > vh + 120 || rect.right < 0 || rect.left > vw) continue;
              var style = window.getComputedStyle(el);
              if (style && (style.visibility === 'hidden' || style.display === 'none' || parseFloat(style.opacity || '1') === 0)) continue;
              var tag = (el.tagName || '').toLowerCase();
              var type = (el.getAttribute('type') || '').toLowerCase();
              if (tag === 'input' && type === 'hidden') continue;
              var isEditable = tag === 'textarea' || el.isContentEditable || (tag === 'input' && ['button','submit','reset','checkbox','radio','file','image'].indexOf(type) === -1);
              var rawText = (el.innerText || el.textContent || el.getAttribute('aria-label') || el.getAttribute('title') || el.getAttribute('placeholder') || el.getAttribute('name') || '').replace(/\s+/g, ' ').trim();
              if (!rawText && !isEditable) continue;
              var curVal = '';
              try {
                if (typeof el.value === 'string' && type !== 'password') curVal = el.value.slice(0, 40);
              } catch(_) {}
              var cx = Math.max(0.02, Math.min(0.98, (rect.left + rect.width * 0.5) / vw));
              var cy = Math.max(0.02, Math.min(0.98, (rect.top + rect.height * 0.5) / vh));
              out.push({
                index: out.length,
                tag: tag,
                role: (el.getAttribute('role') || '').toLowerCase(),
                text: rawText.slice(0, 64),
                inputType: type,
                value: curVal,
                normX: Number(cx.toFixed(3)),
                normY: Number(cy.toFixed(3)),
                isEditable: !!isEditable
              });
            }
            return JSON.stringify(out);
          } catch(e) {
            return '[]';
          }
        })();
    """.trimIndent()

    private fun quoteJsString(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                else -> append(ch)
            }
        }
        append('"')
    }

    fun buildDomTypeScript(
        normX: Float,
        normY: Float,
        textToType: String,
        submitAfterType: Boolean,
    ): String {
        val safeText = quoteJsString(textToType)
        val clampedX = normX.coerceIn(0.02f, 0.98f)
        val clampedY = normY.coerceIn(0.02f, 0.98f)
        return """
            (function(){
              try {
                var vw = Math.max(window.innerWidth || 0, document.documentElement.clientWidth || 0, 360);
                var vh = Math.max(window.innerHeight || 0, document.documentElement.clientHeight || 0, 640);
                var px = vw * $clampedX;
                var py = vh * $clampedY;
                var el = document.elementFromPoint(px, py);
                var findEditable = function(node){
                  var cur = node;
                  for (var d = 0; d < 5 && cur; d++) {
                    var t = (cur.tagName || '').toLowerCase();
                    if (t === 'input' || t === 'textarea' || cur.isContentEditable) return cur;
                    cur = cur.parentElement;
                  }
                  return null;
                };
                var target = findEditable(el);
                if (!target && document.activeElement) {
                  target = findEditable(document.activeElement);
                }
                if (!target) {
                  var inputs = document.querySelectorAll('input:not([type="hidden"]):not([type="button"]):not([type="submit"]),textarea,[contenteditable="true"]');
                  for (var i = 0; i < inputs.length; i++) {
                    var r = inputs[i].getBoundingClientRect();
                    if (r && r.width > 20 && r.height > 12) { target = inputs[i]; break; }
                  }
                }
                if (!target) return 'NO_INPUT';
                target.scrollIntoView({block:'center', inline:'center'});
                target.focus();
                var val = $safeText;
                var tag = (target.tagName || '').toLowerCase();
                if (target.isContentEditable) {
                  target.innerText = val;
                } else {
                  var proto = tag === 'textarea' ? window.HTMLTextAreaElement.prototype : window.HTMLInputElement.prototype;
                  var desc = Object.getOwnPropertyDescriptor(proto, 'value');
                  if (desc && desc.set) desc.set.call(target, val); else target.value = val;
                }
                target.dispatchEvent(new Event('input', { bubbles: true }));
                target.dispatchEvent(new Event('change', { bubbles: true }));
                if (${if (submitAfterType) "true" else "false"}) {
                  target.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                  target.dispatchEvent(new KeyboardEvent('keyup', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                  var form = target.form || target.closest('form');
                  if (form) {
                    var submitBtn = form.querySelector('button[type="submit"],input[type="submit"]');
                    if (submitBtn) submitBtn.click(); else if (typeof form.requestSubmit === 'function') form.requestSubmit(); else form.submit();
                  }
                }
                return 'TYPED_OK';
              } catch(e) {
                return 'ERR';
              }
            })();
        """.trimIndent()
    }

    fun buildDomScrollScript(direction: String): String {
        return when (direction.trim().uppercase()) {
            "UP" -> "(function(){ window.scrollBy({top: -Math.round((window.innerHeight||600)*0.72), behavior:'smooth'}); return 'OK'; })();"
            "TOP" -> "(function(){ window.scrollTo({top: 0, behavior:'smooth'}); return 'OK'; })();"
            "BOTTOM" -> "(function(){ window.scrollTo({top: document.documentElement.scrollHeight || document.body.scrollHeight || 5000, behavior:'smooth'}); return 'OK'; })();"
            else -> "(function(){ window.scrollBy({top: Math.round((window.innerHeight||600)*0.72), behavior:'smooth'}); return 'OK'; })();"
        }
    }

    fun buildDomClickScript(normX: Float, normY: Float): String {
        val clampedX = normX.coerceIn(0.02f, 0.98f)
        val clampedY = normY.coerceIn(0.02f, 0.98f)
        return """
            (function(){
              try {
                var vw = Math.max(window.innerWidth || 0, document.documentElement.clientWidth || 0, 360);
                var vh = Math.max(window.innerHeight || 0, document.documentElement.clientHeight || 0, 640);
                var el = document.elementFromPoint(vw * $clampedX, vh * $clampedY);
                if (!el) return 'NO_EL';
                var clickable = el.closest('a,button,[role="button"],[role="link"],input,select,summary') || el;
                if (typeof clickable.click === 'function') clickable.click();
                return 'CLICKED_DOM';
              } catch(e) {
                return 'ERR';
              }
            })();
        """.trimIndent()
    }

    fun parseDomElementsJson(rawEvalJson: String?): List<AgentDomElement> {
        val unwrapped = TradePilotHelper.unwrapJsEvalString(rawEvalJson).trim()
        if (!unwrapped.startsWith("[")) return emptyList()
        val results = mutableListOf<AgentDomElement>()
        var inString = false
        var escaped = false
        var objStart = -1
        var depth = 0
        for (i in unwrapped.indices) {
            val ch = unwrapped[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (inString) continue
            if (ch == '{') {
                if (depth == 0) objStart = i
                depth++
            } else if (ch == '}') {
                depth--
                if (depth == 0 && objStart >= 0) {
                    val map = TradePilotHelper.parseFlatJsonObject(unwrapped.substring(objStart, i + 1))
                    val idx = map["index"]?.toIntOrNull() ?: results.size
                    val tag = map["tag"].orEmpty().ifBlank { "el" }
                    val role = map["role"].orEmpty()
                    val text = map["text"].orEmpty().trim()
                    val inputType = map["inputType"].orEmpty()
                    val value = map["value"].orEmpty()
                    val nx = (map["normX"]?.toFloatOrNull() ?: 0.5f).coerceIn(0.02f, 0.98f)
                    val ny = (map["normY"]?.toFloatOrNull() ?: 0.5f).coerceIn(0.02f, 0.98f)
                    val editable = map["isEditable"]?.equals("true", ignoreCase = true) == true
                    results.add(
                        AgentDomElement(
                            index = idx,
                            tag = tag,
                            role = role,
                            text = text,
                            inputType = inputType,
                            value = value,
                            normX = nx,
                            normY = ny,
                            isEditable = editable,
                        ),
                    )
                    objStart = -1
                }
            }
        }
        return results
    }

    fun formatDomElementsForPrompt(elements: List<AgentDomElement>): String {
        if (elements.isEmpty()) return "None detected (page may be Start Page or still loading)."
        return elements.take(35).joinToString("\n") { el ->
            val kind = buildString {
                append(el.tag)
                if (el.inputType.isNotBlank()) append("[${el.inputType}]")
                if (el.role.isNotBlank()) append("(${el.role})")
                if (el.isEditable) append("{EDITABLE}")
            }
            val valPart = if (el.value.isNotBlank()) " val=\"${el.value}\"" else ""
            "[${el.index}] $kind \"${el.text}\"$valPart @ (${el.normX}, ${el.normY})"
        }
    }

    fun buildAgentStepPrompt(
        userGoal: String,
        observation: BrowserAgentObservation,
        stepNumber: Int,
        maxSteps: Int,
    ): String = buildString {
        appendLine("USER GOAL: $userGoal")
        appendLine("CURRENT STEP: $stepNumber of $maxSteps")
        appendLine()
        appendLine("--- CURRENT BROWSER STATE ---")
        appendLine("URL: ${observation.url}")
        appendLine("Title: ${observation.title}")
        appendLine("On Start Page: ${observation.isStartPage}")
        appendLine("Mode: ${observation.browserMode.name} | Tor Connected: ${observation.torConnected} | Open Tabs: ${observation.openTabsCount}")
        appendLine("Active Privacy Shields: ${observation.activeShieldSummary}")
        appendLine("Trackers Blocked: ${observation.trackersBlocked} | Scripts Blocked: ${observation.scriptsBlocked}")
        if (observation.recentSteps.isNotEmpty()) {
            appendLine()
            appendLine("--- PREVIOUS STEPS EXECUTED ---")
            observation.recentSteps.takeLast(6).forEach { prev ->
                appendLine("Step ${prev.stepNumber}: ${prev.actionLabel} -> ${prev.outcome}")
            }
        }
        if (!observation.isStartPage) {
            appendLine()
            appendLine("--- INTERACTIVE PAGE ELEMENTS ---")
            appendLine(formatDomElementsForPrompt(observation.domElements))
            if (observation.visibleText.isNotBlank()) {
                appendLine()
                appendLine("--- VISIBLE PAGE TEXT EXCERPT ---")
                appendLine(observation.visibleText.take(2600))
            }
        }
        appendLine()
        appendLine("Decide the single best next action to accomplish USER GOAL, or DONE if finished.")
    }

    fun parseAgentStepDecisionJson(rawJson: String): AgentStepDecision {
        val map = TradePilotHelper.parseFlatJsonObject(rawJson)
        val rawAction = map["action"]?.trim()?.uppercase().orEmpty().ifBlank { "DONE" }
        val action = AgentActionType.entries.firstOrNull { it.name == rawAction } ?: AgentActionType.DONE
        val thought = map["thought"]?.trim().orEmpty()
        val targetIdx = map["targetIndex"]?.toDoubleOrNull()?.toInt()?.takeIf { it >= 0 }
        val textValue = map["textValue"] ?: ""
        val urlOrQuery = map["urlOrQuery"]?.trim().orEmpty()
        val toggleValue = map["toggleValue"]?.trim()?.lowercase()?.let {
            it != "false" && it != "0" && it != "off"
        } ?: true
        val scrollDir = map["scrollDirection"]?.trim()?.uppercase()?.ifBlank { "DOWN" } ?: "DOWN"
        val rawX = map["normalizedX"]?.toFloatOrNull() ?: 0.5f
        val rawY = map["normalizedY"]?.toFloatOrNull() ?: 0.5f
        val normX = if (rawX.isNaN()) 0.5f else rawX.coerceIn(0.02f, 0.98f)
        val normY = if (rawY.isNaN()) 0.5f else rawY.coerceIn(0.02f, 0.98f)
        val submitAfterType = map["submitAfterType"]?.trim()?.lowercase()?.let {
            it != "false" && it != "0"
        } ?: true
        val finalAnswer = map["finalAnswer"]?.trim().orEmpty()

        return AgentStepDecision(
            action = action,
            thought = thought,
            targetIndex = targetIdx,
            textValue = textValue,
            urlOrQuery = urlOrQuery,
            toggleValue = toggleValue,
            scrollDirection = scrollDir,
            normX = normX,
            normY = normY,
            submitAfterType = submitAfterType,
            finalAnswer = finalAnswer,
        )
    }

    fun resolveElementCoordinates(
        decision: AgentStepDecision,
        elements: List<AgentDomElement>,
    ): Pair<Float, Float> {
        val matched = decision.targetIndex?.let { idx ->
            elements.firstOrNull { it.index == idx }
        }
        return if (matched != null) {
            matched.normX to matched.normY
        } else {
            decision.normX.coerceIn(0.02f, 0.98f) to decision.normY.coerceIn(0.02f, 0.98f)
        }
    }

    /**
     * Deterministic on-device router used ONLY when cloud Gemini fails with a billing/connection
     * restriction, allowing direct local browser, Tor, privacy shield, tab, scroll, and search
     * commands to execute immediately without cloud billing. Returns null for open-ended AI tasks.
     */
    fun tryPlanDirectDeviceFallbackStep(
        userGoal: String,
        observation: BrowserAgentObservation,
    ): AgentStepDecision? {
        val raw = userGoal.trim()
        if (raw.isEmpty()) return null
        val lower = raw.lowercase()
        val isBengali = raw.any { it in '\u0980'..'\u09FF' }

        val urlMatch = Regex("""(?:https?://)?(?:[a-zA-Z0-9-]+\.)+(?:[a-zA-Z]{2,}|onion)(?:/[^\s]*)?""", RegexOption.IGNORE_CASE)
            .find(raw)
            ?.value
            ?.trim()

        if (lower.contains("trade pilot") || lower.contains("ট্রেড পাইলট") || lower.contains("ট্রেড")) {
            return AgentStepDecision(
                action = AgentActionType.OPEN_TRADE_PILOT,
                thought = if (isBengali) "লোকাল ব্রাউজার কমান্ড দিয়ে AI Trade Pilot খোলা হচ্ছে।" else "Opening AI Trade Pilot directly on device.",
                finalAnswer = if (isBengali) "AI Trade Pilot খোলা হয়েছে।" else "AI Trade Pilot opened.",
            )
        }

        if (lower.contains("max privacy") || lower.contains("সর্বোচ্চ প্রাইভেসি") || lower.contains("প্রাইভেসি অন")) {
            return AgentStepDecision(
                action = AgentActionType.SET_PRIVACY_SHIELD,
                urlOrQuery = "MAX_PRIVACY",
                toggleValue = true,
                thought = if (isBengali) "সর্বোচ্চ প্রাইভেসি শিল্ড চালু করা হচ্ছে।" else "Enabling maximum privacy shield locally.",
                finalAnswer = if (isBengali) "সর্বোচ্চ প্রাইভেসি শিল্ড চালু করা হয়েছে।" else "Maximum privacy shield enabled.",
            )
        }

        if (lower.contains("tor") || lower.contains("টর") || lower.contains("onion")) {
            val turnOff = lower.contains("surface") || lower.contains("সার্ফেস") ||
                lower.contains("off") || lower.contains("বন্ধ") || lower.contains("disable")
            val targetMode = if (turnOff) "SURFACE" else "TOR_ONION"
            return AgentStepDecision(
                action = AgentActionType.SWITCH_MODE,
                urlOrQuery = targetMode,
                thought = if (isBengali) "ব্রাউজার মোড পরিবর্তন করা হচ্ছে ($targetMode)।" else "Switching browser mode to $targetMode.",
                finalAnswer = if (isBengali) "ব্রাউজার মোড $targetMode-এ পরিবর্তন করা হয়েছে।" else "Browser mode switched to $targetMode.",
            )
        }

        if (lower.contains("surface") || lower.contains("সার্ফেস")) {
            return AgentStepDecision(
                action = AgentActionType.SWITCH_MODE,
                urlOrQuery = "SURFACE",
                thought = if (isBengali) "Surface মোডে পরিবর্তন করা হচ্ছে।" else "Switching to Surface browser mode.",
                finalAnswer = if (isBengali) "Surface মোড চালু করা হয়েছে।" else "Switched to Surface mode.",
            )
        }

        if (lower.contains("new tab") || lower.contains("নতুন ট্যাব")) {
            return AgentStepDecision(
                action = AgentActionType.NEW_TAB,
                urlOrQuery = urlMatch.orEmpty(),
                thought = if (isBengali) "নতুন ট্যাব খোলা হচ্ছে।" else "Opening a new browser tab.",
                finalAnswer = if (isBengali) "নতুন ট্যাব খোলা হয়েছে।" else "Opened a new browser tab.",
            )
        }

        if (lower.contains("bookmark") || lower.contains("বুকমার্ক")) {
            return AgentStepDecision(
                action = AgentActionType.BOOKMARK_PAGE,
                thought = if (isBengali) "বর্তমান পেজ বুকমার্ক করা হচ্ছে।" else "Bookmarking current page.",
                finalAnswer = if (isBengali) "পেজটি বুকমার্ক করা হয়েছে।" else "Page bookmarked.",
            )
        }

        if (lower == "reload" || lower == "refresh" || lower.contains("রিলোড") || lower.contains("রিফ্রেশ")) {
            return AgentStepDecision(
                action = AgentActionType.RELOAD,
                thought = if (isBengali) "পেজ রিলোড করা হচ্ছে।" else "Reloading current page.",
                finalAnswer = if (isBengali) "পেজ রিলোড সম্পন্ন।" else "Page reloaded.",
            )
        }

        if (lower == "back" || lower == "go back" || lower.contains("পিছনে")) {
            return AgentStepDecision(
                action = AgentActionType.GO_BACK,
                thought = if (isBengali) "আগের পেজে ফিরে যাওয়া হচ্ছে।" else "Navigating back.",
                finalAnswer = if (isBengali) "আগের পেজে ফিরে যাওয়া হয়েছে।" else "Navigated back.",
            )
        }

        if (lower == "forward" || lower == "go forward" || lower.contains("সামনে")) {
            return AgentStepDecision(
                action = AgentActionType.GO_FORWARD,
                thought = if (isBengali) "পরবর্তী পেজে যাওয়া হচ্ছে।" else "Navigating forward.",
                finalAnswer = if (isBengali) "পরবর্তী পেজে যাওয়া হয়েছে।" else "Navigated forward.",
            )
        }

        if (!observation.isStartPage && (lower.contains("scroll") || lower.contains("স্ক্রল"))) {
            val dir = when {
                lower.contains("up") || lower.contains("উপরে") -> "UP"
                lower.contains("top") -> "TOP"
                lower.contains("bottom") || lower.contains("নিচে") -> "BOTTOM"
                else -> "DOWN"
            }
            return AgentStepDecision(
                action = AgentActionType.SCROLL_PAGE,
                scrollDirection = dir,
                thought = if (isBengali) "পেজ স্ক্রল করা হচ্ছে ($dir)।" else "Scrolling page ($dir).",
                finalAnswer = if (isBengali) "পেজ স্ক্রল করা হয়েছে।" else "Scrolled page ($dir).",
            )
        }

        if (urlMatch != null) {
            return AgentStepDecision(
                action = AgentActionType.OPEN_URL,
                urlOrQuery = urlMatch,
                thought = if (isBengali) "$urlMatch ওপেন করা হচ্ছে।" else "Opening $urlMatch directly.",
                finalAnswer = if (isBengali) "$urlMatch ওপেন করা হয়েছে।" else "Opened $urlMatch.",
            )
        }

        if (lower.contains("youtube") || lower.contains("ইউটিউব")) {
            val ytQuery = raw
                .replace(Regex("""(?i)\byoutube\b"""), " ")
                .replace("ইউটিউব", " ")
                .replace(Regex("""(?i)\b(search|find|open|for|on|in|play)\b"""), " ")
                .replace(Regex("""(?:সার্চ|খোঁজো|খুঁজে দাও|খোলো|খুলুন|ওপেন|চালাও|চালান|করে|করো|করুন|দিয়ে|থেকে|দাও)"""), " ")
                .replace(Regex("""(?:^|\s)এ(?:\s|$)"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            val targetUrl = if (ytQuery.isNotBlank()) {
                val encoded = java.net.URLEncoder.encode(ytQuery, "UTF-8")
                "https://m.youtube.com/results?search_query=$encoded"
            } else {
                "https://m.youtube.com"
            }
            return AgentStepDecision(
                action = AgentActionType.OPEN_URL,
                urlOrQuery = targetUrl,
                thought = if (ytQuery.isNotBlank()) {
                    if (isBengali) "YouTube-এ \"$ytQuery\" সার্চ করে খোলা হচ্ছে।" else "Searching YouTube for \"$ytQuery\"."
                } else {
                    if (isBengali) "YouTube খোলা হচ্ছে।" else "Opening YouTube."
                },
                finalAnswer = if (ytQuery.isNotBlank()) {
                    if (isBengali) "YouTube-এ \"$ytQuery\" খোলা হয়েছে।" else "Opened YouTube search for \"$ytQuery\"."
                } else {
                    if (isBengali) "YouTube খোলা হয়েছে।" else "Opened YouTube."
                },
            )
        }

        val searchPrefixes = listOf("search ", "find ", "google ", "সার্চ ", "খোঁজো ", "খুঁজে দাও ")
        val matchedPrefix = searchPrefixes.firstOrNull { lower.startsWith(it) }
        val isExplicitSearch = matchedPrefix != null || lower.contains("search ") || lower.contains("সার্চ")
        if (isExplicitSearch) {
            val cleanedQuery = raw
                .replace(Regex("""^(?:search|find|google)\s+(?:for\s+)?""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""(?:সার্চ করো|সার্চ করুন|সার্চ দাও|সার্চ|খোঁজো|খুঁজে দাও)"""), "")
                .trim()
                .ifBlank { raw }
            return AgentStepDecision(
                action = AgentActionType.SEARCH_WEB,
                urlOrQuery = cleanedQuery,
                thought = if (isBengali) "\"$cleanedQuery\" ওয়েবে সার্চ করা হচ্ছে।" else "Searching the web for \"$cleanedQuery\".",
                finalAnswer = if (isBengali) "\"$cleanedQuery\" সার্চ শুরু করা হয়েছে।" else "Started web search for \"$cleanedQuery\".",
            )
        }

        return null
    }
}
