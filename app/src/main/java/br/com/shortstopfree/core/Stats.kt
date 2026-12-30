package br.com.shortstopfree.core

import java.time.LocalDate

/** Contagem por dia e por app. Nada sobre o conteúdo assistido é guardado. */
data class Stats(val counts: Map<Pair<LocalDate, Target>, Int> = emptyMap()) {
    val total: Int get() = counts.values.sum()
    fun on(day: LocalDate): Int = counts.filterKeys { it.first == day }.values.sum()
    fun by(target: Target): Int = counts.filterKeys { it.second == target }.values.sum()

    fun add(day: LocalDate, target: Target): Stats {
        val key = day to target
        return Stats(counts + (key to ((counts[key] ?: 0) + 1)))
    }

    fun encode(): String = counts.entries.joinToString(";") { "${it.key.first},${it.key.second.name},${it.value}" }

    companion object {
        fun decode(text: String): Stats = Stats(
            text.split(';').mapNotNull { row ->
                val p = row.split(',')
                if (p.size != 3) return@mapNotNull null
                runCatching { (LocalDate.parse(p[0]) to Target.valueOf(p[1])) to p[2].toInt() }.getOrNull()
            }.toMap(),
        )
    }
}
