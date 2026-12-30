package br.com.shortstopfree.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import br.com.shortstopfree.core.BlockAction

/** Tela de bloqueio. Usa a janela de acessibilidade, sem permissão de sobreposição. */
class BlockOverlay(private val service: AccessibilityService) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val audio = service.getSystemService(AudioManager::class.java)
    private var view: View? = null
    private var focus: AudioFocusRequest? = null

    val isShowing get() = view != null

    fun show(primary: BlockAction, allowBack: Boolean, onChoose: (BlockAction) -> Unit) {
        if (view != null) return
        val dp = service.resources.displayMetrics.density
        val pad = (32 * dp).toInt()
        val layout = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(16, 19, 20))
            setPadding(pad, pad, pad, pad)
            isClickable = true
        }
        layout.addView(TextView(service).apply {
            text = "Você decidiu não perder seu tempo com vídeos curtos. Volte ao que realmente importa."
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, pad)
        })
        val actions = if (allowBack) listOf(primary) + BlockAction.entries.filter { it != primary }
        else listOf(BlockAction.HOME)
        actions.forEach { action ->
            layout.addView(Button(service).apply {
                text = action.label
                setOnClickListener { onChoose(action) }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (56 * dp).toInt()))
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.OPAQUE,
        )
        runCatching { windows.addView(layout, params) }.onSuccess {
            view = layout
            pauseMedia()
        }
    }

    /** Pedir o foco de áudio faz o player que está por baixo pausar. */
    private fun pauseMedia() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build(),
            )
            .build()
        audio.requestAudioFocus(request)
        focus = request
    }

    fun hide() {
        view?.let { runCatching { windows.removeView(it) } }
        view = null
        focus?.let { audio.abandonAudioFocusRequest(it) }
        focus = null
    }
}
