package suwayomi.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.ui.SuwayomiDesktopApp
import suwayomi.desktop.ui.SuwayomiDesktopTheme
import kotlin.system.exitProcess

fun main() =
    application {
        val windowState = rememberWindowState(width = 1320.dp, height = 860.dp)
        var ready by remember { mutableStateOf(false) }
        var initError by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
            runCatching {
                SuwayomiEngine.initialize()
            }.onSuccess {
                ready = true
            }.onFailure { err ->
                initError = err.stackTraceToString()
            }
        }

        Window(
            onCloseRequest = {
                exitApplication()
                exitProcess(0)
            },
            title = "Komikku Desktop (Suwayomi Native)",
            state = windowState,
        ) {
            SuwayomiDesktopTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    when {
                        initError != null -> {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Gagal menginisialisasi Suwayomi Core",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = initError!!.take(800),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }

                        !ready -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "Memuat Komikku Desktop...",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Suwayomi Native Core (Tanpa HTTP Server)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            SuwayomiDesktopApp(
                                isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
                                onToggleFullscreen = {
                                    windowState.placement =
                                        if (windowState.placement == WindowPlacement.Fullscreen) {
                                            WindowPlacement.Floating
                                        } else {
                                            WindowPlacement.Fullscreen
                                        }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
