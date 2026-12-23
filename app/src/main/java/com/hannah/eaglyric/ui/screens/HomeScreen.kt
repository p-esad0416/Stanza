package com.hannah.eaglyric.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hannah.eaglyric.model.AdminSession
import com.hannah.eaglyric.model.LanguageFilter
import com.hannah.eaglyric.model.LiveMode
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.MoodFilter
import com.hannah.eaglyric.model.ResolvedSlide
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.data.remote.UpdateChecker
import com.hannah.eaglyric.ui.HomeUiState
import com.hannah.eaglyric.ui.components.AdminAccessSheetContent
import com.hannah.eaglyric.ui.components.EditorialFilterChip
import com.hannah.eaglyric.ui.components.HairlineCard
import com.hannah.eaglyric.ui.components.KeycapBadge
import com.hannah.eaglyric.ui.components.PrimaryInkButton
import com.hannah.eaglyric.ui.components.SecondaryHairlineButton
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.EaglyricTheme
import com.hannah.eaglyric.ui.theme.FormFactorPreviews
import com.hannah.eaglyric.ui.theme.WindowWidthSize
import com.hannah.eaglyric.ui.theme.rememberReducedMotion
import com.hannah.eaglyric.ui.theme.rememberWindowWidthSize
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

enum class HomeTab { LIBRARY, HISTORY }

