package suwayomi.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList

/**
 * Komikku-style per-source Filter dialog supporting CheckBox, TriState (Genres),
 * Select, Text, Sort, Group, Header, and Separator.
 */
@Composable
fun SourceFilterDialog(
    sourceName: String,
    filterList: FilterList,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Tick state forces Compose recomposition when mutating Filter.state
    var version by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter — $sourceName") },
        text = {
            if (filterList.list.isEmpty()) {
                Text("Source ini tidak menyediakan filter tambahan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                // Reference version so Compose re-reads mutated filter states
                val currentVer = version
                LazyColumn(
                    modifier = Modifier.width(520.dp).heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filterList.list.indices.toList(), key = { "$currentVer:$it" }) { idx ->
                        RenderFilterItem(
                            filter = filterList.list[idx],
                            onMutated = { version++ },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onApply) { Text("Terapkan Filter") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReset) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
    )
}

@Composable
private fun RenderFilterItem(
    filter: Filter<*>,
    onMutated: () -> Unit,
) {
    when (filter) {
        is Filter.Header -> {
            Spacer(Modifier.height(4.dp))
            Text(filter.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }

        is Filter.Separator -> {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        is Filter.CheckBox -> {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            filter.state = !filter.state
                            onMutated()
                        }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = filter.state,
                    onCheckedChange = {
                        filter.state = it
                        onMutated()
                    },
                )
                Spacer(Modifier.width(6.dp))
                Text(filter.name)
            }
        }

        is Filter.TriState -> {
            val toggleState =
                when (filter.state) {
                    Filter.TriState.STATE_INCLUDE -> ToggleableState.On
                    Filter.TriState.STATE_EXCLUDE -> ToggleableState.Indeterminate
                    else -> ToggleableState.Off
                }
            val nextState =
                when (filter.state) {
                    Filter.TriState.STATE_IGNORE -> Filter.TriState.STATE_INCLUDE
                    Filter.TriState.STATE_INCLUDE -> Filter.TriState.STATE_EXCLUDE
                    else -> Filter.TriState.STATE_IGNORE
                }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            filter.state = nextState
                            onMutated()
                        }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TriStateCheckbox(
                    state = toggleState,
                    onClick = {
                        filter.state = nextState
                        onMutated()
                    },
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text =
                        filter.name +
                            when (filter.state) {
                                Filter.TriState.STATE_INCLUDE -> "  (+)"
                                Filter.TriState.STATE_EXCLUDE -> "  (-)"
                                else -> ""
                            },
                    color =
                        when (filter.state) {
                            Filter.TriState.STATE_INCLUDE -> MaterialTheme.colorScheme.primary
                            Filter.TriState.STATE_EXCLUDE -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                )
            }
        }

        is Filter.Text -> {
            OutlinedTextField(
                value = filter.state,
                onValueChange = {
                    filter.state = it
                    onMutated()
                },
                label = { Text(filter.name) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Filter.Select<*> -> {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(filter.name, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                filter.values.toList().chunked(3).forEachIndexed { chunkIdx, rowVals ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowVals.forEachIndexed { offset, value ->
                            val actualIdx = chunkIdx * 3 + offset
                            FilterChip(
                                selected = filter.state == actualIdx,
                                onClick = {
                                    filter.state = actualIdx
                                    onMutated()
                                },
                                label = { Text(value.toString()) },
                            )
                        }
                    }
                }
            }
        }

        is Filter.Sort -> {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(filter.name, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                val currentSel = filter.state
                filter.values.toList().chunked(3).forEachIndexed { chunkIdx, rowVals ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowVals.forEachIndexed { offset, label ->
                            val actualIdx = chunkIdx * 3 + offset
                            val isSelected = currentSel?.index == actualIdx
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val newAsc = if (isSelected) !(currentSel?.ascending ?: false) else false
                                    filter.state = Filter.Sort.Selection(actualIdx, newAsc)
                                    onMutated()
                                },
                                leadingIcon =
                                    if (isSelected) {
                                        {
                                            Icon(
                                                imageVector =
                                                    if (currentSel?.ascending == true) {
                                                        Icons.Filled.ArrowUpward
                                                    } else {
                                                        Icons.Filled.ArrowDownward
                                                    },
                                                contentDescription = null,
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        is Filter.Group<*> -> {
            var expanded by remember(filter.name) { mutableStateOf(false) }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { expanded = !expanded }
                            .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(filter.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (expanded) "Sembunyikan (${filter.state.size})" else "Tampilkan (${filter.state.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (expanded) {
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        filter.state.forEach { child ->
                            if (child is Filter<*>) {
                                RenderFilterItem(filter = child, onMutated = onMutated)
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}
