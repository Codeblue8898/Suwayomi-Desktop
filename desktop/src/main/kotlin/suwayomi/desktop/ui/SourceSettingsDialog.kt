package suwayomi.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.launch
import suwayomi.desktop.core.SourcePreferenceItem
import suwayomi.desktop.core.SuwayomiEngine

/**
 * Full Komikku-style per-extension / per-source settings dialog.
 * Supports SwitchPreferenceCompat, CheckBoxPreference, EditTextPreference,
 * ListPreference, and MultiSelectListPreference.
 */
@Composable
fun SourceSettingsDialog(
    sourceId: Long,
    sourceName: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var prefs by remember(sourceId) { mutableStateOf<List<SourcePreferenceItem>>(emptyList()) }
    var loading by remember(sourceId) { mutableStateOf(true) }
    var errorMsg by remember(sourceId) { mutableStateOf<String?>(null) }
    var activeEditPref by remember { mutableStateOf<SourcePreferenceItem.EditTextPref?>(null) }
    var activeListPref by remember { mutableStateOf<SourcePreferenceItem.ListPref?>(null) }
    var activeMultiPref by remember { mutableStateOf<SourcePreferenceItem.MultiSelectPref?>(null) }

    fun reload() {
        scope.launch {
            loading = true
            errorMsg = null
            runCatching { SuwayomiEngine.getSourcePreferences(sourceId) }
                .onSuccess { prefs = it }
                .onFailure { errorMsg = it.message ?: "Gagal memuat pengaturan source" }
            loading = false
        }
    }

    LaunchedEffect(sourceId) { reload() }

    fun applyChange(
        position: Int,
        newValue: Any,
    ) {
        scope.launch {
            runCatching { SuwayomiEngine.updateSourcePreference(sourceId, position, newValue) }
                .onSuccess { reload() }
                .onFailure { errorMsg = "Gagal menyimpan: ${it.message}" }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Pengaturan Extension", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(sourceName, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Box(modifier = Modifier.width(520.dp).heightIn(min = 160.dp, max = 520.dp)) {
                when {
                    loading -> {
                        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    errorMsg != null -> {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                    }

                    prefs.isEmpty() -> {
                        Text(
                            text = "Extension / source ini tidak memiliki pengaturan tambahan.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(prefs, key = { it.position }) { item ->
                                when (item) {
                                    is SourcePreferenceItem.SwitchPref -> {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.isEnabled) {
                                                        applyChange(item.position, !item.checked)
                                                    }.padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                                item.summary?.takeIf { it.isNotBlank() }?.let {
                                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Switch(
                                                checked = item.checked,
                                                enabled = item.isEnabled,
                                                onCheckedChange = { applyChange(item.position, it) },
                                            )
                                        }
                                    }

                                    is SourcePreferenceItem.CheckBoxPref -> {
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.isEnabled) {
                                                        applyChange(item.position, !item.checked)
                                                    }.padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                                Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                                item.summary?.takeIf { it.isNotBlank() }?.let {
                                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Checkbox(
                                                checked = item.checked,
                                                enabled = item.isEnabled,
                                                onCheckedChange = { applyChange(item.position, it) },
                                            )
                                        }
                                    }

                                    is SourcePreferenceItem.EditTextPref -> {
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.isEnabled) { activeEditPref = item }
                                                    .padding(vertical = 10.dp),
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                text = item.summary?.takeIf { it.isNotBlank() } ?: item.value.ifBlank { "(kosong)" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }

                                    is SourcePreferenceItem.ListPref -> {
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.isEnabled) { activeListPref = item }
                                                    .padding(vertical = 10.dp),
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                text = item.summary ?: item.value,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }

                                    is SourcePreferenceItem.MultiSelectPref -> {
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.isEnabled) { activeMultiPref = item }
                                                    .padding(vertical = 10.dp),
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                text = item.summary ?: "${item.values.size} dipilih",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )

    // Sub-dialog: EditTextPreference
    activeEditPref?.let { pref ->
        var textValue by remember(pref) { mutableStateOf(pref.value) }
        AlertDialog(
            onDismissRequest = { activeEditPref = null },
            title = { Text(pref.dialogTitle ?: pref.title) },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        applyChange(pref.position, textValue)
                        activeEditPref = null
                    },
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { activeEditPref = null }) { Text("Batal") }
            },
        )
    }

    // Sub-dialog: ListPreference
    activeListPref?.let { pref ->
        AlertDialog(
            onDismissRequest = { activeListPref = null },
            title = { Text(pref.title) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(pref.entries.indices.toList()) { i ->
                        val label = pref.entries[i]
                        val entryVal = pref.entryValues.getOrNull(i) ?: label
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        applyChange(pref.position, entryVal)
                                        activeListPref = null
                                    }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = entryVal == pref.value,
                                onClick = {
                                    applyChange(pref.position, entryVal)
                                    activeListPref = null
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeListPref = null }) { Text("Batal") }
            },
        )
    }

    // Sub-dialog: MultiSelectListPreference
    activeMultiPref?.let { pref ->
        var selected by remember(pref) { mutableStateOf(pref.values) }
        AlertDialog(
            onDismissRequest = { activeMultiPref = null },
            title = { Text(pref.title) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(pref.entries.indices.toList()) { i ->
                        val label = pref.entries[i]
                        val entryVal = pref.entryValues.getOrNull(i) ?: label
                        val isChecked = entryVal in selected
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (isChecked) selected - entryVal else selected + entryVal
                                    }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + entryVal else selected - entryVal
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        applyChange(pref.position, selected)
                        activeMultiPref = null
                    },
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { activeMultiPref = null }) { Text("Batal") }
            },
        )
    }
}
