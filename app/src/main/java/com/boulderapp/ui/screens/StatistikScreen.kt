package com.boulderapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.boulderapp.ui.StatistikViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatistikScreen(vm: StatistikViewModel) {
    val totals by vm.totals.collectAsState()
    val proGrad by vm.proGrad.collectAsState()
    val proMonat by vm.proMonat.collectAsState()
    val top by vm.top.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Statistik") }) }) { padding ->
        LazyColumn(
            Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Begehungen", "${totals?.total ?: 0}", Modifier.weight(1f))
                    val flash = totals?.flash ?: 0
                    val total = totals?.total ?: 0
                    val quote = if (total > 0) "${flash * 100 / total} %" else "—"
                    StatCard("Flash-Quote", quote, Modifier.weight(1f))
                }
            }
            if (totals?.total == 0) {
                item {
                    Text(
                        "Logge Begehungen, um Statistiken zu sehen.",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            if (proGrad.isNotEmpty()) {
                item {
                    Text("Begehungen pro Grad", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    BarChart(proGrad.map { it.grad to it.count })
                }
            }
            if (proMonat.isNotEmpty()) {
                item {
                    Text("Verlauf pro Monat", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    BarChart(proMonat.map { it.monat to it.count })
                }
            }
            if (top.isNotEmpty()) {
                item { Text("Meiste Versuche", style = MaterialTheme.typography.titleMedium) }
                items(top, key = { it.boulderId }) { t ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Grad ${t.grad} · ${t.anzahl} Begehungen",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                "${t.versucheSum} Versuche",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(titel: String, wert: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                wert,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(titel, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun BarChart(data: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val max = data.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        data.forEach { (label, value) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.width(64.dp), style = MaterialTheme.typography.bodySmall)
                Box(
                    Modifier
                        .weight(1f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(value.toFloat() / max)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("$value", Modifier.width(28.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
