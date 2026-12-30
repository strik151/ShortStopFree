package br.com.shortstopfree.ui

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.shortstopfree.core.Settings
import br.com.shortstopfree.data.SettingsStore
import br.com.shortstopfree.service.BlockerService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var serviceOn by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        serviceOn = isServiceEnabled()
    }

    private fun isServiceEnabled(): Boolean {
        val wanted = ComponentName(this, BlockerService::class.java)
        val list = AndroidSettings.Secure.getString(
            contentResolver,
            AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == wanted }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = SettingsStore(this)

        setContent {
            val loaded by store.settings.collectAsStateWithLifecycle(initialValue = null as Settings?)
            val settings = loaded ?: return@setContent
            val scope = rememberCoroutineScope()
            val update: ((Settings) -> Settings) -> Unit = { change -> scope.launch { store.update(change) } }

            var tab by rememberSaveable { mutableIntStateOf(0) }
            var showConsent by rememberSaveable { mutableStateOf(false) }
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(Unit) {
                while (true) {
                    now = System.currentTimeMillis()
                    delay(1_000)
                }
            }
            LaunchedEffect(settings.darkTheme) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !settings.darkTheme
                    isAppearanceLightNavigationBars = !settings.darkTheme
                }
            }

            val colors = if (settings.darkTheme) {
                darkColorScheme(primary = Color(0xFF5EDCB4), onPrimary = Color(0xFF00382A))
            } else {
                lightColorScheme(primary = Color(0xFF006B52))
            }

            MaterialTheme(colorScheme = colors) {
                Scaffold(bottomBar = {
                    NavigationBar {
                        listOf(
                            "Início" to Icons.Filled.Home,
                            "Ajustes" to Icons.Filled.Settings,
                            "Estatísticas" to Icons.AutoMirrored.Filled.List,
                        ).forEachIndexed { index, (title, icon) ->
                            NavigationBarItem(
                                selected = tab == index,
                                onClick = { tab = index },
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(title) },
                            )
                        }
                    }
                }) { padding ->
                    val modifier = Modifier.padding(padding)
                    when (tab) {
                        0 -> HomeScreen(modifier, settings, now, serviceOn, update) { showConsent = true }
                        1 -> SettingsScreen(modifier, settings, now, update, ::openAppDetails)
                        else -> StatsScreen(modifier, settings, update)
                    }
                }

                if (showConsent) {
                    AlertDialog(
                        onDismissRequest = { showConsent = false },
                        title = { Text("Por que usar a Acessibilidade?") },
                        text = {
                            Text(
                                "O ShortStop Free usa o Serviço de Acessibilidade para ver qual app está aberto " +
                                    "e quais elementos estão na tela, a fim de reconhecer Reels, Shorts, TikTok e Kwai, " +
                                    "cobrir o vídeo e acionar Voltar ou Início.\n\n" +
                                    "Ele não lê senhas, mensagens ou o que você digita, não grava telas e não envia " +
                                    "nada: o app não tem permissão de internet. Só são salvos, no seu aparelho, os " +
                                    "ajustes e a contagem de bloqueios (e nomes técnicos de elementos, se você ligar " +
                                    "o diagnóstico).\n\nVocê pode desativar o serviço quando quiser.",
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                showConsent = false
                                update { it.copy(consented = true) }
                                startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS))
                            }) { Text("Concordo e ativar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showConsent = false }) { Text("Agora não") }
                        },
                    )
                }
            }
        }
    }

    private fun openAppDetails() {
        startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
        )
    }
}
