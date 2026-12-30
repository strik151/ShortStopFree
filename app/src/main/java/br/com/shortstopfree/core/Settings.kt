package br.com.shortstopfree.core

import java.time.LocalDateTime

enum class BlockAction(val label: String) { BACK("Voltar"), HOME("Sair do app") }

data class Settings(
    val enabled: Boolean = true,
    val blocked: Set<Target> = Target.entries.toSet(),
    val action: BlockAction = BlockAction.BACK,
    val schedule: Schedule = Schedule(),
    val pauseUntil: Long = 0L,
    val darkTheme: Boolean = true,
    val minutesPerAttempt: Int = 5,
    val consented: Boolean = false,
    val diagnostic: Boolean = false,
    val customIds: Set<String> = emptySet(),
    val seenIds: Set<String> = emptySet(),
    val stats: Stats = Stats(),
) {
    fun isPaused(nowMillis: Long) = nowMillis < pauseUntil

    fun isBlockingNow(nowMillis: Long, now: LocalDateTime) =
        enabled && !isPaused(nowMillis) && schedule.isActive(now)

    /** IDs padrão do app mais os que o usuário adicionou (formato "APP|pacote:id/nome"). */
    fun idsFor(target: Target, pkg: String): List<String> =
        target.viewIds.map { "$pkg:id/$it" } +
            customIds.filter { it.startsWith("${target.name}|") }.map { it.substringAfter('|') }
}