private enum class SettingsTab { MAIN, ACCOUNT, SUPERADMIN }
// ---------------------------------------------------------------------------
// HomeScreen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    adminAuthBusy: Boolean = false,
    adminAuthError: String? = null,
    onSearchChange: (String) -> Unit,
    onMoodFilterChange: (MoodFilter) -> Unit,
    onLanguageFilterChange: (LanguageFilter) -> Unit,
    onSelectPage: (Int) -> Unit = {},
    onLoadMoreHistory: () -> Unit = {},
    onSongClick: (String) -> Unit,
    onToggleLineup: (SongWithCustomization) -> Unit,
    onRemoveFromLineup: (String) -> Unit,
    onAddSongClick: () -> Unit,
    onStartLineup: (LiveMode) -> Unit,
    onSyncClick: () -> Unit,
    onAdminSignIn: (email: String, password: String) -> Unit = { _, _ -> },
    onAdminRecheckRole: () -> Unit = {},
    onAdminSignOut: () -> Unit = {},
    onClearAdminError: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onThemeButtonPositioned: (Offset) -> Unit = {},
    onUndoCompletion: () -> Unit,
    onDismissUndo: () -> Unit,
    updateInfo: UpdateChecker.VersionInfo? = null,
    onUpdateClick: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    onToggleAutoUpdate: () -> Unit = {}
) {
    var showLaunchSheet by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var isLineupExpanded by rememberSaveable { mutableStateOf(false) }

    val widthSize = rememberWindowWidthSize()
    val useSideRail = widthSize != WindowWidthSize.COMPACT
    val showExpandedLineupPane = widthSize == WindowWidthSize.EXPANDED && uiState.activeLineup.isNotEmpty()

    val libraryGridState = rememberLazyGridState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(EaglyricColors.CanvasWarm)
    ) {
        if (useSideRail) {
            AdaptiveSideNavigationRail(
                lineupCount = uiState.activeLineup.size,
                onLeadClick = { showLaunchSheet = true },
                onSettingsClick = { showSettingsSheet = true }
            )
            VerticalDivider(color = EaglyricColors.BorderHairline)
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = EaglyricColors.CanvasWarm,
            topBar = {
                HomeHeader(
                    songCount = uiState.totalSongCount,
                    isSyncing = uiState.isSyncing,
                    pendingCount = uiState.pendingUploadCount,
                    failedCount = uiState.failedUploadCount,
                    firebaseConfigured = uiState.firebaseConfigured,
                    adminSession = uiState.adminSession,
                    applyCutoutPadding = !useSideRail,
                    onAddSongClick = onAddSongClick,
                    onSyncClick = onSyncClick,
                    onSettingsClick = { showSettingsSheet = true },
                    onThemeButtonPositioned = onThemeButtonPositioned
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Update banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = updateInfo != null,
                    enter = androidx.compose.animation.slideInVertically { -it } + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.slideOutVertically { -it } + androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).zIndex(1f)
                ) {
                    if (updateInfo != null) {
                        UpdateBanner(
                            info = updateInfo,
                            onUpdateClick = onUpdateClick,
                            onDismiss = onDismissUpdate
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        AnimatedVisibility(
                            visible = uiState.activeLineup.isNotEmpty() && !showExpandedLineupPane,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(EaglyricMotion.SMALL_MS)),
                            exit = shrinkVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeOut(tween(EaglyricMotion.MICRO_MS))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                            ) {
                                CollapsibleActiveLineupCard(
                                    lineup = uiState.activeLineup,
                                    isExpanded = isLineupExpanded,
                                    onToggleExpand = { isLineupExpanded = !isLineupExpanded },
                                    onRemoveSong = onRemoveFromLineup,
                                    onSongClick = onSongClick
                                )
                            }
                        }

                        LibraryTabContent(
                            uiState = uiState,
                            gridState = libraryGridState,
                            useMultiColumnCards = useSideRail,
                            hasBottomDock = !useSideRail,
                            onSearchChange = onSearchChange,
                            onMoodFilterChange = onMoodFilterChange,
                            onLanguageFilterChange = onLanguageFilterChange,
                            onSelectPage = onSelectPage,
                            onSongClick = onSongClick,
                            onToggleLineup = onToggleLineup,
                            onLeadClick = { showLaunchSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (showExpandedLineupPane) {
                        VerticalDivider(color = EaglyricColors.BorderHairline)
                        ExpandedLineupSupportingPane(
                            lineup = uiState.activeLineup,
                            onSongClick = onSongClick,
                            onRemoveSong = onRemoveFromLineup,
                            onLeadClick = { showLaunchSheet = true },
                            modifier = Modifier
                                .width(304.dp)
                                .fillMaxHeight()
                        )
                    }
                }

                // Undo banner
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (useSideRail) 16.dp else 80.dp
                        )
                ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.showUndoBanner,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EaglyricColors.InkCharcoal,
                        border = BorderStroke(1.dp, EaglyricColors.InkCharcoal),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .width(420.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Set saved to worship history",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EaglyricColors.SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onUndoCompletion) {
                                    Text(
                                        text = "Undo",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = EaglyricColors.StageJoyfulAccent
                                    )
                                }
                                IconButton(
                                    onClick = onDismissUndo,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss notification",
                                        tint = EaglyricColors.SurfaceWhite.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                } // end undo banner Box
            }
        }
    }

    if (showLaunchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLaunchSheet = false },
            containerColor = EaglyricColors.SurfaceWhite
        ) {
            LaunchLineupSheetContent(
                preferredMode = uiState.preferredLiveMode,
                songCount = uiState.activeLineup.size,
                onSelectMode = { mode ->
                    showLaunchSheet = false
                    onStartLineup(mode)
                }
            )
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                onClearAdminError()
                showSettingsSheet = false
            },
            containerColor = EaglyricColors.SurfaceWhite
        ) {
            SettingsSheetContent(
                uiState = uiState,
                adminAuthBusy = adminAuthBusy,
                adminAuthError = adminAuthError,
                onToggleTheme = onToggleTheme,
                onThemeButtonPositioned = onThemeButtonPositioned,
                onAdminSignIn = onAdminSignIn,
                onAdminRecheckRole = onAdminRecheckRole,
                onAdminSignOut = {
                    onAdminSignOut()
                    showSettingsSheet = false
                },
                onClearAdminError = onClearAdminError,
                onToggleAutoUpdate = onToggleAutoUpdate
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Settings sheet
// ---------------------------------------------------------------------------

@Composable
private fun SettingsSheetContent(
    uiState: HomeUiState,
    adminAuthBusy: Boolean,
    adminAuthError: String?,
    onToggleTheme: () -> Unit,
    onThemeButtonPositioned: (Offset) -> Unit,
    onAdminSignIn: (String, String) -> Unit,
    onAdminRecheckRole: () -> Unit,
    onAdminSignOut: () -> Unit,
    onClearAdminError: () -> Unit,
    onToggleAutoUpdate: () -> Unit
) {
    var settingsTab by rememberSaveable { mutableStateOf(SettingsTab.MAIN) }

    when (settingsTab) {
        SettingsTab.MAIN -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                        .semantics { heading() }
                )

                // APPEARANCE section
                Text(
                    text = "APPEARANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = EaglyricColors.InkMuted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                SettingsRow(
                    icon = {
                        Icon(
                            imageVector = if (uiState.isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = if (uiState.isDarkTheme) "Light mode" else "Dark mode",
                    sublabel = if (uiState.isDarkTheme) "Currently dark" else "Currently light",
                    trailingContent = {
                        Box(
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                onThemeButtonPositioned(
                                    Offset(
                                        x = pos.x + coords.size.width / 2f,
                                        y = pos.y + coords.size.height / 2f
                                    )
                                )
                            }
                        ) {
                            Switch(
                                checked = uiState.isDarkTheme,
                                onCheckedChange = { onToggleTheme() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EaglyricColors.SurfaceWhite,
                                    checkedTrackColor = EaglyricColors.InkCharcoal,
                                    uncheckedThumbColor = EaglyricColors.InkCharcoal,
                                    uncheckedTrackColor = EaglyricColors.SurfaceMuted,
                                    uncheckedBorderColor = EaglyricColors.BorderStrong
                                )
                            )
                        }
                    },
                    onClick = onToggleTheme
                )

                HorizontalDivider(color = EaglyricColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // ACCOUNT section
                Text(
                    text = "ACCOUNT",
                    style = MaterialTheme.typography.labelSmall,
                    color = EaglyricColors.InkMuted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                SettingsRow(
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = if (uiState.adminSession.isAdmin) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    iconBg = if (uiState.adminSession.isAdmin) EaglyricColors.InkCharcoal else null,
                    label = when {
                        uiState.adminSession.isSignedIn -> uiState.adminSession.email ?: "Signed in"
                        else -> "Sign In"
                    },
                    sublabel = when {
                        uiState.adminSession.isAdmin -> "Admin · Publishing active"
                        uiState.adminSession.isSignedIn -> "Signed in · pending approval"
                        else -> "Tap to sign in"
                    },
                    onClick = { settingsTab = SettingsTab.ACCOUNT }
                )

                HorizontalDivider(color = EaglyricColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // APP section
                Text(
                    text = "APP",
                    style = MaterialTheme.typography.labelSmall,
                    color = EaglyricColors.InkMuted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                SettingsRow(
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdateAlt,
                            contentDescription = null,
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "Auto-update",
                    sublabel = if (uiState.autoUpdateEnabled) "Updates install automatically" else "Updates disabled",
                    trailingContent = {
                        Switch(
                            checked = uiState.autoUpdateEnabled,
                            onCheckedChange = { onToggleAutoUpdate() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EaglyricColors.SurfaceWhite,
                                checkedTrackColor = EaglyricColors.InkCharcoal,
                                uncheckedThumbColor = EaglyricColors.InkCharcoal,
                                uncheckedTrackColor = EaglyricColors.SurfaceMuted,
                                uncheckedBorderColor = EaglyricColors.BorderStrong
                            )
                        )
                    },
                    onClick = onToggleAutoUpdate
                )

                HorizontalDivider(color = EaglyricColors.BorderHairline)

                SettingsRow(
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "Share app",
                    sublabel = "Share the download link",
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = EaglyricColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, "https://github.com/p-esad0416/Stanza/releases/latest")
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Stanza"))
                    }
                )

                HorizontalDivider(color = EaglyricColors.BorderHairline)

                val pkgInfo = remember(context) {
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EaglyricColors.SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Stanza v${pkgInfo.versionName}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = EaglyricColors.InkCharcoal
                        )
                        Text(
                            text = "Build ${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(pkgInfo)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }

                if (uiState.isSuperAdmin) {
                    HorizontalDivider(color = EaglyricColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "SUPERADMIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = EaglyricColors.InkMuted,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    SettingsRow(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = EaglyricColors.SurfaceWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        iconBg = EaglyricColors.InkCharcoal,
                        label = "Superadmin Panel",
                        sublabel = "Manage accounts, audit logs, stats",
                        onClick = { settingsTab = SettingsTab.SUPERADMIN }
                    )
                }
            }
        }

        SettingsTab.ACCOUNT -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { settingsTab = SettingsTab.MAIN }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Back to settings",
                            tint = EaglyricColors.InkCharcoal
                        )
                    }
                    Text(
                        text = "Admin account",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = EaglyricColors.InkCharcoal,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                HorizontalDivider(color = EaglyricColors.BorderHairline)
                AdminAccessSheetContent(
                    firebaseConfigured = uiState.firebaseConfigured,
                    adminSession = uiState.adminSession,
                    isBusy = adminAuthBusy,
                    isSyncing = uiState.isSyncing,
                    pendingUploadCount = uiState.pendingUploadCount,
                    failedUploadCount = uiState.failedUploadCount,
                    authError = adminAuthError,
                    onSignIn = onAdminSignIn,
                    onRecheckRole = onAdminRecheckRole,
                    onSyncNow = { },
                    onSignOut = onAdminSignOut,
                    onClearError = onClearAdminError
                )
            }
        }

        SettingsTab.SUPERADMIN -> {
            SuperadminPanelContent(
                onBack = { settingsTab = SettingsTab.MAIN }
            )
        }
    }
}


@Composable
private fun SettingsRow(
    icon: @Composable () -> Unit,
    label: String,
    sublabel: String,
    iconBg: Color? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg ?: EaglyricColors.SurfaceMuted),
            contentAlignment = Alignment.Center
        ) { icon() }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = EaglyricColors.InkCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = EaglyricColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = EaglyricColors.InkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Side rail (tablet)
