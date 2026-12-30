package br.com.shortstopfree.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.core.Stats
import br.com.shortstopfree.core.Target
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun StatsScreen(modifier: Modifier, settings: Settings, update: ((Settings) -> Settings) -> Unit) {
    val stats = settings.stats
    val today = LocalDate.now()
    Page(modifier) {
        Section("Últimos 7 dias") {
            val days = (0L..6L).map { today.minusDays(it) }
            val max = days.maxOf { stats.on(it) }.coerceAtLeast(1)
            days.forEach { day ->
                Text("${day.format(DateTimeFormatter.ofPattern("dd/MM"))}: ${stats.on(day)}")
                val fraction = stats.on(day).toFloat() / max
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            }
        }
        Section("Por aplicativo (total)") {
            Target.entries.forEach { Text("${it.label}: ${stats.by(it)}") }
        }
        Section("Base da estimativa de tempo") {
            var value by remember(settings.minutesPerAttempt) {
                mutableFloatStateOf(settings.minutesPerAttempt.toFloat())
            }
            Text("${value.roundToInt()} min por tentativa bloqueada")
            Slider(
                value = value,
                onValueChange = { value = it },
                onValueChangeFinished = { update { it.copy(minutesPerAttempt = value.roundToInt()) } },
                valueRange = 1f..30f,
            )
        }
        TextButton(onClick = { update { it.copy(stats = Stats()) } }) { Text("Apagar estatísticas") }
    }
}
