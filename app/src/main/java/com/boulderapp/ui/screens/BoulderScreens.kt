package com.boulderapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.boulderapp.data.Begehung
import com.boulderapp.data.Boulder
import com.boulderapp.data.GradBewertung
import com.boulderapp.data.GradSystem
import com.boulderapp.data.stufenAusJson
import com.boulderapp.ui.AddBoulderViewModel
import com.boulderapp.ui.BoulderDetailViewModel
import com.boulderapp.ui.BoulderListViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoulderListScreen(
    vm: BoulderListViewModel,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit
) {
    val boulder by vm.boulder.collectAsState()
    val query by vm.query.collectAsState()
    val nurAktive by vm.nurAktive.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Boulder") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, "Neuer Boulder") }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::onQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Suche: Name, Halle, Grad, Tags …") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Inaktive anzeigen",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Switch(checked = !nurAktive, onCheckedChange = { vm.onNurAktive(!it) })
            }
            if (boulder.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank()) {
                            "Noch keine Boulder angelegt.\nTippe auf + um eine Route einzutragen."
                        } else {
                            "Keine Treffer für „$query“."
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    items(boulder, key = { it.id }) { b ->
                        BoulderCard(b = b, aktiv = b.aktiv, onClick = { onOpen(b.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BoulderCard(b: Boulder, aktiv: Boolean = true, onClick: () -> Unit) {
    Card(Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .alpha(if (aktiv) 1f else 0.55f)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (b.fotoPfad != null) {
                AsyncImage(
                    model = "file://${b.fotoPfad}",
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(b.name, style = MaterialTheme.typography.titleMedium)
                Text("${b.halle} · ${b.sektor}", style = MaterialTheme.typography.bodySmall)
                if (b.tags.isNotBlank()) {
                    Text(
                        b.tags.split(",").joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(farbeZuColor(b.farbe))
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    b.grad,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!aktiv) {
                    Spacer(Modifier.width(6.dp))
                    AssistChip(onClick = {}, label = { Text("inaktiv") })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBoulderScreen(vm: AddBoulderViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var halle by remember { mutableStateOf("") }
    var halleMenuOpen by remember { mutableStateOf(false) }
    var neueHalleDialogOffen by remember { mutableStateOf(false) }
    var sektor by remember { mutableStateOf("") }
    var farbe by remember { mutableStateOf(FARBEN.first()) }
    var grad by remember { mutableStateOf("") }
    var gradBewertung by remember { mutableStateOf<GradBewertung?>(null) }
    var tags by remember { mutableStateOf(setOf<String>()) }
    var fotoPfad by remember { mutableStateOf<String?>(null) }
    var kommentar by remember { mutableStateOf("") }
    var editId by remember { mutableStateOf<Long?>(null) }
    var geladen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val existing by vm.existing.collectAsState()
    val hallen by vm.hallen.collectAsState()
    val gewaehlteHalle by vm.gewaehlteHalle.collectAsState()

    LaunchedEffect(existing) {
        if (!geladen && existing != null) {
            val b = existing!!
            editId = b.id
            name = b.name
            halle = b.halle
            vm.onHalleGeaendert(b.halle)
            sektor = b.sektor
            farbe = b.farbe
            grad = b.grad
            gradBewertung = b.gradBewertung
            tags = b.tags.split(",").filter { it.isNotBlank() }.toSet()
            fotoPfad = b.fotoPfad
            kommentar = b.kommentar
            geladen = true
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) scope.launch {
            val alt = fotoPfad
            fotoPfad = vm.saveBitmap(bmp)
            vm.fotoLoeschen(alt)
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) scope.launch {
            vm.saveUri(uri)?.let { neu ->
                val alt = fotoPfad
                fotoPfad = neu
                vm.fotoLoeschen(alt)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editId == null) "Neuer Boulder" else "Boulder bearbeiten") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Zurück") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
        ) {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item {
                ExposedDropdownMenuBox(
                    expanded = halleMenuOpen,
                    onExpandedChange = { halleMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = halle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Welche Halle?") },
                        placeholder = { Text("Halle auswählen …") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = halleMenuOpen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = halleMenuOpen,
                        onDismissRequest = { halleMenuOpen = false }
                    ) {
                        val namen = (hallen.map { it.name } + halle)
                            .filter { it.isNotBlank() }
                            .distinct()
                        if (namen.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Noch keine Hallen angelegt") },
                                onClick = { }
                            )
                        }
                        namen.forEach { n ->
                            DropdownMenuItem(
                                text = { Text(n) },
                                onClick = {
                                    halle = n
                                    vm.onHalleGeaendert(n)
                                    // Grad aus dem ggf. anderen System der neuen Halle nicht übernehmen
                                    grad = ""
                                    neueHalleDialogOffen = false
                                    halleMenuOpen = false
                                },
                                leadingIcon = if (halle == n) {
                                    { Icon(Icons.Filled.Check, null) }
                                } else null
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("＋ Neue Halle hinzufügen") },
                            onClick = {
                                neueHalleDialogOffen = true
                                halleMenuOpen = false
                            },
                            leadingIcon = { Icon(Icons.Filled.Add, null) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text("Name") }, singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    sektor, { sektor = it }, Modifier.fillMaxWidth(),
                    label = { Text("Sektor / Bereich") }, singleLine = true
                )
            }
            item {
                Text("Griff-Farbe", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FARBEN.forEach { f ->
                        FilterChip(
                            selected = farbe == f,
                            onClick = { farbe = f },
                            label = { Text(f) },
                            leadingIcon = if (farbe == f) {
                                { Icon(Icons.Filled.Check, null) }
                            } else null
                        )
                    }
                }
            }
            item {
                val system = gewaehlteHalle?.system ?: GradSystem.EUROPAEISCH
                val stufen = remember(gewaehlteHalle?.stufenJson) {
                    stufenAusJson(gewaehlteHalle?.stufenJson)
                }
                val optionen: List<Pair<String, String>> = when {
                    system == GradSystem.EIGENES ->
                        stufen.map { it.name to it.beschreibung }
                    else -> GRAD_VORSCHLAEGE.map { it to "" }
                }
                var gradMenuOpen by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = gradMenuOpen,
                    onExpandedChange = { gradMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = grad,
                        onValueChange = {},
                        readOnly = true,
                        label = {
                            Text(
                                if (system == GradSystem.EIGENES) "Stufe (System der Halle)"
                                else "Schwierigkeit"
                            )
                        },
                        placeholder = { Text("Auswählen …") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = gradMenuOpen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = gradMenuOpen,
                        onDismissRequest = { gradMenuOpen = false }
                    ) {
                        if (optionen.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Keine Stufen definiert") },
                                onClick = { }
                            )
                        }
                        optionen.forEach { (name, beschreibung) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (beschreibung.isBlank()) name
                                        else "$name · $beschreibung"
                                    )
                                },
                                onClick = {
                                    grad = name
                                    gradMenuOpen = false
                                },
                                leadingIcon = if (grad == name) {
                                    { Icon(Icons.Filled.Check, null) }
                                } else null
                            )
                        }
                    }
                }
                if (system == GradSystem.EIGENES && stufen.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Diese Halle hat ein eigenes System ohne Stufen — bitte lege unter Hallen Stufen an.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            item {
                Text("Passt die Schwierigkeit zum Setter-Grad?", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradBewertung.entries.forEach { bw ->
                        FilterChip(
                            selected = gradBewertung == bw,
                            onClick = { gradBewertung = if (gradBewertung == bw) null else bw },
                            label = { Text(bw.label) },
                            leadingIcon = if (gradBewertung == bw) {
                                { Icon(Icons.Filled.Check, null) }
                            } else null
                        )
                    }
                }
            }
            item {
                Text("Tags", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TAG_VORSCHLAEGE.forEach { t ->
                        FilterChip(
                            selected = t in tags,
                            onClick = { tags = if (t in tags) tags - t else tags + t },
                            label = { Text("#$t") }
                        )
                    }
                }
            }
            item {
                Text("Foto", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { cameraLauncher.launch(null) }) { Text("Kamera") }
                    OutlinedButton(onClick = { galleryLauncher.launch("image/*") }) { Text("Galerie") }
                    if (fotoPfad != null) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                vm.fotoLoeschen(fotoPfad)
                                fotoPfad = null
                            }
                        }) { Text("Entfernen") }
                    }
                }
                if (fotoPfad != null) {
                    Spacer(Modifier.height(8.dp))
                    AsyncImage(
                        model = "file://$fotoPfad",
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            item {
                OutlinedTextField(
                    kommentar, { kommentar = it }, Modifier.fillMaxWidth(),
                    label = { Text("Kommentar / Beta") }, minLines = 3
                )
            }
            }
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Button(
                onClick = {
                    val b = Boulder(
                        id = editId ?: 0,
                        name = name.trim(),
                        halle = halle.trim(),
                        sektor = sektor.trim(),
                        farbe = farbe,
                        grad = grad.trim(),
                        gradBewertung = gradBewertung,
                        tags = tags.joinToString(","),
                        fotoPfad = fotoPfad,
                        kommentar = kommentar.trim()
                    )
                    vm.save(b, isEdit = editId != null, onDone = onDone)
                },
                enabled = halle.isNotBlank() && name.isNotBlank() && grad.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Speichern") }
        }
    }

    if (neueHalleDialogOffen) {
        HalleDialog(
            titel = "Neue Halle",
            initialName = "",
            initialSystem = GradSystem.EUROPAEISCH,
            initialStufenJson = "[]",
            loeschenSichtbar = false,
            onDismiss = { neueHalleDialogOffen = false },
            onSave = { name, system, stufen, onResult ->
                vm.addHalleMitSystem(name, system, stufen) { neuerName ->
                    halle = neuerName
                    vm.onHalleGeaendert(neuerName)
                    grad = ""
                    neueHalleDialogOffen = false
                    onResult(true)
                }
            },
            onDelete = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoulderDetailScreen(
    vm: BoulderDetailViewModel,
    onBack: () -> Unit,
    onLog: (Long) -> Unit,
    onEdit: (Long) -> Unit
) {
    val boulder by vm.boulder.collectAsState()
    val begehungen by vm.begehungen.collectAsState()
    val b = boulder ?: return
    var boulderLoeschen by remember { mutableStateOf(false) }
    var inaktivMarkieren by remember { mutableStateOf(false) }
    var begehungLoeschen by remember { mutableStateOf<Begehung?>(null) }
    var begehungEdit by remember { mutableStateOf<Begehung?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(b.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Zurück") }
                },
                actions = {
                    // Inaktive Boulder sind schreibgeschützt: kein Bearbeiten/Archivieren mehr, aber löschbar
                    if (b.aktiv) {
                        IconButton(onClick = { onEdit(b.id) }) { Icon(Icons.Filled.Edit, "Bearbeiten") }
                        IconButton(onClick = { inaktivMarkieren = true }) {
                            Icon(Icons.Filled.Archive, "Als nicht aktiv markieren")
                        }
                    }
                    IconButton(onClick = { boulderLoeschen = true }) { Icon(Icons.Filled.Delete, "Löschen") }
                }
            )
        },
        floatingActionButton = {
            if (b.aktiv) {
                FloatingActionButton(onClick = { onLog(b.id) }) {
                    Icon(Icons.Filled.Add, "Begehung loggen")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (b.fotoPfad != null) {
                item {
                    AsyncImage(
                        model = "file://${b.fotoPfad}",
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(farbeZuColor(b.farbe))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(b.farbe, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        "Grad: ${b.grad}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (b.gradBewertung != null) {
                        Spacer(Modifier.width(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("Setter-Grad: ${b.gradBewertung.label}") }
                        )
                    }
                    if (!b.aktiv) {
                        Spacer(Modifier.width(8.dp))
                        AssistChip(onClick = {}, label = { Text("Nicht aktiv") })
                    }
                }
                Text("${b.halle} · ${b.sektor}", style = MaterialTheme.typography.bodySmall)
            }
            if (b.tags.isNotBlank()) {
                item {
                    Text(
                        b.tags.split(",").joinToString(" ") { "#$it" },
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            if (b.kommentar.isNotBlank()) {
                item { Text(b.kommentar) }
            }
            item {
                Text("Begehungen (${begehungen.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(begehungen, key = { it.id }) { g ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(formatDatum(g.datum), style = MaterialTheme.typography.bodySmall)
                            Text(
                                g.notiz.ifBlank { "—" },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        AssistChip(onClick = {}, label = { Text(g.typ.label) })
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${g.versuche} ${if (g.versuche == 1) "Versuch" else "Versuche"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (b.aktiv) {
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { begehungEdit = g },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Edit, "Begehung bearbeiten", Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { begehungLoeschen = g },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Delete, "Begehung löschen", Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (boulderLoeschen) {
        ConfirmLoeschenDialog(
            titel = "Boulder löschen?",
            text = "„${b.name}“ wird inklusive aller Begehungen und des Fotos endgültig gelöscht.",
            onConfirm = { vm.delete(b, onBack) },
            onDismiss = { boulderLoeschen = false }
        )
    }
    if (inaktivMarkieren) {
        ConfirmLoeschenDialog(
            titel = "Als nicht aktiv markieren?",
            text = "„${b.name}“ wird archiviert (z. B. Wand neu geschraubt) und kann danach nicht mehr bearbeitet oder geloggt werden. Löschen bleibt möglich.",
            confirmText = "Markieren",
            onConfirm = { vm.deaktivieren(b) { inaktivMarkieren = false } },
            onDismiss = { inaktivMarkieren = false }
        )
    }
    begehungLoeschen?.let { g ->
        ConfirmLoeschenDialog(
            titel = "Begehung löschen?",
            text = "Eintrag vom ${formatDatum(g.datum)} wird endgültig gelöscht.",
            onConfirm = {
                vm.deleteBegehung(g)
                begehungLoeschen = null
            },
            onDismiss = { begehungLoeschen = null }
        )
    }
    begehungEdit?.let { g ->
        BegehungBearbeitenDialog(
            begehung = g,
            onSave = { aktualisiert ->
                vm.updateBegehung(aktualisiert)
                begehungEdit = null
            },
            onDismiss = { begehungEdit = null }
        )
    }
}
