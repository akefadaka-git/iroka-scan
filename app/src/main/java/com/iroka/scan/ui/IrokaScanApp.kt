package com.iroka.scan.ui

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import com.iroka.scan.ui.navigation.AppDestination
import com.iroka.scan.ui.screens.DocumentsScreen
import com.iroka.scan.ui.screens.HomeScreen
import com.iroka.scan.capture.SmartCaptureScreen
import com.iroka.scan.ui.screens.SettingsScreen
import com.iroka.scan.ui.screens.ToolsScreen
import com.iroka.scan.ui.screens.VaultScreen
import com.iroka.scan.ui.theme.IrokaScanTheme
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

private enum class ThemeChoice(val storedValue: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    NEON("neon", "Neon"),
    FUTURISTIC("futuristic", "Futuristic"),
    AURORA("aurora", "Aurora"),
    WARM("warm", "Warm"),
    SRGB("srgb", "sRGB Studio");

    companion object {
        fun from(value: String?): ThemeChoice =
            entries.firstOrNull { it.storedValue == value } ?: SYSTEM
    }
}

private const val PREFERENCES_NAME = "iroka_scan_preferences"
private const val THEME_KEY = "theme_choice"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrokaScanApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val preferences = remember {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    var themeChoice by remember {
        mutableStateOf(ThemeChoice.from(preferences.getString(THEME_KEY, "system")))
    }
    SideEffect {
        preferences.edit().putString(THEME_KEY, themeChoice.storedValue).apply()
    }

    val darkTheme = when (themeChoice) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT, ThemeChoice.WARM, ThemeChoice.SRGB -> false
        ThemeChoice.DARK, ThemeChoice.NEON, ThemeChoice.FUTURISTIC, ThemeChoice.AURORA -> true
    }

    IrokaScanTheme(themeChoice = themeChoice.storedValue, systemDarkTheme = darkTheme) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        var selectedName by rememberSaveable { mutableStateOf(AppDestination.HOME.name) }
        var dialogMessage by remember { mutableStateOf<String?>(null) }
        var searchOpen by remember { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        val selected = AppDestination.valueOf(selectedName)

        val showMessage: (String) -> Unit = { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
        val navigate: (AppDestination) -> Unit = { destination ->
            selectedName = destination.name
            scope.launch { drawerState.close() }
        }

        BackHandler(enabled = selected != AppDestination.HOME || drawerState.isOpen) {
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else {
                selectedName = AppDestination.HOME.name
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = selected != AppDestination.SCAN,
            drawerContent = {
                ModalDrawerSheet {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BrandMark(Modifier.size(42.dp).semantics { contentDescription = "IROKA SCAN logo" })
                            Text(
                                text = "IROKA SCAN",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Your document workspace",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppDestination.entries.forEach { destination ->
                        NavigationDrawerItem(
                            label = { Text(destination.label) },
                            selected = selected == destination,
                            icon = { Icon(destination.icon, contentDescription = destination.description) },
                            onClick = { navigate(destination) },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "OFFLINE-FIRST • USER CONTROLLED",
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) {
            Scaffold(
                topBar = {
                    if (selected != AppDestination.SCAN) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrandMark(Modifier.size(32.dp).semantics { contentDescription = "IROKA SCAN logo" })
                                Column {
                                    Text(
                                        text = "IROKA SCAN",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = selected.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                            }
                        },
                        actions = {
                            IconButton(onClick = { searchOpen = true }) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search")
                            }
                            IconButton(onClick = {
                                showMessage("Notifications are not active in this UI-01 milestone.")
                            }) {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            }
                            IconButton(onClick = {
                                dialogMessage = "Your profile and account controls will be available when account features are introduced. IROKA SCAN's core workspace is designed to work locally."
                            }) {
                                Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                    }
                },
                bottomBar = {
                    if (selected != AppDestination.SCAN) {
                        val compactLayout = LocalConfiguration.current.screenWidthDp < 600
                        val showScanAction = selected == AppDestination.HOME ||
                            selected == AppDestination.DOCUMENTS
                        Column {
                            if (showScanAction) {
                                Surface(color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        ExtendedFloatingActionButton(
                                            onClick = { navigate(AppDestination.SCAN) },
                                            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                            text = { Text("Scan document") },
                                        )
                                    }
                                }
                            }
                            if (compactLayout) {
                                NavigationBar {
                                    AppDestination.entries.forEach { destination ->
                                        NavigationBarItem(
                                            selected = selected == destination,
                                            onClick = { navigate(destination) },
                                            icon = { Icon(destination.icon, contentDescription = destination.description) },
                                            label = {
                                                Text(
                                                    text = if (destination == AppDestination.DOCUMENTS) "Docs" else destination.label,
                                                    maxLines = 1,
                                                    fontSize = 10.sp,
                                                    letterSpacing = (-0.25).sp,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                ) {
                    val wideLayout = maxWidth >= 600.dp
                    Row(Modifier.fillMaxSize()) {
                        if (wideLayout && selected != AppDestination.SCAN) {
                            NavigationRail {
                                AppDestination.entries.forEach { destination ->
                                    NavigationRailItem(
                                        selected = selected == destination,
                                        onClick = { navigate(destination) },
                                        icon = { Icon(destination.icon, contentDescription = destination.description) },
                                        label = { Text(destination.label) },
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            when (selected) {
                                AppDestination.HOME -> HomeScreen(
                                    onScan = { navigate(AppDestination.SCAN) },
                                    onDocuments = { navigate(AppDestination.DOCUMENTS) },
                                    onTools = { navigate(AppDestination.TOOLS) },
                                    onMessage = showMessage,
                                )
                                AppDestination.SCAN -> SmartCaptureScreen(onMessage = showMessage)
                                AppDestination.DOCUMENTS -> DocumentsScreen(
                                    onScan = { navigate(AppDestination.SCAN) },
                                    onMessage = showMessage,
                                )
                                AppDestination.TOOLS -> ToolsScreen(onMessage = showMessage)
                                AppDestination.VAULT -> VaultScreen(onMessage = showMessage)
                                AppDestination.SETTINGS -> SettingsScreen(
                                    themeChoice = themeChoice.storedValue,
                                    onThemeChoice = { value -> themeChoice = ThemeChoice.from(value) },
                                    onMessage = showMessage,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (searchOpen) {
            AlertDialog(
                onDismissRequest = { searchOpen = false },
                title = { Text("Search your workspace") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Document name or text") },
                            placeholder = { Text("Search documents") },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Search becomes active when the document index is introduced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        searchOpen = false
                        showMessage("Document search is scheduled with the library milestone.")
                    }) { Text("Close") }
                },
                dismissButton = {
                    TextButton(onClick = { searchQuery = "" }) { Text("Clear") }
                },
            )
        }

        dialogMessage?.let { message ->
            AlertDialog(
                onDismissRequest = { dialogMessage = null },
                title = { Text("IROKA SCAN") },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { dialogMessage = null }) { Text("OK") }
                },
            )
        }
    }
}
