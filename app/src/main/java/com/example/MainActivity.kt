package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.export.ExportedArtifact
import com.example.ui.DiaryViewModel
import com.example.ui.components.DiaryWallpaperBackdrop
import com.example.ui.components.FooterCredit
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.DiaryDetailScreen
import com.example.ui.screens.DiaryEditorScreen
import com.example.ui.screens.DiaryHomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.PrivacyCurtainOverlay
import com.example.ui.screens.SecuritySetupScreen
import com.example.ui.screens.StorageScreen
import com.example.ui.theme.LocalDiaryColors
import com.example.ui.theme.MyLittleDiaryTheme
import kotlinx.coroutines.delay

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DIARY("tab_diary", "Diary", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    CALENDAR("tab_calendar", "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    CUSTOMIZE("tab_customize", "Studio", Icons.Rounded.Palette, Icons.Outlined.Palette),
    STORAGE("tab_storage", "Storage", Icons.Rounded.Storage, Icons.Outlined.Storage)
}

class MainActivity : FragmentActivity() {

    private val viewModel: DiaryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val security by viewModel.security.collectAsStateWithLifecycle()
            val securityInitialized by viewModel.securityInitialized.collectAsStateWithLifecycle()
            val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
            val inBackgroundCurtain by viewModel.inBackgroundCurtain.collectAsStateWithLifecycle()

            // Flag secure prevents recent-apps snapshot leakage when lock is active
            LaunchedEffect(security.lockEnabled) {
                if (security.lockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Lifecycle observer for background privacy curtain & auto-lock
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppPausedOrBackgrounded()
                        Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Inactivity auto-lock ticker
            LaunchedEffect(security.lockEnabled, security.inactivityTimeoutSeconds, isLocked) {
                while (security.lockEnabled && !isLocked && security.inactivityTimeoutSeconds > 0) {
                    delay(2000L)
                    viewModel.checkInactivityLock()
                }
            }

            MyLittleDiaryTheme(appearance = appearance) {
                val diaryColors = LocalDiaryColors.current

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(pass = PointerEventPass.Initial)
                                    viewModel.recordUserActivity()
                                }
                            }
                        }
                ) {
                    when {
                        !securityInitialized -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(diaryColors.cream)
                            )
                        }
                        !security.setupCompleted -> {
                            SecuritySetupScreen(
                                onGenerateRecoveryKey = viewModel::generateRecoveryKey,
                                onCompleteSetup = viewModel::completeInitialSecuritySetup,
                                onSkip = viewModel::skipInitialSecuritySetup
                            )
                        }
                        security.lockEnabled && isLocked -> {
                            LockScreen(
                                security = security,
                                onVerifyPin = viewModel::tryUnlockWithPin,
                                onVerifyPassword = viewModel::tryUnlockWithPassword,
                                onBiometricUnlocked = viewModel::unlockWithBiometricSuccess,
                                onRecoverAccess = viewModel::tryRecoverAccess
                            )
                        }
                        else -> {
                            MyLittleDiaryMainShell(viewModel = viewModel)
                        }
                    }

                    AnimatedVisibility(
                        visible = inBackgroundCurtain && security.lockEnabled,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        PrivacyCurtainOverlay()
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && viewModel.security.value.lockEnabled) {
            viewModel.onAppPausedOrBackgrounded()
        } else if (hasFocus) {
            viewModel.onAppResumed()
        }
    }
}

