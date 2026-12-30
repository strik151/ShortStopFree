package br.com.shortstopfree

import br.com.shortstopfree.core.*
import br.com.shortstopfree.core.Target
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    // 2026-12-28 é uma segunda-feira.
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 12, day, hour, 0)

    @Test fun scheduleRespectsHoursAndDays() {
        val s = Schedule(allDay = false, startMinute = 8 * 60, endMinute = 18 * 60, days = setOf(1))
        assertTrue(s.isActive(at(28, 8)))
        assertFalse(s.isActive(at(28, 18)))
        assertFalse(s.isActive(at(29, 9)))
    }

    @Test fun scheduleCrossingMidnight() {
        val s = Schedule(allDay = false, startMinute = 22 * 60, endMinute = 6 * 60, days = setOf(1))
        assertTrue(s.isActive(at(28, 23)))
        assertTrue(s.isActive(at(29, 5)))
        assertFalse(s.isActive(at(28, 5)))
    }

    @Test fun pauseAndMasterSwitch() {
        assertFalse(Settings(pauseUntil = 1000).isBlockingNow(500, at(28, 9)))
        assertTrue(Settings(pauseUntil = 1000).isBlockingNow(1000, at(28, 9)))
        assertFalse(Settings(enabled = false).isBlockingNow(0, at(28, 9)))
    }

    @Test fun smallShelfIsNotBlocked() {
        val shelf = UiNode("x", null, false, true, 900, 1080, 600)
        assertFalse(Detector.isLarge(shelf, 1080, 2340))
        assertTrue(Detector.isLarge(shelf.copy(height = 2000), 1080, 2340))
        assertFalse(Detector.isLarge(shelf.copy(height = 2000, visible = false), 1080, 2340))
    }

    @Test fun facebookLabels() {
        val tab = UiNode(null, "Reels, guia 2 de 6", false, true, 100, 200, 100)
        assertFalse(Detector.isFacebookReels(tab, 2340))
        assertTrue(Detector.isFacebookReels(tab.copy(selected = true), 2340))
        assertTrue(Detector.isFacebookReels(tab.copy(description = "Reels"), 2340))
        assertFalse(Detector.isFacebookReels(tab.copy(description = "Reels", top = 1200), 2340))
    }

    @Test fun statsSurviveRoundTrip() {
        val day = LocalDate.of(2026, 12, 29)
        val stats = Stats().add(day, Target.TIKTOK).add(day, Target.TIKTOK).add(day, Target.YOUTUBE)
        assertEquals(stats, Stats.decode(stats.encode()))
        assertEquals(3, stats.on(day))
        assertEquals(2, stats.by(Target.TIKTOK))
        assertEquals(0, Stats.decode("lixo").total)
    }
}
