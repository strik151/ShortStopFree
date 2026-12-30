package br.com.shortstopfree.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.shortstopfree.core.BlockAction
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.core.Target

private fun clock(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    modifier: Modifier,
    settings: Settings,
    now: Long,
    update: ((Settings) -> Settings) -> Unit,
    openAppDetails: () -> Unit,
) {
    val context = LocalContext.current
    fun pick(current: Int, onPick: (Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPick(h * 60 + m) }, current / 60, current % 60, true).show()
    }
    val gap = Arrangement.spacedBy(8.dp)

    Page(modifier) {
        Section("Ao bloquear, botão principal") {
            FlowRow(horizontalArrangement = gap) {
                BlockAction.entries.forEach { action ->
                    FilterChip(
                        selected = settings.action == action,
                        onClick = { update { it.copy(action = action) } },
                        label = { Text(action.label) },
                    )
                }
            }
            Text("TikTok e Kwai sempre saem do app.", style = MaterialTheme.typography.bodySmall)
        }
        Section("Horários") {
            val schedule = settings.schedule
            SwitchRow("O dia inteiro", schedule.allDay) { on ->
                update { it.copy(schedule = it.schedule.copy(allDay = on)) }
            }
            if (!schedule.allDay) {
                FlowRow(horizontalArrangement = gap) {
                    OutlinedButton(onClick = {
                        pick(schedule.startMinute) { m ->
                            update { it.copy(schedule = it.schedule.copy(startMinute = m)) }
                        }
                    }) { Text("Início ${clock(schedule.startMinute)}") }
                    OutlinedButton(onClick = {
                        pick(schedule.endMinute) { m ->
                            update { it.copy(schedule = it.schedule.copy(endMinute = m)) }
                        }
                    }) { Text("Fim ${clock(schedule.endMinute)}") }
                }
            }
            Text("Dias da semana")
            FlowRow(horizontalArrangement = gap) {
                listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom").forEachIndexed { index, name ->
                    val day = index + 1
                    FilterChip(
                        selected = day in schedule.days,
                        onClick = {
                            update {
                                val days = it.schedule.days
                                it.copy(schedule = it.schedule.copy(days = if (day in days) days - day else days + day))
                            }
                        },
                        label = { Text(name) },
                    )
                }
            }
        }
        Section("Pausa temporária") {
            if (settings.isPaused(now)) {
                val left = (settings.pauseUntil - now) / 1000
                Text("Em pausa: ${left / 60} min ${left % 60} s")
                TextButton(onClick = { update { it.copy(pauseUntil = 0L) } }) { Text("Encerrar pausa") }
            }
            FlowRow(horizontalArrangement = gap) {
                listOf(5, 15, 30, 60).forEach { minutes ->
                    OutlinedButton(onClick = {
                        update { it.copy(pauseUntil = System.currentTimeMillis() + minutes * 60_000L) }
                    }) { Text("$minutes min") }
                }
            }
        }
        Section("Aparência") {
            SwitchRow("Tema escuro", settings.darkTheme) { on -> update { it.copy(darkTheme = on) } }
        }
        Section("Samsung: manter funcionando") {
            Text("Abra as informações do app, toque em Bateria e escolha Sem restrições.")
            OutlinedButton(onClick = openAppDetails) { Text("Informações do app") }
        }
        Section("Diagnóstico (se um bloqueio falhar)") {
            SwitchRow(
                "Registrar nomes de elementos",
                settings.diagnostic,
                "Ligue, desligue o bloqueio, abra o vídeo que escapou por alguns segundos e volte aqui.",
            ) { on -> update { it.copy(diagnostic = on, seenIds = emptySet()) } }
            val candidates = settings.seenIds - settings.customIds
            if (settings.diagnostic) {
                Text(
                    "Adicionar um elemento errado pode bloquear telas normais. Você pode remover depois.",
                    style = MaterialTheme.typography.bodySmall,
                )
                candidates.sorted().forEach { entry ->
                    TextButton(onClick = { update { it.copy(customIds = it.customIds + entry) } }) {
                        Text("Bloquear: ${describe(entry)}")
                    }
                }
            }
            settings.customIds.sorted().forEach { entry ->
                TextButton(onClick = { update { it.copy(customIds = it.customIds - entry) } }) {
                    Text("Remover regra: ${describe(entry)}")
                }
            }
        }
    }
}

private fun describe(entry: String): String {
    val app = Target.entries.firstOrNull { it.name == entry.substringBefore('|') }?.label ?: "?"
    return "$app · ${entry.substringAfter(":id/")}"
}