// ---------------------------------------------------------------------------

@Composable
private fun AdaptiveSideNavigationRail(
    lineupCount: Int,
    onLeadClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val leadInteraction = remember { MutableInteractionSource() }
    val leadPressed by leadInteraction.collectIsPressedAsState()
    val leadScale by animateFloatAsState(
        targetValue = if (leadPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "railLeadScale"
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(80.dp)
            .background(EaglyricColors.SurfaceWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(vertical = 16.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(EaglyricColors.InkCharcoal),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.LibraryMusic,
                contentDescription = "Songbook library",
                tint = EaglyricColors.SurfaceWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = lineupCount > 0,
                enter = scaleIn(tween(EaglyricMotion.SMALL_MS)) + fadeIn(tween(EaglyricMotion.SMALL_MS)),
                exit = scaleOut(tween(EaglyricMotion.MICRO_MS)) + fadeOut(tween(EaglyricMotion.MICRO_MS))
            ) {
                Surface(
                    onClick = onLeadClick,
                    interactionSource = leadInteraction,
                    shape = RoundedCornerShape(16.dp),
                    color = EaglyricColors.InkCharcoal,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .semantics {
                            contentDescription = "Lead lineup, $lineupCount ${if (lineupCount == 1) "song" else "songs"}"
                        }
                        .graphicsLayer { scaleX = leadScale; scaleY = leadScale }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(imageVector = Icons.Outlined.PlayArrow, contentDescription = null, tint = EaglyricColors.SurfaceWhite, modifier = Modifier.size(20.dp))
                        Text(text = "$lineupCount", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.SurfaceWhite)
                    }
                }
            }

            Surface(
                onClick = onSettingsClick,
                shape = CircleShape,
                color = EaglyricColors.CanvasWarm,
                border = BorderStroke(1.dp, EaglyricColors.BorderHairline),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Outlined.Settings, contentDescription = "Settings", tint = EaglyricColors.InkSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Expanded lineup pane
// ---------------------------------------------------------------------------

@Composable
private fun ExpandedLineupSupportingPane(
    lineup: List<SongWithCustomization>,
    onSongClick: (String) -> Unit,
    onRemoveSong: (String) -> Unit,
    onLeadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(EaglyricColors.SurfaceWhite)
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Lineup",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.semantics { heading() }
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(EaglyricColors.ReadyBg)
                        .border(1.dp, EaglyricColors.ReadyBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "${lineup.size}", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.ReadyInk)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                lineup.forEach { song ->
                    LineupSongRow(song = song, onClick = { onSongClick(song.id) }, onRemove = { onRemoveSong(song.id) })
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        PrimaryInkButton(text = "Lead (${lineup.size})", onClick = onLeadClick, modifier = Modifier.fillMaxWidth())
    }
}

// ---------------------------------------------------------------------------
// Header: Add + Sync + Settings
// ---------------------------------------------------------------------------

@Composable
private fun HomeHeader(
    songCount: Int,
    isSyncing: Boolean,
    pendingCount: Int,
    failedCount: Int,
    firebaseConfigured: Boolean,
    adminSession: AdminSession,
    applyCutoutPadding: Boolean,
    onAddSongClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onThemeButtonPositioned: (Offset) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val syncLabel = when {
        isSyncing -> "Syncing"
        !firebaseConfigured -> "Offline ready"
        failedCount > 0 -> "$failedCount upload failed"
        pendingCount > 0 -> "$pendingCount waiting"
        else -> "Up to date"
    }
    val statusDotColor = when {
        failedCount > 0 -> EaglyricColors.DangerInk
        isSyncing -> EaglyricColors.JoyfulInk
        pendingCount > 0 -> EaglyricColors.JoyfulInk
        else -> EaglyricColors.ReadyInk
    }
    val spinAngle = if (isSyncing && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "syncSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
            label = "syncRotation"
        )
        angle
    } else { 0f }

    val adminSuffix = if (adminSession.isAdmin) " · Admin" else ""
    val subtitle = "$songCount ${if (songCount == 1) "song" else "songs"} · $syncLabel$adminSuffix"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EaglyricColors.SurfaceWhite)
            .statusBarsPadding()
            .let { if (applyCutoutPadding) it.displayCutoutPadding() else it }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Stanza",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp),
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.semantics { heading() }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusDotColor))
                    AnimatedContent(
                        targetState = subtitle,
                        transitionSpec = { fadeIn(tween(EaglyricMotion.SMALL_MS)) togetherWith fadeOut(tween(EaglyricMotion.MICRO_MS)) },
                        label = "headerSubtitle"
                    ) { text ->
                        Text(text = text, style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Add
                Surface(onClick = onAddSongClick, shape = CircleShape, color = EaglyricColors.CanvasWarm, border = BorderStroke(1.dp, EaglyricColors.BorderStrong), modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(imageVector = Icons.Outlined.Add, contentDescription = "Add new song", tint = EaglyricColors.InkCharcoal, modifier = Modifier.size(18.dp)) }
                }
                // Sync
                if (firebaseConfigured) {
                    Surface(onClick = onSyncClick, shape = CircleShape, color = EaglyricColors.CanvasWarm, border = BorderStroke(1.dp, EaglyricColors.BorderHairline), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = Icons.Outlined.Sync, contentDescription = if (isSyncing) "Syncing songs" else "Sync songs", tint = EaglyricColors.InkSecondary, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = spinAngle })
                        }
                    }
                }
                // Settings
                Surface(
                    onClick = onSettingsClick,
                    shape = CircleShape,
                    color = if (adminSession.isAdmin) EaglyricColors.InkCharcoal else EaglyricColors.CanvasWarm,
                    border = BorderStroke(1.dp, if (adminSession.isAdmin) EaglyricColors.InkCharcoal else EaglyricColors.BorderHairline),
                    modifier = Modifier.size(40.dp).onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        onThemeButtonPositioned(Offset(x = pos.x + coords.size.width / 2f, y = pos.y + coords.size.height / 2f))
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Outlined.Settings, contentDescription = "Settings", tint = if (adminSession.isAdmin) EaglyricColors.SurfaceWhite else EaglyricColors.InkSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        HorizontalDivider(color = EaglyricColors.BorderHairline)
    }
}

