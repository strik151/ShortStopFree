package br.com.shortstopfree.core

import java.time.LocalDateTime

/** days: 1 = segunda ... 7 = domingo. Minutos contados a partir da meia-noite. */
data class Schedule(
    val allDay: Boolean = true,
    val startMinute: Int = 8 * 60,
    val endMinute: Int = 22 * 60,
    val days: Set<Int> = (1..7).toSet(),
) {
    fun isActive(now: LocalDateTime): Boolean {
        val today = now.dayOfWeek.value
        if (allDay || startMinute == endMinute) return today in days
        val minute = now.hour * 60 + now.minute
        if (startMinute < endMinute) return today in days && minute >= startMinute && minute < endMinute
        // Intervalo que atravessa a meia-noite pertence ao dia em que começou.
        val yesterday = if (today == 1) 7 else today - 1
        return (today in days && minute >= startMinute) || (yesterday in days && minute < endMinute)
    }
}
