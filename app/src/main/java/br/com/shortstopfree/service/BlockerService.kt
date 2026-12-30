package br.com.shortstopfree.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import br.com.shortstopfree.core.BlockAction
import br.com.shortstopfree.core.Detector
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.core.Target
import br.com.shortstopfree.core.UiNode
import br.com.shortstopfree.data.SettingsStore
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BlockerService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var store: SettingsStore
    private lateinit var overlay: BlockOverlay

    private var settings: Settings? = null
    private var blockedPackage: String? = null
    private var scanScheduled = false
    private var ignoreUntil = 0L
    private var lastChoiceAt = 0L
    private var lastDiagnosticAt = 0L

    private val scan = Runnable {
        scanScheduled = false
        inspect()
    }

    override fun onServiceConnected() {
        store = SettingsStore(this)
        overlay = BlockOverlay(this)
        scope.launch {
            store.settings.collect {
                settings = it
                if (!it.isBlockingNow(System.currentTimeMillis(), LocalDateTime.now())) dismiss()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Só agenda a verificação; o texto do evento (ex.: algo digitado) nunca é lido.
        if (!scanScheduled) {
            scanScheduled = true
            handler.postDelayed(scan, 250)
        }
    }

    private fun inspect() {
        val s = settings ?: return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return

        if (overlay.isShowing) {
            // O usuário saiu do app bloqueado (gesto de início, recentes...).
            if (pkg != blockedPackage && pkg != packageName && pkg != "com.android.systemui") dismiss()
            return
        }

        val target = Target.fromPackage(pkg) ?: return
        if (s.diagnostic && !target.wholeApp) recordIds(target, root)
        if (target !in s.blocked) return
        if (!s.isBlockingNow(System.currentTimeMillis(), LocalDateTime.now())) return

        val now = SystemClock.elapsedRealtime()
        if (now < ignoreUntil) {
            handler.postDelayed(scan, ignoreUntil - now + 50)
            return
        }
        if (!isShortVideo(s, target, pkg, root)) return

        // Se "Voltar" não tirou o usuário do vídeo, sai para a tela inicial.
        if (now - lastChoiceAt < 3_000) {
            lastChoiceAt = 0L
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }
        blockedPackage = pkg
        overlay.show(
            primary = if (target.wholeApp) BlockAction.HOME else s.action,
            allowBack = !target.wholeApp,
        ) { choose(it) }
        if (overlay.isShowing) scope.launch { store.recordAttempt(target) }
    }

    private fun choose(action: BlockAction) {
        dismiss()
        val now = SystemClock.elapsedRealtime()
        ignoreUntil = now + 1_200
        lastChoiceAt = if (action == BlockAction.BACK) now else 0L
        performGlobalAction(if (action == BlockAction.BACK) GLOBAL_ACTION_BACK else GLOBAL_ACTION_HOME)
        handler.postDelayed(scan, 1_300)
    }

    private fun dismiss() {
        if (::overlay.isInitialized) overlay.hide()
        blockedPackage = null
    }

    private fun isShortVideo(s: Settings, target: Target, pkg: String, root: AccessibilityNodeInfo): Boolean {
        if (target.wholeApp) return true
        val metrics = resources.displayMetrics
        val byId = s.idsFor(target, pkg).any { id ->
            root.findAccessibilityNodeInfosByViewId(id).any {
                Detector.isLarge(it.toUiNode(), metrics.widthPixels, metrics.heightPixels)
            }
        }
        if (byId) return true
        return target == Target.FACEBOOK &&
            anyNode(root) { Detector.isFacebookReels(it.toUiNode(), metrics.heightPixels) }
    }

    /** Percurso em largura com limite, para não travar em telas muito grandes. */
    private fun anyNode(root: AccessibilityNodeInfo, match: (AccessibilityNodeInfo) -> Boolean): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited++ < 600) {
            val node = queue.removeFirst()
            if (match(node)) return true
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
        }
        return false
    }

    private fun AccessibilityNodeInfo.toUiNode(): UiNode {
        val bounds = Rect().also { getBoundsInScreen(it) }
        return UiNode(
            viewIdResourceName,
            contentDescription?.toString(),
            isSelected,
            isVisibleToUser,
            bounds.top,
            bounds.width(),
            bounds.height(),
        )
    }

    /** Diagnóstico opcional: guarda apenas nomes técnicos de elementos grandes, nunca textos. */
    private fun recordIds(target: Target, root: AccessibilityNodeInfo) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastDiagnosticAt < 2_000) return
        lastDiagnosticAt = now
        val metrics = resources.displayMetrics
        val found = mutableSetOf<String>()
        anyNode(root) { node ->
            val ui = node.toUiNode()
            if (ui.viewId != null && Detector.isLarge(ui, metrics.widthPixels, metrics.heightPixels)) {
                found.add("${target.name}|${ui.viewId}")
            }
            false
        }
        if (found.isEmpty()) return
        scope.launch {
            store.update { s ->
                // Mantém a última tela vista de cada app.
                s.copy(seenIds = s.seenIds.filterNot { it.startsWith("${target.name}|") }.toSet() + found)
            }
        }
    }

    override fun onInterrupt() = dismiss()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        dismiss()
        scope.cancel()
        super.onDestroy()
    }
}
