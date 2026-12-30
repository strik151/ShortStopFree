package br.com.shortstopfree.core

/** Retrato mínimo de um elemento da tela, usado só durante a verificação. */
data class UiNode(
    val viewId: String?,
    val description: String?,
    val selected: Boolean,
    val visible: Boolean,
    val top: Int,
    val width: Int,
    val height: Int,
)

object Detector {
    /** Um player de vídeo curto ocupa quase a tela toda; prateleiras e miniaturas não. */
    fun isLarge(node: UiNode, screenWidth: Int, screenHeight: Int): Boolean =
        node.visible && node.width >= screenWidth * 0.8 && node.height >= screenHeight * 0.6

    /** O Facebook ofusca os IDs, então usamos o rótulo "Reels" (aba selecionada ou título no topo). */
    fun isFacebookReels(node: UiNode, screenHeight: Int): Boolean {
        val d = node.description?.trim() ?: return false
        if (!node.visible || !d.startsWith("Reels", ignoreCase = true)) return false
        if (node.selected) return true
        return d.equals("Reels", ignoreCase = true) && node.top >= 0 && node.top < screenHeight * 0.12
    }
}
