package com.hannah.eaglyric

import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hannah.eaglyric.data.remote.UpdateChecker
import com.hannah.eaglyric.ui.MainViewModel
import com.hannah.eaglyric.ui.screens.AddSongScreen
import com.hannah.eaglyric.ui.screens.HomeScreen
import com.hannah.eaglyric.ui.screens.LiveLeadingScreen
import com.hannah.eaglyric.ui.screens.SongDetailScreen
import com.hannah.eaglyric.ui.screens.SettingsScreen
import com.hannah.eaglyric.ui.screens.SuperadminScreen
import com.hannah.eaglyric.ui.screens.AuditLogsScreen
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.EaglyricTheme
import com.hannah.eaglyric.ui.theme.rememberReducedMotion
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as EaglyricApplication
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.container.repository)
            )
            val persistedDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()

            CornerThemeRevealContainer(
                persistedDarkTheme = persistedDarkTheme,
                onPersistThemeToggle = viewModel::toggleDarkTheme
            ) { activeDarkTheme, triggerCornerThemeSwitch, onThemeOriginMeasured ->
                EaglyricTheme(darkTheme = activeDarkTheme) {
                    EaglyricAppNavHost(
                        viewModel = viewModel,
                        isDarkTheme = activeDarkTheme,
                        onToggleThemeWithReveal = triggerCornerThemeSwitch,
                        onThemeButtonPositioned = onThemeOriginMeasured,
                        onUpdateSystemBars = { useLightIcons ->
                            val controller = WindowCompat.getInsetsController(window, window.decorView)
                            controller.isAppearanceLightStatusBars = !useLightIcons
                            controller.isAppearanceLightNavigationBars = !useLightIcons
                        }
                    )
                }
            }
        }
    }
}

/**
 * Hardware-accelerated theme wave container:
 * 1. Captures the outgoing theme into a GPU texture.
 * 2. Warms the full-tree recomposition for one rendered frame underneath the full-opacity snapshot
 *    so zero recompositions or DataStore disk writes compete with the animation frames.
 * 3. Sweeps a soft radial-feathered `BlendMode.DstOut` wave from the exact tapped theme button
 *    (or cross-fades gently when system reduced motion is enabled).
 */
@Composable
private fun CornerThemeRevealContainer(
    persistedDarkTheme: Boolean,
    onPersistThemeToggle: () -> Unit,
    content: @Composable (
        activeDarkTheme: Boolean,
        triggerThemeSwitch: () -> Unit,
        onThemeOriginMeasured: (Offset) -> Unit
    ) -> Unit
) {
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val reducedMotion = rememberReducedMotion()

    var displayedDarkTheme by rememberSaveable { mutableStateOf(persistedDarkTheme) }
    var previousThemeSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var isAnimatingReveal by remember { mutableStateOf(false) }
    var revealOrigin by remember { mutableStateOf(Offset.Unspecified) }
    val revealProgress = remember { Animatable(1f) }

    LaunchedEffect(persistedDarkTheme) {
        if (!isAnimatingReveal && displayedDarkTheme != persistedDarkTheme) {
            displayedDarkTheme = persistedDarkTheme
        }
    }

    val triggerThemeSwitch: () -> Unit = {
        if (!isAnimatingReveal) {
            scope.launch {
                val snapshot = runCatching { graphicsLayer.toImageBitmap() }.getOrNull()
                if (snapshot != null) {
                    isAnimatingReveal = true
                    previousThemeSnapshot = snapshot
                    revealProgress.snapTo(0f)

                    // Recompose the target theme beneath the 100%-opaque snapshot and wait for
                    // the frame to settle so the reveal runs at locked 60/120fps without stutter.
                    val targetDark = !displayedDarkTheme
                    displayedDarkTheme = targetDark
                    withFrameNanos { }
                    withFrameNanos { }

                    try {
                        revealProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = if (reducedMotion) {
                                tween(durationMillis = 180)
                            } else {
                                tween(
                                    durationMillis = EaglyricMotion.THEME_REVEAL_MS,
                                    easing = EaglyricMotion.ThemeWaveEasing
                                )
                            }
                        )
                    } finally {
                        previousThemeSnapshot = null
                        isAnimatingReveal = false
                        if (persistedDarkTheme != targetDark) {
                            onPersistThemeToggle()
                        }
                    }
                } else {
                    displayedDarkTheme = !displayedDarkTheme
                    onPersistThemeToggle()
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                }
        ) {
            content(
                displayedDarkTheme,
                triggerThemeSwitch,
                { centerInRoot -> revealOrigin = centerInRoot }
            )
        }

        val snapshot = previousThemeSnapshot
        if (snapshot != null && isAnimatingReveal) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
            ) {
                val progress = revealProgress.value
                if (reducedMotion) {
                    drawImage(
                        image = snapshot,
                        alpha = (1f - progress).coerceIn(0f, 1f)
                    )
                } else {
                    drawImage(image = snapshot)

                    if (progress > 0f) {
                        val origin = if (revealOrigin != Offset.Unspecified) {
                            Offset(
                                x = revealOrigin.x.coerceIn(0f, size.width),
                                y = revealOrigin.y.coerceIn(0f, size.height)
                            )
                        } else {
                            Offset(
                                x = (size.width - 36.dp.toPx()).coerceAtLeast(0f),
                                y = 56.dp.toPx().coerceAtMost(size.height)
                            )
                        }

                        val featherPx = 64.dp.toPx()
                        val furthestX = max(origin.x, size.width - origin.x)
                        val furthestY = max(origin.y, size.height - origin.y)
                        val maxRadius = hypot(furthestX, furthestY) + featherPx
                        val outerRadius = (maxRadius * progress).coerceAtLeast(1f)
                        val innerStop = ((outerRadius - featherPx) / outerRadius).coerceIn(0f, 0.99f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to Color.Black,
                                innerStop to Color.Black,
                                1.0f to Color.Transparent,
                                center = origin,
                                radius = outerRadius
                            ),
                            radius = outerRadius,
                            center = origin,
                            blendMode = BlendMode.DstOut
                        )
                    }
                }
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val ADD_SONG = "add_song"
    const val EDIT_SONG = "edit_song/{songId}"
    const val SONG_DETAIL = "song_detail/{songId}"
    const val SONG_FULLSCREEN = "song_fullscreen/{songId}"
    const val LIVE_LEADING = "live_leading"
    const val SETTINGS = "settings"
    const val SUPERADMIN = "superadmin"
    const val SUPERADMIN_AUDIT_LOGS = "superadmin_audit_logs"

    fun editSong(songId: String) = "edit_song/$songId"
    fun songDetail(songId: String) = "song_detail/$songId"
    fun songFullscreen(songId: String) = "song_fullscreen/$songId"
}

