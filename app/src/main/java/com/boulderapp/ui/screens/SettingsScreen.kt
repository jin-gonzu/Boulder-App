package com.boulderapp.ui.screens

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.boulderapp.update.UpdateManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(updateManager: UpdateManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateState by updateManager.state.collectAsStateWithLifecycle()

    val versionInfo = remember {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            (info.versionName ?: "-") to info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(context.packageName, 0)
            (info.versionName ?: "-") to info.versionCode.toLong()
        }
    }
    val (versionName, versionCode) = versionInfo

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Info", style = MaterialTheme.typography.titleMedium)
                    Text("Version: $versionName (Code $versionCode)")
                    Text(
                        "Paket: ${context.packageName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Update", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (val s = updateState) {
                            is UpdateManager.UiState.Idle -> "Noch kein Update geprüft."
                            is UpdateManager.UiState.Checking -> "Suche nach Updates …"
                            is UpdateManager.UiState.Available ->
                                "Update verfügbar: ${s.info.versionName} (${s.info.tag})"
                            is UpdateManager.UiState.Downloading ->
                                "Lade herunter … ${if (s.progress >= 0) "${s.progress} %" else ""}"
                            is UpdateManager.UiState.ReadyToInstall ->
                                "Bereit zur Installation: ${s.info.versionName}"
                            is UpdateManager.UiState.Error -> "Fehler: ${s.message}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { scope.launch { updateManager.checkForUpdate() } }) {
                        Text("Nach Updates suchen")
                    }
                }
            }
        }
    }
}
