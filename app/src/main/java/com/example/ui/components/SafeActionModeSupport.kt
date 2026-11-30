package com.example.ui.components

import android.graphics.Rect as AndroidRect
import android.view.ActionMode
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * Wraps an [ActionMode] returned by `View.startActionMode` so `finish()` can execute at most
 * once even if both Compose/Chromium and Android's `DecorView` attempt to tear down the same
 * `FloatingActionMode` concurrently during focus changes, paste actions, or view detachment.
 */
class IdempotentActionMode(
    private val delegate: ActionMode,
    private val finishedGuard: AtomicBoolean,
) : ActionMode() {

    override fun setTitle(title: CharSequence?) {
        delegate.title = title
    }

    override fun setTitle(resId: Int) {
        delegate.setTitle(resId)
    }

    override fun setSubtitle(subtitle: CharSequence?) {
        delegate.subtitle = subtitle
    }

    override fun setSubtitle(resId: Int) {
        delegate.setSubtitle(resId)
    }

    override fun setTitleOptionalHint(titleOptional: Boolean) {
        delegate.titleOptionalHint = titleOptional
    }

    override fun getTitleOptionalHint(): Boolean = delegate.titleOptionalHint

    override fun isTitleOptional(): Boolean = delegate.isTitleOptional

    override fun setCustomView(view: View?) {
        delegate.customView = view
    }

    override fun getCustomView(): View? = delegate.customView

    override fun invalidate() {
        if (!finishedGuard.get()) {
            runCatching { delegate.invalidate() }
        }
    }

    override fun invalidateContentRect() {
        if (!finishedGuard.get()) {
            runCatching { delegate.invalidateContentRect() }
        }
    }

    override fun hide(duration: Long) {
        if (!finishedGuard.get()) {
            runCatching { delegate.hide(duration) }
        }
    }

    override fun finish() {
        if (finishedGuard.compareAndSet(false, true)) {
            runCatching { delegate.finish() }
        }
    }

    override fun getMenu(): Menu? = delegate.menu

    override fun getTitle(): CharSequence? = delegate.title

    override fun getSubtitle(): CharSequence? = delegate.subtitle

    override fun getMenuInflater(): MenuInflater = delegate.menuInflater

    override fun getTag(): Any? = delegate.tag

    override fun setTag(tag: Any?) {
        delegate.tag = tag
    }

    override fun getType(): Int = delegate.type

    override fun setType(type: Int) {
        delegate.type = type
    }
}

/**
 * [ActionMode.Callback2] proxy that notifies [onDestroyed] when `DecorView` tears down the
 * active [ActionMode] so later `finish()` calls become safe no-ops.
 */
class SafeActionModeCallback2(
    private val delegate: ActionMode.Callback,
    private val onDestroyed: (ActionMode?) -> Unit,
) : ActionMode.Callback2() {

    override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean =
        delegate.onCreateActionMode(mode, menu)

    override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean =
        delegate.onPrepareActionMode(mode, menu)

    override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean =
        delegate.onActionItemClicked(mode, item)

    override fun onDestroyActionMode(mode: ActionMode?) {
        onDestroyed(mode)
        delegate.onDestroyActionMode(mode)
    }

    override fun onGetContentRect(mode: ActionMode?, view: View?, outRect: AndroidRect?) {
        val cb2 = delegate as? ActionMode.Callback2
        if (cb2 != null) {
            cb2.onGetContentRect(mode, view, outRect)
        } else {
            super.onGetContentRect(mode, view, outRect)
        }
    }
}

/**
 * Drop-in [TextToolbar] implementation for Compose text inputs and selection containers that
 * guarantees `FloatingActionMode.finish()` is never invoked twice or after `DecorView` detachment.
 */