// ---------------------------------------------------------------------------
// Bottom floating dock — Lead CTA only
// ---------------------------------------------------------------------------

@Composable
private fun BottomFloatingDock(
    lineupCount: Int,
    onLeadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val leadInteraction = remember { MutableInteractionSource() }
    val leadPressed by leadInteraction.collectIsPressedAsState()
    val leadScale by animateFloatAsState(
        targetValue = if (leadPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "leadCtaScale"
    )

    AnimatedVisibility(
        visible = lineupCount > 0,
        enter = expandHorizontally(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), expandFrom = Alignment.CenterHorizontally) + scaleIn(tween(EaglyricMotion.SMALL_MS)) + fadeIn(tween(EaglyricMotion.SMALL_MS)),
        exit = shrinkHorizontally(animationSpec = tween(EaglyricMotion.MICRO_MS), shrinkTowards = Alignment.CenterHorizontally) + scaleOut(tween(EaglyricMotion.MICRO_MS)) + fadeOut(tween(EaglyricMotion.MICRO_MS)),
        modifier = modifier
    ) {
        Surface(
            onClick = onLeadClick,
            interactionSource = leadInteraction,
            modifier = Modifier.heightIn(min = 52.dp).graphicsLayer { scaleX = leadScale; scaleY = leadScale },
            shape = RoundedCornerShape(999.dp),
            color = EaglyricColors.InkCharcoal,
            border = BorderStroke(1.dp, EaglyricColors.InkCharcoal),
            shadowElevation = 5.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Outlined.PlayArrow, contentDescription = null, tint = EaglyricColors.SurfaceWhite, modifier = Modifier.size(20.dp))
                Text(text = "Lead", style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium), color = EaglyricColors.SurfaceWhite)
                Box(modifier = Modifier.clip(CircleShape).background(EaglyricColors.SurfaceWhite.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                    Text(text = "$lineupCount", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.SurfaceWhite)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Library tab (always the main content)
// ---------------------------------------------------------------------------

@Composable
private fun PagedGridLoadMoreEffect(
    gridState: LazyGridState,
    hasMore: Boolean,
    loadedCount: Int,
    onLoadMore: () -> Unit
) {
    val currentHasMore by rememberUpdatedState(hasMore)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState, loadedCount, hasMore) {
        if (!hasMore || loadedCount == 0) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= (totalItems - 12).coerceAtLeast(0)
        }.collect { nearEnd ->
            if (nearEnd && currentHasMore) currentOnLoadMore()
        }
    }
}

@Composable
private fun LibraryTabContent(
    uiState: HomeUiState,
    gridState: LazyGridState,
    useMultiColumnCards: Boolean,
    hasBottomDock: Boolean,
    onSearchChange: (String) -> Unit,
    onMoodFilterChange: (MoodFilter) -> Unit,
    onLanguageFilterChange: (LanguageFilter) -> Unit,
    onSelectPage: (Int) -> Unit,
    onSongClick: (String) -> Unit,
    onToggleLineup: (SongWithCustomization) -> Unit,
    onLeadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var searchExpanded by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotBlank()) }

    Column(modifier = modifier.fillMaxSize()) {

        // ── Song list (fills remaining space) ────────────────────────────────
        AnimatedContent(
            targetState = uiState.currentPage,
            transitionSpec = {
                val goingForward = targetState > initialState
                val enter = if (reducedMotion) {
                    fadeIn(tween(EaglyricMotion.SMALL_MS))
                } else if (goingForward) {
                    slideInHorizontally(
                        animationSpec = tween(EaglyricMotion.PAGE_ENTER_MS, easing = EaglyricMotion.GlideOutEasing),
                        initialOffsetX = { it / 3 }
                    ) + fadeIn(tween(200))
                } else {
                    slideInHorizontally(
                        animationSpec = tween(EaglyricMotion.PAGE_ENTER_MS, easing = EaglyricMotion.GlideOutEasing),
                        initialOffsetX = { -it / 3 }
                    ) + fadeIn(tween(200))
                }
                val exit = if (reducedMotion) {
                    fadeOut(tween(EaglyricMotion.MICRO_MS))
                } else if (goingForward) {
                    slideOutHorizontally(
                        animationSpec = tween(EaglyricMotion.PAGE_EXIT_MS, easing = EaglyricMotion.GlideOutEasing),
                        targetOffsetX = { -it / 3 }
                    ) + fadeOut(tween(180))
                } else {
                    slideOutHorizontally(
                        animationSpec = tween(EaglyricMotion.PAGE_EXIT_MS, easing = EaglyricMotion.GlideOutEasing),
                        targetOffsetX = { it / 3 }
                    ) + fadeOut(tween(180))
                }
                enter togetherWith exit
            },
            modifier = Modifier.weight(1f),
            label = "songPageSlide"
        ) { _ ->
            if (uiState.filteredSongs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HairlineCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                        Text(
                            text = if (uiState.totalSongCount == 0) "Your songbook is empty" else "No matching songs",
                            style = MaterialTheme.typography.titleMedium,
                            color = EaglyricColors.InkCharcoal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.totalSongCount == 0)
                                "Tap + in the header to paste your first worship song."
                            else
                                "Try another search letter or clear a filter below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = if (useMultiColumnCards) GridCells.Adaptive(minSize = 296.dp) else GridCells.Fixed(1),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(if (useMultiColumnCards) 12.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(if (useMultiColumnCards) 8.dp else 0.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 12.dp
                    )
                ) {
                    itemsIndexed(
                        items = uiState.filteredSongs,
                        key = { _, song -> song.id },
                        contentType = { _, _ -> "song_row" }
                    ) { index, song ->
                        SongLibraryListItem(
                            song = song,
                            standaloneCard = useMultiColumnCards,
                            isFirst = index == 0,
                            isLast = index == uiState.filteredSongs.lastIndex,
                            onClick = { onSongClick(song.id) },
                            onToggleLineup = { onToggleLineup(song) }
                        )
                    }
                }
            }
        }

        // ── Fixed bottom bar ──────────────────────────────────────────────────
        LibraryBottomBar(
            uiState = uiState,
            searchExpanded = searchExpanded,
            onToggleSearch = { searchExpanded = !searchExpanded },
            onSearchChange = onSearchChange,
            onMoodFilterChange = onMoodFilterChange,
            onLanguageFilterChange = onLanguageFilterChange,
            onSelectPage = onSelectPage,
            hasBottomDock = hasBottomDock,
            onLeadClick = onLeadClick
        )
    }
}

// ---------------------------------------------------------------------------
// Fixed bottom bar matching reference design
// ---------------------------------------------------------------------------