@Composable
private fun EaglyricAppNavHost(
    viewModel: MainViewModel,
    isDarkTheme: Boolean,
    onToggleThemeWithReveal: () -> Unit,
    onThemeButtonPositioned: (Offset) -> Unit,
    onUpdateSystemBars: (useLightIcons: Boolean) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    if (!view.isInEditMode) {
        val useLightSystemBarIcons = isDarkTheme ||
            currentRoute == Routes.LIVE_LEADING ||
            currentRoute == Routes.SONG_FULLSCREEN
        SideEffect {
            onUpdateSystemBars(useLightSystemBarIcons)
        }
    }

    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val fontSizeSp by viewModel.lyricFontSizeSp.collectAsStateWithLifecycle()
    val preferredLiveMode by viewModel.preferredLiveMode.collectAsStateWithLifecycle()
    val activeLineup by viewModel.activeLineup.collectAsStateWithLifecycle()
    val adminSession by viewModel.adminSession.collectAsStateWithLifecycle()
    val adminAuthBusy by viewModel.adminAuthBusy.collectAsStateWithLifecycle()
    val adminAuthError by viewModel.adminAuthError.collectAsStateWithLifecycle()
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = Modifier
            .fillMaxSize()
            .background(EaglyricColors.CanvasWarm),
        enterTransition = { EaglyricMotion.forwardEnter(reducedMotion) },
        exitTransition = { EaglyricMotion.forwardExit(reducedMotion) },
        popEnterTransition = { EaglyricMotion.backwardEnter(reducedMotion) },
        popExitTransition = { EaglyricMotion.backwardExit(reducedMotion) }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                uiState = homeState.copy(isDarkTheme = isDarkTheme),
                onSearchChange = viewModel::setSearchQuery,
                onMoodFilterChange = viewModel::setMoodFilter,
                onLanguageFilterChange = viewModel::setLanguageFilter,
                onSelectPage = viewModel::setLibraryPage,
                onLoadMoreHistory = viewModel::loadMoreHistory,
                onSongClick = { songId ->
                    navController.navigate(Routes.songDetail(songId)) {
                        launchSingleTop = true
                    }
                },
                onToggleLineup = viewModel::toggleLineupMembership,
                onRemoveFromLineup = viewModel::removeFromLineup,
                onAddSongClick = {
                    navController.navigate(Routes.ADD_SONG) {
                        launchSingleTop = true
                    }
                },
                onStartLineup = { mode ->
                    viewModel.setPreferredLiveMode(mode)
                    navController.navigate(Routes.LIVE_LEADING) {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                },
                onSyncClick = viewModel::refreshFromCloud,
                onPublishToAll = viewModel::publishToAll,
                onToggleTheme = onToggleThemeWithReveal,
                onThemeButtonPositioned = onThemeButtonPositioned,
                onUndoCompletion = viewModel::undoLineupCompletion,
                onDismissUndo = viewModel::dismissUndoBanner,
                updateInfo = updateInfo,
                onUpdateClick = {
                    val info = updateInfo
                    if (info != null) {
                        viewModel.dismissUpdate()
                        scope.launch {
                            UpdateChecker.downloadAndInstall(context, info.apkUrl)
                        }
                    }
                },
                onDismissUpdate = viewModel::dismissUpdate,
            )
        }

        composable(Routes.ADD_SONG) {
            var duplicateError by rememberSaveable { mutableStateOf<String?>(null) }
            AddSongScreen(
                isAdmin = adminSession.isAdmin,
                duplicateError = duplicateError,
                onClearDuplicateError = { duplicateError = null },
                observeDuplicateExists = { title, mood, language ->
                    viewModel.observeDuplicateExists(
                        title = title,
                        mood = mood,
                        language = language,
                        excludeSongId = null
                    )
                },
                onBack = { navController.popBackStack() },
                onSaveSong = { title, author, slides, language, mood, publish ->
                    viewModel.createSong(title, author, slides, language, mood, publish) { result ->
                        when (result) {
                            is com.hannah.eaglyric.data.repository.SongSaveResult.Saved -> {
                                navController.popBackStack()
                                navController.navigate(Routes.songDetail(result.songId)) {
                                    launchSingleTop = true
                                }
                            }
                            com.hannah.eaglyric.data.repository.SongSaveResult.Duplicate -> {
                                duplicateError = "\"$title\" already exists as ${mood.displayName} · ${language.displayName}."
                            }
                            com.hannah.eaglyric.data.repository.SongSaveResult.Unauthorized -> Unit
                        }
                    }
                }
            )
        }

        composable(
            route = Routes.EDIT_SONG,
            arguments = listOf(navArgument("songId") { type = NavType.StringType })
        ) { entry ->
            val songId = entry.arguments?.getString("songId") ?: return@composable
            val songFlow = remember(songId) { viewModel.observeSong(songId) }
            val cachedSong = remember(songId) { viewModel.getCachedSong(songId) }
            val song by songFlow.collectAsStateWithLifecycle(initialValue = cachedSong)
            var duplicateError by rememberSaveable(songId) { mutableStateOf<String?>(null) }

            AddSongScreen(
                existingSong = song,
                isAdmin = adminSession.isAdmin,
                duplicateError = duplicateError,
                onClearDuplicateError = { duplicateError = null },
                observeDuplicateExists = { title, mood, language ->
                    viewModel.observeDuplicateExists(
                        title = title,
                        mood = mood,
                        language = language,
                        excludeSongId = songId
                    )
                },
                onBack = { navController.popBackStack() },
                onSaveSong = { title, author, slides, language, mood, publish ->
                    viewModel.updateMasterSong(songId, title, author, slides, language, mood, publish) { result ->
                        when (result) {
                            is com.hannah.eaglyric.data.repository.SongSaveResult.Saved -> {
                                navController.popBackStack()
                            }
                            com.hannah.eaglyric.data.repository.SongSaveResult.Duplicate -> {
                                duplicateError = "\"$title\" already exists as ${mood.displayName} · ${language.displayName}."
                            }
                            com.hannah.eaglyric.data.repository.SongSaveResult.Unauthorized -> Unit
                        }
                    }
                }
            )
        }

        composable(
            route = Routes.SONG_DETAIL,
            arguments = listOf(navArgument("songId") { type = NavType.StringType })
        ) { entry ->
            val songId = entry.arguments?.getString("songId") ?: return@composable
            val songFlow = remember(songId) { viewModel.observeSong(songId) }
            val cachedSong = remember(songId) { viewModel.getCachedSong(songId) }
            val song by songFlow.collectAsStateWithLifecycle(initialValue = cachedSong)
            val currentSong = song
            val canEdit = currentSong != null && viewModel.canEditMaster(currentSong, adminSession)

            SongDetailScreen(
                song = currentSong,
                fontSizeSp = fontSizeSp,
                canEditMaster = canEdit,
                onBack = { navController.popBackStack() },
                onAdjustFontSize = viewModel::adjustFontSize,
                onSaveCustomSlides = { entries -> viewModel.setCustomSlides(songId, entries) },
                onResetCustomSlides = { viewModel.resetCustomSlides(songId) },
                onToggleLineup = { currentSong?.let(viewModel::toggleLineupMembership) },
                onViewFullScreen = {
                    navController.navigate(Routes.songFullscreen(songId)) {
                        launchSingleTop = true
                    }
                },
                onEditMaster = {
                    navController.navigate(Routes.editSong(songId)) {
                        launchSingleTop = true
                    }
                },
                onDeleteMaster = {
                    viewModel.deleteMasterSong(songId) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = Routes.SONG_FULLSCREEN,
            arguments = listOf(navArgument("songId") { type = NavType.StringType }),
            enterTransition = {
                if (reducedMotion) {
                    fadeIn(tween(EaglyricMotion.MICRO_MS))
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(320, easing = EaglyricMotion.GlideOutEasing),
                        initialOffset = { it / 4 }
                    ) + fadeIn(tween(240))
                }
            },
            popExitTransition = {
                if (reducedMotion) {
                    fadeOut(tween(EaglyricMotion.MICRO_MS))
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Down,
                        animationSpec = tween(280, easing = EaglyricMotion.GlideOutEasing),
                        targetOffset = { it / 4 }
                    ) + fadeOut(tween(200))
                }
            }
        ) { entry ->
            val songId = entry.arguments?.getString("songId") ?: return@composable
            val songFlow = remember(songId) { viewModel.observeSong(songId) }
            val cachedSong = remember(songId) { viewModel.getCachedSong(songId) }
            val song by songFlow.collectAsStateWithLifecycle(initialValue = cachedSong)
            val currentSong = song

            if (currentSong != null) {
                LiveLeadingScreen(
                    lineup = listOf(currentSong),
                    liveMode = preferredLiveMode,
                    fontSizeSp = fontSizeSp,
                    startInFullScreen = true,
                    isSingleSongPreview = true,
                    onModeChange = viewModel::setPreferredLiveMode,
                    onAdjustFontSize = viewModel::adjustFontSize,
                    onBack = { navController.popBackStack() },
                    onCompleteLineup = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = Routes.LIVE_LEADING,
            enterTransition = {
                if (reducedMotion) {
                    fadeIn(tween(EaglyricMotion.MICRO_MS))
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(320, easing = EaglyricMotion.GlideOutEasing),
                        initialOffset = { it / 4 }
                    ) + fadeIn(tween(240))
                }
            },
            popExitTransition = {
                if (reducedMotion) {
                    fadeOut(tween(EaglyricMotion.MICRO_MS))
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Down,
                        animationSpec = tween(280, easing = EaglyricMotion.GlideOutEasing),
                        targetOffset = { it / 4 }
                    ) + fadeOut(tween(200))
                }
            }
        ) {
            LiveLeadingScreen(
                lineup = activeLineup,
                liveMode = preferredLiveMode,
                fontSizeSp = fontSizeSp,
                onModeChange = viewModel::setPreferredLiveMode,
                onAdjustFontSize = viewModel::adjustFontSize,
                onBack = { navController.popBackStack() },
                onCompleteLineup = {
                    val a11y = context.getSystemService(AccessibilityManager::class.java)
                    val undoDuration = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && a11y != null) {
                        a11y.getRecommendedTimeoutMillis(
                            8_000,
                            AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS
                        ).toLong()
                    } else {
                        8_000L
                    }
                    viewModel.completeActiveLineup(undoDurationMillis = undoDuration) {
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                uiState = homeState.copy(isDarkTheme = isDarkTheme),
                adminAuthBusy = adminAuthBusy,
                adminAuthError = adminAuthError,
                onBack = { navController.popBackStack() },
                onToggleTheme = onToggleThemeWithReveal,
                onThemeButtonPositioned = onThemeButtonPositioned,
                onToggleAutoUpdate = { viewModel.setAutoUpdateEnabled(!homeState.autoUpdateEnabled) },
                onAdminSignIn = viewModel::signInAdmin,
                onAdminRecheckRole = viewModel::recheckAdminRole,
                onAdminSignOut = viewModel::signOutAdmin,
                onClearAdminError = viewModel::clearAdminAuthError,
                onAdminSendReset = { email -> viewModel.sendPasswordResetEmail(email) {} },
                onNavigateToSuperadmin = {
                    navController.navigate(Routes.SUPERADMIN) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.SUPERADMIN) {
            SuperadminScreen(
                onBack = { navController.popBackStack() },
                onNavigateToAuditLogs = {
                    navController.navigate(Routes.SUPERADMIN_AUDIT_LOGS) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.SUPERADMIN_AUDIT_LOGS) {
            AuditLogsScreen(onBack = { navController.popBackStack() })
        }
    }
}