class SafeTextToolbar(
    private val view: View,
) : TextToolbar {

    private var actionMode: ActionMode? = null
    private var modeFinishedGuard = AtomicBoolean(true)
    private var selectionRect: Rect = Rect.Zero
    private var onCopyRequested: (() -> Unit)? = null
    private var onPasteRequested: (() -> Unit)? = null
    private var onCutRequested: (() -> Unit)? = null
    private var onSelectAllRequested: (() -> Unit)? = null

    override var status: TextToolbarStatus = TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        this.selectionRect = rect
        this.onCopyRequested = onCopyRequested
        this.onPasteRequested = onPasteRequested
        this.onCutRequested = onCutRequested
        this.onSelectAllRequested = onSelectAllRequested

        if (!view.isAttachedToWindow) {
            status = TextToolbarStatus.Hidden
            return
        }

        val existing = actionMode
        if (existing == null || modeFinishedGuard.get()) {
            val sessionFinished = AtomicBoolean(false)
            modeFinishedGuard = sessionFinished
            status = TextToolbarStatus.Shown
            val callback = FloatingToolbarCallback(sessionFinished)
            val started = runCatching {
                view.startActionMode(callback, ActionMode.TYPE_FLOATING)
            }.getOrNull()
            if (started != null && !sessionFinished.get()) {
                actionMode = started
            } else {
                sessionFinished.set(true)
                actionMode = null
                status = TextToolbarStatus.Hidden
            }
        } else {
            status = TextToolbarStatus.Shown
            runCatching {
                existing.invalidate()
                existing.invalidateContentRect()
            }
        }
    }

    override fun hide() {
        status = TextToolbarStatus.Hidden
        val current = actionMode
        val guard = modeFinishedGuard
        actionMode = null
        if (current != null && guard.compareAndSet(false, true) && view.isAttachedToWindow) {
            runCatching { current.finish() }
        }
    }

    private fun finishActionModeOnce(mode: ActionMode?, guard: AtomicBoolean) {
        status = TextToolbarStatus.Hidden
        if (actionMode === mode) {
            actionMode = null
        }
        if (mode != null && guard.compareAndSet(false, true) && view.isAttachedToWindow) {
            runCatching { mode.finish() }
        }
    }

    private inner class FloatingToolbarCallback(
        private val sessionFinished: AtomicBoolean,
    ) : ActionMode.Callback2() {

        override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            if (mode == null || menu == null) return false
            onCopyRequested?.let {
                menu.add(Menu.NONE, MENU_ID_COPY, ORDER_COPY, android.R.string.copy)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
            }
            onPasteRequested?.let {
                menu.add(Menu.NONE, MENU_ID_PASTE, ORDER_PASTE, android.R.string.paste)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
            }
            onCutRequested?.let {
                menu.add(Menu.NONE, MENU_ID_CUT, ORDER_CUT, android.R.string.cut)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
            }
            onSelectAllRequested?.let {
                menu.add(Menu.NONE, MENU_ID_SELECT_ALL, ORDER_SELECT_ALL, android.R.string.selectAll)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
            }
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
            if (mode == null || menu == null) return false
            var changed = false
            changed = syncMenuItem(menu, MENU_ID_COPY, ORDER_COPY, android.R.string.copy, onCopyRequested != null) || changed
            changed = syncMenuItem(menu, MENU_ID_PASTE, ORDER_PASTE, android.R.string.paste, onPasteRequested != null) || changed
            changed = syncMenuItem(menu, MENU_ID_CUT, ORDER_CUT, android.R.string.cut, onCutRequested != null) || changed
            changed = syncMenuItem(menu, MENU_ID_SELECT_ALL, ORDER_SELECT_ALL, android.R.string.selectAll, onSelectAllRequested != null) || changed
            return changed
        }

        override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
            val handled = when (item?.itemId) {
                MENU_ID_COPY -> {
                    onCopyRequested?.invoke()
                    true
                }
                MENU_ID_PASTE -> {
                    onPasteRequested?.invoke()
                    true
                }
                MENU_ID_CUT -> {
                    onCutRequested?.invoke()
                    true
                }
                MENU_ID_SELECT_ALL -> {
                    onSelectAllRequested?.invoke()
                    true
                }
                else -> false
            }
            if (handled) {
                finishActionModeOnce(mode, sessionFinished)
            }
            return handled
        }

        override fun onDestroyActionMode(mode: ActionMode?) {
            sessionFinished.set(true)
            if (actionMode === mode) {
                actionMode = null
                status = TextToolbarStatus.Hidden
            }
        }

        override fun onGetContentRect(mode: ActionMode?, view: View?, outRect: AndroidRect?) {
            outRect?.set(
                selectionRect.left.roundToInt(),
                selectionRect.top.roundToInt(),
                selectionRect.right.roundToInt(),
                selectionRect.bottom.roundToInt(),
            )
        }

        private fun syncMenuItem(
            menu: Menu,
            itemId: Int,
            order: Int,
            titleRes: Int,
            enabled: Boolean,
        ): Boolean {
            val existing = menu.findItem(itemId)
            return if (enabled && existing == null) {
                menu.add(Menu.NONE, itemId, order, titleRes)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
                true
            } else if (!enabled && existing != null) {
                menu.removeItem(itemId)
                true
            } else {
                false
            }
        }
    }

    private companion object {
        const val MENU_ID_COPY = 0
        const val MENU_ID_PASTE = 1
        const val MENU_ID_CUT = 2
        const val MENU_ID_SELECT_ALL = 3

        const val ORDER_COPY = 0
        const val ORDER_PASTE = 1
        const val ORDER_CUT = 2
        const val ORDER_SELECT_ALL = 3
    }
}

@Composable
fun ProvideSafeTextToolbar(
    content: @Composable () -> Unit,
) {
    val hostView = LocalView.current
    val safeToolbar = remember(hostView) { SafeTextToolbar(hostView) }

    DisposableEffect(hostView, safeToolbar) {
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                safeToolbar.hide()
            }
        }
        hostView.addOnAttachStateChangeListener(attachListener)
        onDispose {
            safeToolbar.hide()
            hostView.removeOnAttachStateChangeListener(attachListener)
        }
    }

    CompositionLocalProvider(LocalTextToolbar provides safeToolbar) {
        content()
    }
}