@Composable
private fun LibraryBottomBar(
    uiState: HomeUiState,
    searchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onMoodFilterChange: (MoodFilter) -> Unit,
    onLanguageFilterChange: (LanguageFilter) -> Unit,
    onSelectPage: (Int) -> Unit,
    hasBottomDock: Boolean,
    onLeadClick: () -> Unit
) {
    val safePage = uiState.currentPage.coerceAtLeast(1)
    val startIdx = if (uiState.filteredSongCount == 0) 0
                   else ((safePage - 1) * uiState.pageSize) + 1
    val endIdx = (startIdx + uiState.filteredSongs.size - 1)
                     .coerceAtLeast(startIdx)
                     .coerceAtMost(uiState.filteredSongCount)

    val lineupCount = uiState.activeLineup.size
    val isSearchActive = searchExpanded || uiState.searchQuery.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(EaglyricColors.SurfaceWhite)
    ) {
        HorizontalDivider(color = EaglyricColors.BorderHairline)

        // Expandable search + filter panel
        AnimatedVisibility(
            visible = searchExpanded,
            enter = expandVertically() + fadeIn(tween(EaglyricMotion.SMALL_MS)),
            exit = shrinkVertically() + fadeOut(tween(EaglyricMotion.MICRO_MS))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                // Search field
                var searchDraft by rememberSaveable { mutableStateOf(uiState.searchQuery) }
                LaunchedEffect(uiState.searchQuery) {
                    if (uiState.searchQuery != searchDraft) searchDraft = uiState.searchQuery
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EaglyricColors.SurfaceMuted)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null, tint = EaglyricColors.InkMuted, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchDraft.isEmpty()) {
                            Text("Search title, author, or lyrics", style = MaterialTheme.typography.bodySmall, color = EaglyricColors.InkMuted)
                        }
                        BasicTextField(
                            value = searchDraft,
                            onValueChange = { v -> searchDraft = v; onSearchChange(v) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = EaglyricColors.InkCharcoal),
                            cursorBrush = SolidColor(EaglyricColors.InkCharcoal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AnimatedVisibility(visible = searchDraft.isNotEmpty(), enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                        IconButton(onClick = { searchDraft = ""; onSearchChange("") }, modifier = Modifier.size(28.dp)) {
                            Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear", tint = EaglyricColors.InkMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                // Filter chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoodFilter.entries.forEach { f ->
                        EditorialFilterChip(label = f.displayName, selected = uiState.moodFilter == f, onClick = { onMoodFilterChange(f) })
                    }
                    Box(modifier = Modifier.width(1.dp).height(14.dp).background(EaglyricColors.BorderStrong))
                    LanguageFilter.entries.forEach { f ->
                        EditorialFilterChip(label = f.displayName, selected = uiState.languageFilter == f, onClick = { onLanguageFilterChange(f) })
                    }
                }
            }
        }

        HorizontalDivider(color = EaglyricColors.BorderHairline)

        // Single action row: [Search]  < 5/6 >  [Lead]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search pill
            Surface(
                onClick = onToggleSearch,
                shape = RoundedCornerShape(999.dp),
                color = if (isSearchActive) EaglyricColors.InkCharcoal else EaglyricColors.SurfaceMuted,
                modifier = Modifier.height(42.dp).weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = if (isSearchActive) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (isSearchActive) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal
                    )
                }
            }

            // Pagination pill — same visual weight as the other two pills
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = EaglyricColors.SurfaceMuted,
                modifier = Modifier.height(42.dp).weight(1f)
            ) {
                if (uiState.totalPages > 1) {
                    val safeTotalPages = uiState.totalPages.coerceAtLeast(1)
                    val safePage = uiState.currentPage.coerceIn(1, safeTotalPages)
                    val hasPrev = safePage > 1
                    val hasNext = safePage < safeTotalPages
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(enabled = hasPrev, role = Role.Button, onClick = { if (hasPrev) onSelectPage(safePage - 1) })
                                .semantics { contentDescription = "Previous page" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = if (hasPrev) EaglyricColors.InkCharcoal else EaglyricColors.InkMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedContent(
                            targetState = "$safePage / $safeTotalPages",
                            transitionSpec = {
                                val fwd = (targetState.substringBefore('/').trim().toIntOrNull() ?: 0) >
                                    (initialState.substringBefore('/').trim().toIntOrNull() ?: 0)
                                if (fwd) (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                                else (slideInVertically { -it / 2 } + fadeIn()) togetherWith (slideOutVertically { it / 2 } + fadeOut())
                            },
                            label = "pageCounter"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = EaglyricColors.InkCharcoal,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .semantics {
                                        contentDescription = "Page $safePage of $safeTotalPages"
                                        liveRegion = LiveRegionMode.Polite
                                    }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(enabled = hasNext, role = Role.Button, onClick = { if (hasNext) onSelectPage(safePage + 1) })
                                .semantics { contentDescription = "Next page" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = if (hasNext) EaglyricColors.InkCharcoal else EaglyricColors.InkMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    // No pages — show song count centered
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (uiState.filteredSongCount == 0) "No songs"
                                   else "${uiState.filteredSongCount} songs",
                            style = MaterialTheme.typography.labelLarge,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }
            }

            // Lead pill — always visible; grayed when no lineup
            Surface(
                onClick = { if (lineupCount > 0) onLeadClick() },
                shape = RoundedCornerShape(999.dp),
                color = if (lineupCount > 0) EaglyricColors.InkCharcoal else EaglyricColors.SurfaceMuted,
                modifier = Modifier.height(42.dp).weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Lead lineup",
                        tint = if (lineupCount > 0) EaglyricColors.SurfaceWhite else EaglyricColors.InkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (lineupCount > 0) "Lead ($lineupCount)" else "Lead",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = if (lineupCount > 0) EaglyricColors.SurfaceWhite else EaglyricColors.InkMuted
                    )
                }
            }
        }
    }
}
// Update banner
// ---------------------------------------------------------------------------

