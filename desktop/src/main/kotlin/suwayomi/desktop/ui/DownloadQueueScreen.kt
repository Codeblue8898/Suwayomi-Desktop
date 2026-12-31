package suwayomi.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.impl.download.model.OldDownloadStatus
import suwayomi.tachidesk.manga.impl.download.model.Status

@Composable
fun DownloadQueueScreen() {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<OldDownloadStatus?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            runCatching { SuwayomiEngine.getDownloadQueueStatus() }
                .onSuccess { status = it }
            delay(1500)
        }
    }

    val queue = status?.queue.orEmpty()
    val isRunning = status?.status == Status.Started

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("${tr("Download Queue", "Antrean Download", "ダウンロードキュー", "Cola de descargas", "Fila de downloads", "다운로드 대기열", "下载队列")} (${queue.size})", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (isRunning) tr("Status: Downloading...", "Status: Mengunduh...") else tr("Status: Paused / Idle", "Status: Dijeda / Idle"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isRunning) {
                    OutlinedButton(onClick = { scope.launch { SuwayomiEngine.stopDownloads() } }) {
                        Icon(Icons.Filled.Pause, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Pause", "Jeda", "一時停止", "Pausar", "Pausar", "일시정지", "暂停"))
                    }
                } else {
                    Button(
                        enabled = queue.isNotEmpty(),
                        onClick = { scope.launch { SuwayomiEngine.startDownloads() } },
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Start", "Mulai", "開始", "Iniciar", "Iniciar", "시작", "开始"))
                    }
                }
                OutlinedButton(
                    enabled = queue.isNotEmpty(),
                    onClick = { scope.launch { SuwayomiEngine.clearDownloads() } },
                ) {
                    Icon(Icons.Filled.ClearAll, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Clear", "Bersihkan", "クリア", "Limpiar", "Limpar", "지우기", "清空"))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (queue.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = tr("Download queue is empty. Click the Download icon on any chapter to enqueue it.", "Antrean download kosong. Klik ikon Download di daftar chapter untuk mengunduh chapter."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(queue, key = { it.chapter.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.manga.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${item.chapter.name}  •  ${item.state.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    item.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch { SuwayomiEngine.dequeueDownload(item.chapter.id) }
                                    },
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus dari antrean")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { item.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
