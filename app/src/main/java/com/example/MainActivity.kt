package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.app.BenchmarksAndGuideScreen
import com.example.ui.app.LibraryAndGraphScreen
import com.example.ui.app.NeuralAndProfileScreen
import com.example.ui.app.PrismHubViewModel
import com.example.ui.app.SandboxKeyboardScreen
import com.example.ui.theme.PrismAccentPreset
import com.example.ui.theme.PrismKeysTheme
import kotlinx.serialization.Serializable

@Serializable object RouteSandbox
@Serializable object RouteLibrary
@Serializable object RouteNeuralProfile
@Serializable object RouteBenchmarksGuide

data class HubNavTab(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PrismHubViewModel = viewModel()
            val settings by viewModel.settings.collectAsState()
            PrismKeysTheme(
                accentPreset = PrismAccentPreset.fromId(settings.accentPresetId),
                darkTheme = settings.darkTheme
            ) {
                PrismHubRoot(viewModel)
            }
        }
    }
}

@Composable
fun PrismHubRoot(viewModel: PrismHubViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val dest = backStack?.destination

    val tabs = listOf(
        HubNavTab(RouteSandbox, "Sandbox", Icons.Filled.Keyboard, "nav_sandbox"),
        HubNavTab(RouteLibrary, "Library", Icons.Filled.Hub, "nav_library"),
        HubNavTab(RouteNeuralProfile, "Neural", Icons.Filled.Psychology, "nav_neural"),
        HubNavTab(RouteBenchmarksGuide, "Bench", Icons.Filled.Build, "nav_bench")
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = dest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(RouteSandbox) { saveState = true }
                                    }
                                },
                                icon = { Icon(tab.icon, tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = dest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(RouteSandbox) { saveState = true }
                                    }
                                },
                                icon = { Icon(tab.icon, tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = RouteSandbox,
                        modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
                    ) {
                        composable<RouteSandbox> { SandboxKeyboardScreen(viewModel) }
                        composable<RouteLibrary> { LibraryAndGraphScreen(viewModel) }
                        composable<RouteNeuralProfile> { NeuralAndProfileScreen(viewModel) }
                        composable<RouteBenchmarksGuide> { BenchmarksAndGuideScreen(viewModel) }
                    }
                }
            }
        }
    }
}