@Composable
private fun UpdateBanner(
    info: UpdateChecker.VersionInfo,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = EaglyricColors.SurfaceWhite,
        border = BorderStroke(1.dp, EaglyricColors.BorderStrong),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EaglyricColors.SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdateAlt,
                    contentDescription = null,
                    tint = EaglyricColors.InkCharcoal,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Update available · v${info.versionName}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = EaglyricColors.InkCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (info.changelog.isNotBlank()) {
                    Text(
                        text = info.changelog,
                        style = MaterialTheme.typography.labelSmall,
                        color = EaglyricColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(onClick = onUpdateClick) {
                Text(
                    text = "Update",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = EaglyricColors.InkCharcoal
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss update",
                    tint = EaglyricColors.InkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// History tab (shown inside Settings sheet)
// ---------------------------------------------------------------------------

@Composable
private fun HistoryTabContent(
    historySongs: List<SongWithCustomization>,
    historySongCount: Int,
    historyTotalLeads: Int,
    hasMoreHistory: Boolean,
    gridState: LazyGridState,
    useMultiColumnCards: Boolean,
    hasBottomDock: Boolean,
    onLoadMoreHistory: () -> Unit,
    onSongClick: (String) -> Unit,
    onToggleLineup: (SongWithCustomization) -> Unit
) {
    if (historySongs.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            HairlineCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(EaglyricColors.SurfaceMuted), contentAlignment = Alignment.Center) {
                        Icon(imageVector = Icons.Outlined.History, contentDescription = null, tint = EaglyricColors.InkMuted, modifier = Modifier.size(20.dp))
                    }
                    Text(text = "No worship history yet", style = MaterialTheme.typography.titleMedium, color = EaglyricColors.InkCharcoal, modifier = Modifier.semantics { heading() })
                    Text(text = "Finish leading a lineup and every song you led will appear here.", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted, textAlign = TextAlign.Center)
                }
            }
        }
        return
    }

    PagedGridLoadMoreEffect(gridState = gridState, hasMore = hasMoreHistory, loadedCount = historySongs.size, onLoadMore = onLoadMoreHistory)

    LazyVerticalGrid(
        columns = if (useMultiColumnCards) GridCells.Adaptive(minSize = 296.dp) else GridCells.Fixed(1),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(if (useMultiColumnCards) 12.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(if (useMultiColumnCards) 8.dp else 0.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (hasBottomDock) 80.dp else 16.dp)
    ) {
        item(key = "history_summary", contentType = "history_header", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Recently led", style = MaterialTheme.typography.titleMedium, color = EaglyricColors.InkCharcoal, modifier = Modifier.semantics { heading() })
                Text(
                    text = "$historySongCount ${if (historySongCount == 1) "song" else "songs"} · $historyTotalLeads total leads",
                    style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted
                )
            }
        }
        itemsIndexed(items = historySongs, key = { _, song -> "history_${song.id}" }, contentType = { _, _ -> "history_song_row" }) { index, song ->
            HistorySongListItem(
                song = song, standaloneCard = useMultiColumnCards,
                isFirst = index == 0, isLast = index == historySongs.lastIndex,
                onClick = { onSongClick(song.id) }, onToggleLineup = { onToggleLineup(song) }
            )
        }
        if (hasMoreHistory) {
            item(key = "history_load_more", contentType = "load_more_footer", span = { GridItemSpan(maxLineSpan) }) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                    Surface(onClick = onLoadMoreHistory, shape = RoundedCornerShape(999.dp), color = EaglyricColors.SurfaceWhite, border = BorderStroke(1.dp, EaglyricColors.BorderStrong)) {
                        Text(text = "Showing ${historySongs.size} of $historySongCount · Load more", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.InkSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Song row cards
// ---------------------------------------------------------------------------

@Composable
private fun HistorySongListItem(
    song: SongWithCustomization, standaloneCard: Boolean, isFirst: Boolean, isLast: Boolean,
    onClick: () -> Unit, onToggleLineup: () -> Unit, modifier: Modifier = Modifier
) {
    val historySubtitle = remember(song.author, song.lastLinedUpAt, song.customKey) {
        buildList {
            if (song.author.isNotBlank()) add(song.author)
            val ledAt = song.lastLinedUpAt
            if (ledAt != null && ledAt > 0L) add("Led ${formatRelativeDate(ledAt)}")
            if (!song.customKey.isNullOrBlank()) add("Key ${song.customKey}")
        }.joinToString(" · ")
    }
    SongRowCard(song = song, subtitle = historySubtitle, showCategoryDot = false, standaloneCard = standaloneCard, isFirst = isFirst, isLast = isLast, onClick = onClick, onToggleLineup = onToggleLineup, modifier = modifier)
}

@Composable
private fun SongLibraryListItem(
    song: SongWithCustomization, standaloneCard: Boolean, isFirst: Boolean, isLast: Boolean,
    onClick: () -> Unit, onToggleLineup: () -> Unit, modifier: Modifier = Modifier
) {
    val detailText = remember(song.author, song.mood, song.language, song.customKey, song.lastLinedUpAt) {
        buildList {
            if (song.author.isNotBlank()) add(song.author)
            add(song.mood.displayName)
            add(song.language.displayName)
            if (!song.customKey.isNullOrBlank()) add("Key ${song.customKey}")
            if (song.lastLinedUpAt != null) add("Led ${formatRelativeDate(song.lastLinedUpAt)}")
        }.joinToString(" · ")
    }
    SongRowCard(song = song, subtitle = detailText, showCategoryDot = true, standaloneCard = standaloneCard, isFirst = isFirst, isLast = isLast, onClick = onClick, onToggleLineup = onToggleLineup, modifier = modifier)
}

@Composable
private fun SongRowCard(
    song: SongWithCustomization, subtitle: String, showCategoryDot: Boolean,
    standaloneCard: Boolean, isFirst: Boolean, isLast: Boolean,
    onClick: () -> Unit, onToggleLineup: () -> Unit, modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val rowInteraction = remember { MutableInteractionSource() }
    val isPressed by rowInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.988f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "songRowPressScale"
    )
    val shape = when {
        standaloneCard || (isFirst && isLast) -> RoundedCornerShape(12.dp)
        isFirst -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        isLast -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
        else -> RoundedCornerShape(0.dp)
    }
    val moodDotColor = if (song.mood == SongMood.JOYFUL) EaglyricColors.JoyfulInk else EaglyricColors.SolemnInk
    val buttonBg by animateColorAsState(targetValue = if (song.isInActiveLineup) EaglyricColors.ReadyBg else EaglyricColors.SurfaceMuted, animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing), label = "queueBg")
    val buttonBorder by animateColorAsState(targetValue = if (song.isInActiveLineup) EaglyricColors.ReadyBorder else EaglyricColors.BorderHairline, animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing), label = "queueBorder")
    val buttonInk by animateColorAsState(targetValue = if (song.isInActiveLineup) EaglyricColors.ReadyInk else EaglyricColors.InkSecondary, animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing), label = "queueInk")

    Column(
        modifier = modifier.fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(shape).background(EaglyricColors.SurfaceWhite)
            .let { if (standaloneCard || (isFirst && isLast)) it.border(1.dp, EaglyricColors.BorderHairline, shape) else it }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(interactionSource = rowInteraction, indication = androidx.compose.foundation.LocalIndication.current, role = Role.Button, onClick = onClick)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showCategoryDot) Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(moodDotColor))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = song.title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp), color = EaglyricColors.InkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(onClick = onToggleLineup, shape = CircleShape, color = buttonBg, border = BorderStroke(1.dp, buttonBorder), modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = song.isInActiveLineup,
                        transitionSpec = {
                            (scaleIn(animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing), initialScale = 0.8f) + fadeIn(tween(EaglyricMotion.MICRO_MS))) togetherWith
                                (scaleOut(tween(120), targetScale = 0.8f) + fadeOut(tween(120)))
                        },
                        label = "queueCheckTransition"
                    ) { isQueued ->
                        Icon(
                            imageVector = if (isQueued) Icons.Outlined.Check else Icons.Outlined.Add,
                            contentDescription = if (isQueued) "Remove ${song.title} from lineup" else "Add ${song.title} to lineup",
                            tint = buttonInk, modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        if (!standaloneCard && !isLast) {
            HorizontalDivider(color = EaglyricColors.BorderHairline, modifier = Modifier.padding(start = if (showCategoryDot) 36.dp else 16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

private fun formatRelativeDate(timestampMillis: Long): String {
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
    val dayDiff = if (sameYear) nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR) else -1
    return when (dayDiff) {
        0 -> "today"
        1 -> "yesterday"
        else -> SimpleDateFormat(if (sameYear) "MMM d" else "MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
    }
}

@Composable
private fun CollapsibleActiveLineupCard(
    lineup: List<SongWithCustomization>, isExpanded: Boolean,
    onToggleExpand: () -> Unit, onRemoveSong: (String) -> Unit, onSongClick: (String) -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing),
        label = "chevronRotation"
    )
    val shape = RoundedCornerShape(12.dp)
    Column(modifier = Modifier.fillMaxWidth().clip(shape).background(EaglyricColors.SurfaceWhite).border(1.dp, EaglyricColors.BorderStrong, shape)) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .semantics { stateDescription = if (isExpanded) "Expanded" else "Collapsed" }
                .clickable(role = Role.Button, onClick = onToggleExpand)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(EaglyricColors.SurfaceMuted), contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Outlined.KeyboardArrowDown, contentDescription = if (isExpanded) "Collapse lineup" else "Expand lineup", tint = EaglyricColors.InkSecondary, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevronRotation })
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Today's Lineup", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal)
                        Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(EaglyricColors.ReadyBg).border(1.dp, EaglyricColors.ReadyBorder, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = lineup.size,
                                transitionSpec = {
                                    if (targetState > initialState) (slideInVertically { h -> h } + fadeIn()) togetherWith (slideOutVertically { h -> -h } + fadeOut())
                                    else (slideInVertically { h -> -h } + fadeIn()) togetherWith (slideOutVertically { h -> h } + fadeOut())
                                },
                                label = "lineupCount"
                            ) { count -> Text(text = "$count", style = MaterialTheme.typography.labelMedium, color = EaglyricColors.ReadyInk) }
                        }
                    }
                    val previewTitles = remember(lineup) { lineup.joinToString(", ") { it.title } }
                    Text(text = previewTitles, style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(EaglyricMotion.SMALL_MS)),
            exit = shrinkVertically(animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeOut(tween(EaglyricMotion.MICRO_MS))
        ) {
            Column {
                HorizontalDivider(color = EaglyricColors.BorderHairline)
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 192.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    lineup.forEach { song -> LineupSongRow(song = song, onClick = { onSongClick(song.id) }, onRemove = { onRemoveSong(song.id) }) }
                }
            }
        }
    }
}

