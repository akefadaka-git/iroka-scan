package com.iroka.scan.ui

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import com.iroka.scan.R
import com.iroka.scan.account.AccountStore
import com.iroka.scan.ui.screens.AccountGateScreen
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
    SRGB("srgb", "sRGB Studio"),
    MIDNIGHT("midnight", "Midnight"),
    OCEAN("ocean", "Ocean"),
    FOREST("forest", "Forest"),
    GRAPHITE("graphite", "Graphite");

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
    var iconPack by remember {
        mutableStateOf(preferences.getString("icon_pack", "outlined") ?: "outlined")
    }
    SideEffect {
        preferences.edit()
            .putString(THEME_KEY, themeChoice.storedValue)
            .putString("icon_pack", iconPack)
            .apply()
    }

    val darkTheme = when (themeChoice) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT, ThemeChoice.WARM, ThemeChoice.SRGB -> false
        ThemeChoice.DARK, ThemeChoice.NEON, ThemeChoice.FUTURISTIC, ThemeChoice.AURORA,
        ThemeChoice.MIDNIGHT, ThemeChoice.OCEAN, ThemeChoice.FOREST, ThemeChoice.GRAPHITE -> true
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
        val accountStore = remember { AccountStore(context) }
        var showAccount by rememberSaveable { mutableStateOf(false) }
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
            showAccount = false
            scope.launch { drawerState.close() }
        }

        BackHandler(enabled = selected != AppDestination.HOME || drawerState.isOpen || showAccount) {
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else if (showAccount) {
                showAccount = false
            } else {
                selectedName = AppDestination.HOME.name
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandMark(Modifier.size(48.dp))
                        Column {
                            Text(
                                text = "IROKA SCAN",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Your document workspace",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    AppDestination.entries.forEach { destination ->
                        NavigationDrawerItem(
                            label = { Text(destination.label) },
                            selected = selected == destination,
                            icon = { Icon(destination.iconFor(iconPack), contentDescription = destination.description) },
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
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BrandMark(Modifier.size(30.dp))
                                Column {
                                    Text(
                                        text = "IROKA SCAN",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (showAccount) "Profile & account" else selected.label,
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
                            IconButton(onClick = { showAccount = true }) {
                                Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    )
                },
                bottomBar = {
                    if (!showAccount && LocalConfiguration.current.screenWidthDp < 600) {
                        NavigationBar {
                            AppDestination.entries.forEach { destination ->
                                NavigationBarItem(
                                    selected = selected == destination,
                                    onClick = { navigate(destination) },
                                    icon = { Icon(destination.iconFor(iconPack), contentDescription = destination.description) },
                                    label = { Text(destination.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!showAccount && (selected == AppDestination.HOME || selected == AppDestination.DOCUMENTS)) {
                        ExtendedFloatingActionButton(
                            onClick = { navigate(AppDestination.SCAN) },
                            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            text = { Text("Scan document") },
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.background,
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                ) {
                    val wideLayout = maxWidth >= 600.dp
                    Row(Modifier.fillMaxSize()) {
                        if (wideLayout) {
                            NavigationRail {
                                AppDestination.entries.forEach { destination ->
                                    NavigationRailItem(
                                        selected = selected == destination,
                                        onClick = { navigate(destination) },
                                        icon = { Icon(destination.iconFor(iconPack), contentDescription = destination.description) },
                                        label = { Text(destination.label) },
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            if (showAccount) {
                                AccountGateScreen(
                                    store = accountStore,
                                    onBack = { showAccount = false },
                                    onMessage = showMessage,
                                )
                            } else when (selected) {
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
                                    iconPack = iconPack,
                                    onIconPack = { iconPack = it },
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
