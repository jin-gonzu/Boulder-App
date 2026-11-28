package com.boulderapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.boulderapp.data.GradSystem
import com.boulderapp.data.GradStufe
import com.boulderapp.data.Halle
import com.boulderapp.data.stufenAusJson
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
    var loeschConfirm by remember { mutableStateOf(false) }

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
                            Column(Modifier.weight(1f)) {
                                Text(
                                    hm.halle.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    if (hm.halle.system == GradSystem.EIGENES) {
                                        "Eigenes System · ${stufenAusJson(hm.halle.stufenJson).size} Stufen"
                                    } else {
                                        "Europäisch (Standard)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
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
            initialSystem = GradSystem.EUROPAEISCH,
            initialStufenJson = "[]",
            loeschenSichtbar = false,
            onDismiss = { dialog = null },
            onSave = { name, system, stufen, onResult ->
                vm.save(null, name, system, stufen) { ok ->
                    if (ok) dialog = null
                    onResult(ok)
                }
            },
            onDelete = {}
        )
        is HallenDialog.Edit -> {
            HalleDialog(
                titel = "Halle bearbeiten",
                initialName = d.halle.name,
                initialSystem = d.halle.system,
                initialStufenJson = d.halle.stufenJson,
                loeschenSichtbar = true,
                loeschenErlaubt = d.boulderCount == 0,
                loeschHinweis = if (d.boulderCount > 0) {
                    "Noch ${d.boulderCount} Boulder in dieser Halle — Löschen nicht möglich."
                } else null,
                onDismiss = { dialog = null },
                onSave = { name, system, stufen, onResult ->
                    vm.save(d.halle, name, system, stufen) { ok ->
                        if (ok) dialog = null
                        onResult(ok)
                    }
                },
                onDelete = {
                    if (d.boulderCount == 0) loeschConfirm = true
                }
            )
            if (loeschConfirm) {
                ConfirmLoeschenDialog(
                    titel = "Halle löschen?",
                    text = "„${d.halle.name}“ wird endgültig gelöscht.",
                    onConfirm = {
                        vm.delete(d.halle) { ok ->
                            if (ok) {
                                dialog = null
                                loeschConfirm = false
                            }
                        }
                    },
                    onDismiss = { loeschConfirm = false }
                )
            }
        }
        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HalleDialog(
    titel: String,
    initialName: String,
    initialSystem: GradSystem,
    initialStufenJson: String,
    loeschenSichtbar: Boolean,
    loeschenErlaubt: Boolean = true,
    loeschHinweis: String? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, system: GradSystem, stufen: List<GradStufe>, onResult: (Boolean) -> Unit) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember(titel, initialName) { mutableStateOf(initialName) }
    var system by remember(titel, initialSystem) { mutableStateOf(initialSystem) }
    var stufen by remember(titel, initialStufenJson) {
        mutableStateOf(stufenAusJson(initialStufenJson).toMutableList())
    }
    var fehler by remember(titel) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titel) },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; fehler = null },
                    label = { Text("Name der Halle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    isError = fehler != null,
                    supportingText = { Text(fehler ?: loeschHinweis ?: "") }
                )

                Text("Schwierigkeitssystem", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = system == GradSystem.EUROPAEISCH,
                        onClick = { system = GradSystem.EUROPAEISCH },
                        label = { Text("Europäisch (Standard)") }
                    )
                    FilterChip(
                        selected = system == GradSystem.EIGENES,
                        onClick = { system = GradSystem.EIGENES },
                        label = { Text("Eigenes System") }
                    )
                }
                if (system == GradSystem.EUROPAEISCH) {
                    Text(
                        "Font-Skala: 4, 5A … 8C+",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Text(
                        "Stufen frei definierbar, z. B. Gelb = leicht, Blau = mittel …",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    stufen.forEachIndexed { i, stufe ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = stufe.name,
                                onValueChange = { neu ->
                                    stufen = stufen.toMutableList().also { it[i] = it[i].copy(name = neu) }
                                },
                                label = { Text("Stufe, z. B. Gelb") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = stufe.beschreibung,
                                onValueChange = { neu ->
                                    stufen = stufen.toMutableList().also { it[i] = it[i].copy(beschreibung = neu) }
                                },
                                label = { Text("Bedeutung, z. B. leicht") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                stufen = stufen.toMutableList().also { it.removeAt(i) }
                            }) { Icon(Icons.Filled.Delete, "Stufe entfernen") }
                        }
                    }
                    OutlinedButton(onClick = { stufen = stufen.toMutableList().also { it.add(GradStufe("")) } }) {
                        Icon(Icons.Filled.Add, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Stufe hinzufügen")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        name.isBlank() -> fehler = "Name darf nicht leer sein"
                        system == GradSystem.EIGENES && stufen.all { it.name.isBlank() } ->
                            fehler = "Eigenes System braucht mindestens eine Stufe mit Namen"
                        else -> onSave(name, system, stufen.filter { it.name.isNotBlank() }) { ok ->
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