@Composable
private fun LineupSongRow(song: SongWithCustomization, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = song.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = EaglyricColors.InkCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!song.customKey.isNullOrBlank()) KeycapBadge(keyText = song.customKey)
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(imageVector = Icons.Outlined.Close, contentDescription = "Remove ${song.title} from lineup", tint = EaglyricColors.InkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FilterAndSearchSection(
    searchQuery: String, moodFilter: MoodFilter, languageFilter: LanguageFilter,
    onSearchChange: (String) -> Unit, onMoodFilterChange: (MoodFilter) -> Unit, onLanguageFilterChange: (LanguageFilter) -> Unit
) {
    var searchDraft by rememberSaveable { mutableStateOf(searchQuery) }
    LaunchedEffect(searchQuery) { if (searchQuery != searchDraft) searchDraft = searchQuery }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).background(EaglyricColors.SurfaceWhite).border(1.dp, EaglyricColors.BorderHairline, RoundedCornerShape(8.dp)).padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Outlined.Search, contentDescription = null, tint = EaglyricColors.InkMuted, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f).padding(vertical = 6.dp), contentAlignment = Alignment.CenterStart) {
                if (searchDraft.isEmpty()) Text(text = "Search title, author, or lyrics", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted)
                BasicTextField(
                    value = searchDraft,
                    onValueChange = { updated -> searchDraft = updated; onSearchChange(updated) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = EaglyricColors.InkCharcoal),
                    cursorBrush = SolidColor(EaglyricColors.InkCharcoal),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search title, author, or lyrics" }
                )
            }
            AnimatedVisibility(visible = searchDraft.isNotEmpty(), enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                IconButton(onClick = { searchDraft = ""; onSearchChange("") }, modifier = Modifier.size(36.dp)) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search", tint = EaglyricColors.InkMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MoodFilter.entries.forEach { filter -> EditorialFilterChip(label = filter.displayName, selected = moodFilter == filter, onClick = { onMoodFilterChange(filter) }) }
            Box(modifier = Modifier.width(1.dp).height(16.dp).background(EaglyricColors.BorderStrong))
            LanguageFilter.entries.forEach { filter -> EditorialFilterChip(label = filter.displayName, selected = languageFilter == filter, onClick = { onLanguageFilterChange(filter) }) }
        }
    }
}

