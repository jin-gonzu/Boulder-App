package com.boulderapp.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.boulderapp.data.Begehung
import com.boulderapp.data.BegehungsTyp
import com.boulderapp.ui.AddBegehungViewModel
import com.boulderapp.ui.LogbuchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbuchScreen(vm: LogbuchViewModel, onOpenBoulder: (Long) -> Unit) {
    val eintraege by vm.eintraege.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Logbuch") },
                actions = {
                    IconButton(onClick = {
                        vm.exportJson { json ->
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(send, "Logbuch exportieren"))
                        }
                    }) { Icon(Icons.Filled.Share, "Exportieren") }
                }
            )
        }
    ) { padding ->
        if (eintraege.isEmpty()) {
            Box(Modifier
                .padding(padding)
                .fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Noch keine Begehungen geloggt.\nÖffne einen Boulder und tippe auf +.",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            LazyColumn(
                Modifier
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(eintraege, key = { it.begehung.id }) { e ->
                    Card(Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBoulder(e.boulder.id) }) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.boulder.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${e.boulder.halle} · Grad ${e.boulder.grad} · ${formatDatum(e.begehung.datum)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (e.begehung.notiz.isNotBlank()) {
                                    Text(e.begehung.notiz, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                AssistChip(onClick = {}, label = { Text(e.begehung.typ.label) })
                                if (!e.boulder.aktiv) {
                                    AssistChip(onClick = {}, label = { Text("Boulder inaktiv") })
                                }
                                Text(
                                    "${e.begehung.versuche} Vers.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBegehungScreen(vm: AddBegehungViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val boulder by vm.boulder.collectAsState()
    var typ by remember { mutableStateOf(BegehungsTyp.TOP) }
    var versuche by remember { mutableStateOf("1") }
    var notiz by remember { mutableStateOf("") }
    var datumMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var datePickerOffen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Begehung loggen") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Zurück") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                boulder?.let { "${it.name} · Grad ${it.grad}" } ?: "",
                style = MaterialTheme.typography.titleMedium
            )
            Text("Typ", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BegehungsTyp.entries.forEach { t ->
                    FilterChip(
                        selected = typ == t,
                        onClick = { typ = t },
                        label = { Text(t.label) }
                    )
                }
            }
            Text("Datum", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(
                onClick = { datePickerOffen = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text(formatDatum(datumMillis)) }
            OutlinedTextField(
                value = versuche,
                onValueChange = { versuche = it.filter { c -> c.isDigit() } },
                label = { Text("Versuche") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                notiz, { notiz = it },
                label = { Text("Notiz (optional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    vm.save(
                        Begehung(
                            boulderId = vm.boulderId,
                            datum = datumMillis,
                            typ = typ,
                            versuche = versuche.toIntOrNull()?.takeIf { it > 0 } ?: 1,
                            notiz = notiz.trim()
                        ),
                        onDone = onDone
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Speichern") }
        }
    }

    if (datePickerOffen) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = datumMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerOffen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        datumMillis = datumTagWechseln(datumMillis, it)
                    }
                    datePickerOffen = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { datePickerOffen = false }) { Text("Abbrechen") }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BegehungBearbeitenDialog(
    begehung: Begehung,
    onSave: (Begehung) -> Unit,
    onDismiss: () -> Unit
) {
    var typ by remember(begehung.id) { mutableStateOf(begehung.typ) }
    var versuche by remember(begehung.id) { mutableStateOf(begehung.versuche.toString()) }
    var notiz by remember(begehung.id) { mutableStateOf(begehung.notiz) }
    var datumMillis by remember(begehung.id) { mutableStateOf(begehung.datum) }
    var datePickerOffen by remember(begehung.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Begehung bearbeiten") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Typ", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BegehungsTyp.entries.forEach { t ->
                        FilterChip(
                            selected = typ == t,
                            onClick = { typ = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                Text("Datum", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { datePickerOffen = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(formatDatum(datumMillis)) }
                OutlinedTextField(
                    value = versuche,
                    onValueChange = { versuche = it.filter { c -> c.isDigit() } },
                    label = { Text("Versuche") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    notiz, { notiz = it },
                    label = { Text("Notiz (optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        begehung.copy(
                            datum = datumMillis,
                            typ = typ,
                            versuche = versuche.toIntOrNull()?.takeIf { it > 0 } ?: 1,
                            notiz = notiz.trim()
                        )
                    )
                }
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )

    if (datePickerOffen) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = datumMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerOffen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        datumMillis = datumTagWechseln(datumMillis, it)
                    }
                    datePickerOffen = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { datePickerOffen = false }) { Text("Abbrechen") }
            }
        ) { DatePicker(state = pickerState) }
    }
}
