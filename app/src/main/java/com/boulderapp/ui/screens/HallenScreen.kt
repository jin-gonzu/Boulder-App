package com.boulderapp.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.boulderapp.data.Halle
import com.boulderapp.ui.HallenViewModel

private sealed interface HallenDialog {
    data object Neu : HallenDialog
    data class Edit(val halle: Halle, val boulderCount: Int) : HallenDialog
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HallenScreen(vm: HallenViewModel) {
    val hallen by vm.hallen.collectAsState()
    var dialog by remember { mutableStateOf<HallenDialog?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Hallen") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { dialog = HallenDialog.Neu }) {
                Icon(Icons.Filled.Add, "Neue Halle")
            }
        }
    ) { padding ->
        if (hallen.isEmpty()) {
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Noch keine Hallen angelegt.\nTippe auf + um eine Halle einzutragen.",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(hallen, key = { it.halle.id }) { hm ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable { dialog = HallenDialog.Edit(hm.halle, hm.boulderCount) }
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                hm.halle.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${hm.boulderCount} Boulder",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is HallenDialog.Neu -> HalleDialog(
            titel = "Neue Halle",
            initialName = "",
            loeschenSichtbar = false,
            onDismiss = { dialog = null },
            onSave = { name, onResult -> vm.add(name) { onResult(true); dialog = null } },
            onDelete = {}
        )
        is HallenDialog.Edit -> HalleDialog(
            titel = "Halle bearbeiten",
            initialName = d.halle.name,
            loeschenSichtbar = true,
            loeschenErlaubt = d.boulderCount == 0,
            loeschHinweis = if (d.boulderCount > 0) {
                "Noch ${d.boulderCount} Boulder in dieser Halle — Löschen nicht möglich."
            } else null,
            onDismiss = { dialog = null },
            onSave = { name, onResult ->
                vm.rename(d.halle.id, name) { ok ->
                    if (ok) dialog = null
                    onResult(ok)
                }
            },
            onDelete = {
                vm.delete(d.halle) { ok ->
                    if (ok) dialog = null
                }
            }
        )
        null -> Unit
    }
}

@Composable
private fun HalleDialog(
    titel: String,
    initialName: String,
    loeschenSichtbar: Boolean,
    loeschenErlaubt: Boolean = true,
    loeschHinweis: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, onResult: (Boolean) -> Unit) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember(titel, initialName) { mutableStateOf(initialName) }
    var fehler by remember(titel) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titel) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; fehler = null },
                    label = { Text("Name der Halle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    isError = fehler != null,
                    supportingText = {
                        Text(fehler ?: loeschHinweis ?: "")
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) {
                        fehler = "Name darf nicht leer sein"
                    } else {
                        onSave(name) { ok ->
                            if (!ok) fehler = "Dieser Name ist bereits vergeben"
                        }
                    }
                }
            ) { Text("Speichern") }
        },
        dismissButton = if (loeschenSichtbar) {
            {
                TextButton(
                    onClick = {
                        if (loeschenErlaubt) onDelete() else fehler = loeschHinweis
                    },
                    enabled = loeschenErlaubt
                ) { Text("Löschen") }
            }
        } else null
    )
}