@Composable
private fun LaunchLineupSheetContent(preferredMode: LiveMode, songCount: Int, onSelectMode: (LiveMode) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Ready to lead", style = MaterialTheme.typography.headlineMedium, color = EaglyricColors.InkCharcoal, modifier = Modifier.semantics { heading() })
        Text(text = "Pick how you want to view your $songCount ${if (songCount == 1) "song" else "songs"}. You can switch anytime on stage.", style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkMuted)
        Spacer(modifier = Modifier.height(4.dp))
        PrimaryInkButton(text = if (preferredMode == LiveMode.SLIDE_DECK) "Slide Deck · One section at a time" else "Slide Deck", onClick = { onSelectMode(LiveMode.SLIDE_DECK) }, modifier = Modifier.fillMaxWidth())
        SecondaryHairlineButton(text = if (preferredMode == LiveMode.WHOLE_LYRICS) "Whole Lyrics · Full scrollable page" else "Whole Lyrics", onClick = { onSelectMode(LiveMode.WHOLE_LYRICS) }, modifier = Modifier.fillMaxWidth())
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuperadminPanelContent(
    onBack: () -> Unit
) {
    var adminAccounts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var auditLogs by remember { mutableStateOf<List<com.hannah.eaglyric.data.remote.FirestoreSyncDataSource.AuditLogEntry>>(emptyList()) }
    var contributeCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var newAccountEmail by rememberSaveable { mutableStateOf("") }
    var newAccountPassword by rememberSaveable { mutableStateOf("") }
    var statusMessage by rememberSaveable { mutableStateOf("") }

    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as com.hannah.eaglyric.EaglyricApplication
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isLoading = true
        adminAccounts = app.container.repository.fetchAdminAccounts()
        auditLogs = app.container.repository.fetchAuditLogs()
        contributeCounts = app.container.repository.fetchContributeCounts()
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Back to settings",
                    tint = EaglyricColors.InkCharcoal
                )
            }
            Text(
                text = "Superadmin Panel",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = EaglyricColors.InkCharcoal,
                modifier = Modifier.semantics { heading() }
            )
        }
        HorizontalDivider(color = EaglyricColors.BorderHairline)

        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Manage Accounts
            item {
                Text(
                    text = "Manage Accounts",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = EaglyricColors.InkCharcoal
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newAccountEmail,
                        onValueChange = { newAccountEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EaglyricColors.SurfaceWhite,
                            unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                            focusedBorderColor = EaglyricColors.InkCharcoal,
                            unfocusedBorderColor = EaglyricColors.BorderHairline,
                            focusedTextColor = EaglyricColors.InkCharcoal,
                            unfocusedTextColor = EaglyricColors.InkCharcoal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newAccountPassword,
                        onValueChange = { newAccountPassword = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EaglyricColors.SurfaceWhite,
                            unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                            focusedBorderColor = EaglyricColors.InkCharcoal,
                            unfocusedBorderColor = EaglyricColors.BorderHairline,
                            focusedTextColor = EaglyricColors.InkCharcoal,
                            unfocusedTextColor = EaglyricColors.InkCharcoal
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryHairlineButton(
                            text = "Create Account",
                            enabled = newAccountEmail.isNotBlank() && newAccountPassword.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val result = app.container.repository.createUserAccount(newAccountEmail.trim(), newAccountPassword)
                                    if (result.isSuccess) {
                                        statusMessage = "Account created: ${result.getOrNull()}"
                                        newAccountEmail = ""
                                        newAccountPassword = ""
                                        adminAccounts = app.container.repository.fetchAdminAccounts()
                                    } else {
                                        statusMessage = result.exceptionOrNull()?.message ?: "Failed"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryInkButton(
                            text = "Grant Admin",
                            enabled = newAccountEmail.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val result = app.container.repository.grantAdminRole("", newAccountEmail.trim())
                                    statusMessage = if (result.isSuccess) "Role granted" else result.exceptionOrNull()?.message ?: "Failed"
                                    if (result.isSuccess) adminAccounts = app.container.repository.fetchAdminAccounts()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (statusMessage.isNotBlank()) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Text(
                        text = "Loading...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EaglyricColors.InkMuted
                    )
                }
            } else {
                items(adminAccounts.size) { idx ->
                    val account = adminAccounts[idx]
                    val uid = account["uid"] as? String ?: ""
                    val email = account["email"] as? String ?: uid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = email.ifBlank { uid }, style = MaterialTheme.typography.bodyMedium, color = EaglyricColors.InkCharcoal)
                            if (uid.isNotBlank()) {
                                Text(text = uid.take(16) + "...", style = MaterialTheme.typography.labelSmall, color = EaglyricColors.InkMuted)
                            }
                        }
                        SecondaryHairlineButton(
                            text = "Revoke",
                            contentColor = EaglyricColors.DangerInk,
                            onClick = {
                                scope.launch {
                                    val result = app.container.repository.revokeAdminRole(uid)
                                    statusMessage = if (result.isSuccess) "Role revoked" else result.exceptionOrNull()?.message ?: "Failed"
                                    if (result.isSuccess) adminAccounts = app.container.repository.fetchAdminAccounts()
                                }
                            }
                        )
                    }
                }

                // Audit Logs
                item {
                    HorizontalDivider(color = EaglyricColors.BorderHairline)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Audit Logs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EaglyricColors.InkCharcoal
                    )
                }

                items(auditLogs.size) { idx ->
                    val log = auditLogs[idx]
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${log.action}: ${log.songTitle}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = EaglyricColors.InkCharcoal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "by ${log.performedByEmail} · ${
                                java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.getDefault())
                                    .format(log.timestamp.toDate())
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }

                // Contribute Counts
                item {
                    HorizontalDivider(color = EaglyricColors.BorderHairline)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Contributions by Account",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EaglyricColors.InkCharcoal
                    )
                }

                val sortedCounts = contributeCounts.entries.sortedByDescending { it.value }
                items(sortedCounts.size) { idx ->
                    val entry = sortedCounts[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = entry.key.take(24),
                            style = MaterialTheme.typography.bodySmall,
                            color = EaglyricColors.InkCharcoal,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${entry.value} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = EaglyricColors.InkMuted
                        )
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun HomeScreenPreview() {
    val sample1 = SongWithCustomization(id = "1", title = "Salamat Panginoon", masterSlides = listOf(LyricSlide("s1", "Verse 1", "Ikaw ay mabuti bawat sandali")), resolvedSlides = listOf(ResolvedSlide("s1", "s1", "Verse 1", "Ikaw ay mabuti bawat sandali")), isUsingCustomOrder = false, language = SongLanguage.TAGALOG, mood = SongMood.JOYFUL, creatorUid = "u1", updatedAt = 0L, syncStatus = SyncStatus.SYNCED, customKey = "G", customSlideEntries = null, lastLinedUpAt = 1_764_000_000_000L, linedUpCount = 6, isInActiveLineup = true, addedToLineupAt = 1L)
    val sample2 = sample1.copy(id = "2", title = "Tapat Kailanman", mood = SongMood.SOLEMN, language = SongLanguage.TAGALOG, customKey = "Eb", linedUpCount = 0, lastLinedUpAt = null, isInActiveLineup = false)
    val sample3 = sample1.copy(id = "3", title = "Goodness of God", mood = SongMood.SOLEMN, language = SongLanguage.ENGLISH, customKey = "A", linedUpCount = 3, isInActiveLineup = true)
    EaglyricTheme {
        HomeScreen(
            uiState = HomeUiState(activeLineup = listOf(sample1, sample3), filteredSongs = listOf(sample1, sample2, sample3), historySongs = listOf(sample1, sample3), totalSongCount = 3, showUndoBanner = false),
            onSearchChange = {}, onMoodFilterChange = {}, onLanguageFilterChange = {}, onSongClick = {}, onToggleLineup = {}, onRemoveFromLineup = {}, onAddSongClick = {}, onStartLineup = {}, onSyncClick = {}, onToggleTheme = {}, onUndoCompletion = {}, onDismissUndo = {}
        )
    }
}