@Composable
private fun MyLittleDiaryMainShell(viewModel: DiaryViewModel) {
    val diaryColors = LocalDiaryColors.current
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val filteredEntries by viewModel.filteredEntries.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val security by viewModel.security.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lastExportedArtifact by viewModel.lastExportedArtifact.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: MainTab.DIARY.route
    val showMainTabs = MainTab.entries.any { it.route == currentRoute }

    fun shareArtifact(artifact: ExportedArtifact) {
        val uri = viewModel.repository.mediaStorage.getShareUri(artifact.file)
        val mime = if (artifact.file.extension.equals("pdf", ignoreCase = true)) "application/pdf" else "image/png"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Diary Page"))
    }

    fun openExportedArtifact(artifact: ExportedArtifact) {
        val uri = viewModel.repository.mediaStorage.getShareUri(artifact.file)
        val mime = if (artifact.file.extension.equals("pdf", ignoreCase = true)) "application/pdf" else "image/png"
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val opened = runCatching { context.startActivity(viewIntent) }.isSuccess
        if (!opened) {
            Toast.makeText(context, "No viewer app found; use Share to save or open.", Toast.LENGTH_SHORT).show()
        }
    }

    DiaryWallpaperBackdrop(
        appearance = appearance,
        mediaStorage = viewModel.repository.mediaStorage
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (currentRoute == MainTab.DIARY.route) {
                        FloatingActionButton(
                            onClick = {
                                val today = DiaryViewModel.startOfDayMillis(System.currentTimeMillis())
                                navController.navigate("editor/0/$today")
                            },
                            containerColor = diaryColors.softPink,
                            contentColor = diaryColors.darkText,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("new_entry_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New diary entry")
                        }
                    }
                },
                bottomBar = {
                    Surface(
                        color = diaryColors.cream.copy(alpha = 0.96f),
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            if (showMainTabs && !useRail) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(MainTab.DIARY.route) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = diaryColors.darkText,
                                                selectedTextColor = diaryColors.darkText,
                                                indicatorColor = diaryColors.softPink,
                                                unselectedIconColor = diaryColors.softBrown,
                                                unselectedTextColor = diaryColors.softBrown
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                            FooterCredit()
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showMainTabs && useRail) {
                        NavigationRail(
                            containerColor = diaryColors.cream.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(MainTab.DIARY.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = diaryColors.darkText,
                                        selectedTextColor = diaryColors.darkText,
                                        indicatorColor = diaryColors.softPink,
                                        unselectedIconColor = diaryColors.softBrown,
                                        unselectedTextColor = diaryColors.softBrown
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = MainTab.DIARY.route,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        composable(MainTab.DIARY.route) {
                            DiaryHomeScreen(
                                entries = filteredEntries,
                                allEntries = entries,
                                filterState = filterState,
                                lockEnabled = security.lockEnabled,
                                mediaStorage = viewModel.repository.mediaStorage,
                                onUpdateFilter = viewModel::updateFilter,
                                onClearFilters = viewModel::clearFilters,
                                onOpenEntry = { id ->
                                    viewModel.clearLastExportedArtifact()
                                    navController.navigate("detail/$id")
                                },
                                onCreateEntry = {
                                    val today = DiaryViewModel.startOfDayMillis(System.currentTimeMillis())
                                    navController.navigate("editor/0/$today")
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onLockNow = viewModel::lockNow
                            )
                        }

                        composable(MainTab.CALENDAR.route) {
                            CalendarScreen(
                                entries = entries,
                                mediaStorage = viewModel.repository.mediaStorage,
                                onOpenEntry = { id ->
                                    viewModel.clearLastExportedArtifact()
                                    navController.navigate("detail/$id")
                                },
                                onCreateEntryForDate = { dateMillis ->
                                    navController.navigate("editor/0/$dateMillis")
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable(MainTab.CUSTOMIZE.route) {
                            CustomizeScreen(
                                appearance = appearance,
                                customThemes = customThemes,
                                security = security,
                                onApplyPalette = viewModel::applyPalette,
                                onApplyThemeWithWallpaper = viewModel::applyThemeWithWallpaper,
                                onSaveCustomPalette = viewModel::saveCustomPalette,
                                onDeleteCustomPalette = viewModel::deleteCustomPalette,
                                onExtractThemeFromImage = viewModel::extractThemeFromImage,
                                onSelectWallpaper = viewModel::selectWallpaper,
                                onImportCustomWallpaper = viewModel::importCustomWallpaper,
                                onSelectFonts = viewModel::selectFonts,
                                onLockNow = viewModel::lockNow,
                                onVerifyCredential = viewModel.repository::verifyAnyCredential,
                                onUpdatePin = viewModel.repository::updatePin,
                                onUpdatePassword = viewModel.repository::updatePassword,
                                onUpdateRecovery = viewModel.repository::updateRecovery,
                                onSetBiometricEnabled = viewModel.repository::setBiometricEnabled,
                                onSetLockTimers = viewModel.repository::setLockTimers,
                                onDisableLock = viewModel.repository::disableLock,
                                onGenerateRecoveryKey = viewModel::generateRecoveryKey
                            )
                        }

                        composable(MainTab.STORAGE.route) {
                            StorageScreen(
                                stats = storageStats,
                                entries = entries,
                                onRefreshStats = viewModel::refreshStorageStats,
                                onClearTempCache = viewModel::clearTempCache,
                                onExportJson = viewModel::exportEntriesJson,
                                onImportJson = viewModel::importEntriesJson,
                                onCreateBackup = viewModel::createFullBackup,
                                onInspectBackupUri = viewModel::inspectBackupUri,
                                onInspectBackupBytes = viewModel::inspectBackupBytes,
                                onApplyRestore = viewModel::applyRestore,
                                onDeleteSelectedEntries = viewModel::deleteSelectedEntries,
                                onDeleteAllData = viewModel::deleteAllData
                            )
                        }

                        composable(
                            route = "detail/{entryId}",
                            arguments = listOf(navArgument("entryId") { type = NavType.LongType })
                        ) { backStack ->
                            val entryId = backStack.arguments?.getLong("entryId") ?: 0L
                            val entry by viewModel.repository.observeEntry(entryId)
                                .collectAsStateWithLifecycle(initialValue = entries.firstOrNull { it.id == entryId })
                            entry?.let { current ->
                                DiaryDetailScreen(
                                    entry = current,
                                    mediaStorage = viewModel.repository.mediaStorage,
                                    exportHelper = viewModel.repository.exportHelper,
                                    lastExportedArtifact = lastExportedArtifact,
                                    onDismissExportPreview = viewModel::clearLastExportedArtifact,
                                    onBack = { navController.popBackStack() },
                                    onEdit = {
                                        navController.navigate("editor/${current.id}/${current.entryDateMillis}")
                                    },
                                    onDelete = {
                                        viewModel.deleteEntry(current) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(current) },
                                    onExportPng = { viewModel.exportEntryPng(current) },
                                    onExportPdf = { viewModel.exportEntryPdf(current) },
                                    onOpenExportedFile = ::openExportedArtifact,
                                    onShareExportedFile = ::shareArtifact
                                )
                            }
                        }

                        composable(
                            route = "editor/{entryId}/{dateMillis}",
                            arguments = listOf(
                                navArgument("entryId") { type = NavType.LongType },
                                navArgument("dateMillis") { type = NavType.LongType }
                            )
                        ) { backStack ->
                            val entryId = backStack.arguments?.getLong("entryId") ?: 0L
                            val dateMillis = backStack.arguments?.getLong("dateMillis")
                                ?: DiaryViewModel.startOfDayMillis(System.currentTimeMillis())
                            val existing = remember(entryId, entries) {
                                if (entryId == 0L) null else entries.firstOrNull { it.id == entryId }
                            }
                            DiaryEditorScreen(
                                existingEntry = existing,
                                initialDateMillis = dateMillis,
                                mediaStorage = viewModel.repository.mediaStorage,
                                onImportGalleryImage = viewModel::importGalleryImage,
                                onImportGalleryVideo = viewModel::importGalleryVideo,
                                onFinalizeCameraImage = viewModel::finalizeCameraImage,
                                onFinalizeCameraVideo = viewModel::finalizeCameraVideo,
                                onSave = { savedEntry ->
                                    viewModel.saveEntry(savedEntry) { newId ->
                                        if (entryId == 0L) {
                                            navController.navigate("detail/$newId") {
                                                popUpTo(MainTab.DIARY.route)
                                            }
                                        } else {
                                            navController.popBackStack()
                                        }
                                    }
                                },
                                onCancel = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
