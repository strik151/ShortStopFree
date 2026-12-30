package br.com.shortstopfree.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.core.Target
import java.time.LocalDateTime

@Composable
fun HomeScreen(
    modifier: Modifier,
    settings: Settings,
    now: Long,
    serviceOn: Boolean,
    update: ((Settings) -> Settings) -> Unit,
    askPermission: () -> Unit,
) {
    val context = LocalContext.current
    val active = serviceOn && settings.isBlockingNow(now, LocalDateTime.now())
    val reason = when {
        !serviceOn -> "O Serviço de Acessibilidade está desligado."
        !settings.enabled -> "Bloqueio desligado por você."
        settings.isPaused(now) -> "Em pausa: faltam ${(settings.pauseUntil - now) / 60_000 + 1} min."
        !active -> "Fora do horário ou dos dias programados."
        else -> "Bloqueando os apps marcados."
    }

    Page(modifier) {
        Section("Status do bloqueador") {
            Text(
                if (active) "ATIVO" else "DESATIVADO",
                style = MaterialTheme.typography.displaySmall,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            Text(reason)
            val wide = Modifier.fillMaxWidth().height(56.dp)
            when {
                !serviceOn -> Button(askPermission, wide) { Text("Conceder permissão") }
                settings.enabled && settings.isPaused(now) ->
                    Button({ update { it.copy(pauseUntil = 0L) } }, wide) { Text("Encerrar pausa") }
                else -> Button({ update { it.copy(enabled = !it.enabled) } }, wide) {
                    Text(if (settings.enabled) "Desativar bloqueio" else "Ativar bloqueio")
                }
            }
        }
        Section("Tentativas bloqueadas") {
            Text("${settings.stats.total}", style = MaterialTheme.typography.displaySmall)
        }
        Section("Tempo evitado (estimativa)") {
            val minutes = settings.stats.total * settings.minutesPerAttempt
            Text("≈ ${minutes / 60} h ${minutes % 60} min", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Não é uma medição: supõe ${settings.minutesPerAttempt} min por tentativa (ajustável em Estatísticas).",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Section("Aplicativos monitorados") {
            Target.entries.forEach { target ->
                val installed = target.packages.any {
                    context.packageManager.getLaunchIntentForPackage(it) != null
                }
                SwitchRow(
                    target.label,
                    checked = target in settings.blocked,
                    subtitle = if (installed) "Instalado" else "Não instalado",
                ) { on -> update { it.copy(blocked = if (on) it.blocked + target else it.blocked - target) } }
            }
        }
    }
}
