package com.boulderapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.boulderapp.data.BoulderRepository
import com.boulderapp.ui.AddBegehungViewModel
import com.boulderapp.ui.AddBoulderViewModel
import com.boulderapp.ui.BoulderAppTheme
import com.boulderapp.ui.BoulderDetailViewModel
import com.boulderapp.ui.BoulderListViewModel
import com.boulderapp.ui.HallenViewModel
import com.boulderapp.ui.LogbuchViewModel
import com.boulderapp.ui.StatistikViewModel
import com.boulderapp.ui.factoryOf
import com.boulderapp.ui.screens.AddBegehungScreen
import com.boulderapp.ui.screens.AddBoulderScreen
import com.boulderapp.ui.screens.BoulderDetailScreen
import com.boulderapp.ui.screens.BoulderListScreen
import com.boulderapp.ui.screens.HallenScreen
import com.boulderapp.ui.screens.LogbuchScreen
import com.boulderapp.ui.screens.SettingsScreen
import com.boulderapp.ui.screens.StatistikScreen
import com.boulderapp.update.UpdateManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val updateManager by lazy { UpdateManager(applicationContext, lifecycleScope) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as BoulderApplication).repository
        setContent {
            BoulderAppTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val updateState by updateManager.state.collectAsStateWithLifecycle()
                    val scope = rememberCoroutineScope()
                    LaunchedEffect(Unit) { updateManager.checkForUpdate() }
                    val nav = rememberNavController()
                    Scaffold(
                        bottomBar = { BottomBar(nav) }
                    ) { padding ->
                        NavHost(
                            navController = nav,
                            startDestination = "boulder",
                            modifier = Modifier.padding(padding)
                        ) {
                            composable("boulder") {
                                BoulderListScreen(
                                    vm = viewModel(factory = factoryOf { BoulderListViewModel(repo) }),
                                    onOpen = { nav.navigate("boulder/$it") },
                                    onAdd = { nav.navigate("addBoulder") }
                                )
                            }
                            composable(
                                "boulder/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.LongType })
                            ) { back ->
                                val id = back.arguments!!.getLong("id")
                                BoulderDetailScreen(
                                    vm = viewModel(factory = factoryOf { BoulderDetailViewModel(repo, id) }),
                                    onBack = { nav.popBackStack() },
                                    onLog = { nav.navigate("addBegehung/$it") },
                                    onEdit = { nav.navigate("editBoulder/$it") }
                                )
                            }
                            composable("addBoulder") {
                                AddBoulderScreen(
                                    vm = viewModel(factory = factoryOf { AddBoulderViewModel(repo, null) }),
                                    onDone = { nav.popBackStack() },
                                    onBack = { nav.popBackStack() }
                                )
                            }
                            composable(
                                "editBoulder/{id}",
                                arguments = listOf(navArgument("id") { type = NavType.LongType })
                            ) { back ->
                                val id = back.arguments!!.getLong("id")
                                AddBoulderScreen(
                                    vm = viewModel(factory = factoryOf { AddBoulderViewModel(repo, id) }),
                                    onDone = { nav.popBackStack() },
                                    onBack = { nav.popBackStack() }
                                )
                            }
                            composable("hallen") {
                                HallenScreen(
                                    vm = viewModel(factory = factoryOf { HallenViewModel(repo) })
                                )
                            }
                            composable("logbuch") {
                                LogbuchScreen(
                                    vm = viewModel(factory = factoryOf { LogbuchViewModel(repo) }),
                                    onOpenBoulder = { nav.navigate("boulder/$it") }
                                )
                            }
                            composable(
                                "addBegehung/{boulderId}",
                                arguments = listOf(navArgument("boulderId") { type = NavType.LongType })
                            ) { back ->
                                val id = back.arguments!!.getLong("boulderId")
                                AddBegehungScreen(
                                    vm = viewModel(factory = factoryOf { AddBegehungViewModel(repo, id) }),
                                    onDone = { nav.popBackStack() },
                                    onBack = { nav.popBackStack() }
                                )
                            }
                            composable("statistik") {
                                StatistikScreen(
                                    vm = viewModel(factory = factoryOf { StatistikViewModel(repo) })
                                )
                            }
                            composable("settings") {
                                SettingsScreen(updateManager = updateManager)
                            }
                        }
                    }
                    UpdateDialog(
                        state = updateState,
                        manager = updateManager,
                        onRetry = { scope.launch { updateManager.checkForUpdate() } }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateManager.tryInstallPending()
    }
}

@Composable
fun BottomBar(nav: NavController) {
    val items = listOf(
        "boulder" to (Icons.Filled.FitnessCenter to "Boulder"),
        "hallen" to (Icons.Filled.Apartment to "Hallen"),
        "logbuch" to (Icons.Filled.MenuBook to "Logbuch"),
        "statistik" to (Icons.Filled.BarChart to "Statistik"),
        "settings" to (Icons.Filled.Settings to "Settings")
    )
    val current by nav.currentBackStackEntryAsState()
    NavigationBar {
        items.forEach { (route, pair) ->
            val (icon, label) = pair
            NavigationBarItem(
                // Präfix-Match, damit Detail-Screens (z. B. "boulder/{id}") den Tab markiert lassen
                selected = current?.destination?.route?.startsWith(route) == true,
                onClick = {
                    nav.navigate(route) {
                        popUpTo(nav.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun UpdateDialog(
    state: UpdateManager.UiState,
    manager: UpdateManager,
    onRetry: () -> Unit
) {
    when (state) {
        is UpdateManager.UiState.Available -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            title = { Text("Update verfügbar") },
            text = {
                Text("Version ${state.info.versionName} (${state.info.tag}) ist verfügbar. Jetzt herunterladen und installieren?")
            },
            confirmButton = {
                TextButton(onClick = { manager.startDownload(state.info) }) { Text("Herunterladen") }
            },
            dismissButton = {
                TextButton(onClick = { manager.dismiss() }) { Text("Später") }
            }
        )
        is UpdateManager.UiState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Update wird geladen") },
            text = {
                Column {
                    Text("Version ${state.info.versionName} wird heruntergeladen …")
                    Spacer(Modifier.height(8.dp))
                    if (state.progress >= 0) {
                        LinearProgressIndicator(
                            progress = { state.progress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("${state.progress} %")
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {}
        )
        is UpdateManager.UiState.ReadyToInstall -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            title = { Text("Update bereit") },
            text = {
                Text("Version ${state.info.versionName} wurde heruntergeladen und geprüft. Jetzt installieren?")
            },
            confirmButton = {
                TextButton(onClick = { manager.install(state.file) }) { Text("Installieren") }
            },
            dismissButton = {
                TextButton(onClick = { manager.dismiss() }) { Text("Später") }
            }
        )
        is UpdateManager.UiState.Error -> AlertDialog(
            onDismissRequest = { manager.dismiss() },
            title = { Text("Update fehlgeschlagen") },
            text = { Text(state.message) },
            confirmButton = {
                TextButton(onClick = onRetry) { Text("Erneut versuchen") }
            },
            dismissButton = {
                TextButton(onClick = { manager.dismiss() }) { Text("Schließen") }
            }
        )
        else -> {}
    }
}
