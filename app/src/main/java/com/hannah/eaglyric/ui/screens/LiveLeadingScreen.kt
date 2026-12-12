package com.hannah.eaglyric.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.hannah.eaglyric.data.parser.LyricParser
import com.hannah.eaglyric.model.LiveMode
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.ResolvedSlide
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.ui.components.KeycapBadge
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.EaglyricTheme
import com.hannah.eaglyric.ui.theme.FormFactorPreviews
import com.hannah.eaglyric.ui.theme.rememberReducedMotion
import kotlin.math.absoluteValue
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun LiveLeadingScreen(
    lineup: List<SongWithCustomization>,
    liveMode: LiveMode,
    fontSizeSp: Float,
    startInFullScreen: Boolean = false,
    isSingleSongPreview: Boolean = false,
    onModeChange: (LiveMode) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onBack: () -> Unit,
    onCompleteLineup: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context.findActivity()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val reducedMotion = rememberReducedMotion()

    // Persist fullscreen & active song across portrait <-> landscape orientation switches
    var isFullScreen by rememberSaveable { mutableStateOf(startInFullScreen) }

    // System back exits full screen first if active (or returns directly to Song Detail in single-song preview)
    BackHandler(enabled = isFullScreen) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (isSingleSongPreview) {
            onBack()
        } else {
            isFullScreen = false
        }
    }

    // WakeLock safety + System Bars & Orientation restoration on genuine screen exit
    DisposableEffect(activity, view) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity?.isChangingConfigurations != true) {
                if (window != null) {
                    WindowCompat.getInsetsController(window, view)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Toggle immersive system bars when Full Screen mode is active
    LaunchedEffect(isFullScreen, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isFullScreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    if (lineup.isEmpty()) {
        EaglyricTheme(stageDark = true) {
            Scaffold(containerColor = EaglyricColors.StageCanvas) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No songs in your lineup yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = EaglyricColors.StageInkPrimary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        onClick = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onBack()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = EaglyricColors.StageInkPrimary,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Back to Songbook",
                                style = MaterialTheme.typography.labelLarge,
                                color = EaglyricColors.StageCanvas
                            )
                        }
                    }
                }
            }
        }
        return
    }

    var currentSongIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeSongIndex = currentSongIndex.coerceIn(0, lineup.lastIndex)
    val currentSong = lineup[safeSongIndex]
    val slides = currentSong.resolvedSlides
    val jumpSections = remember(currentSong.id, slides) {
        LyricParser.extractUniqueJumpSections(slides)
    }

    val animatedFontSize by animateFloatAsState(
        targetValue = fontSizeSp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liveFontSize"
    )

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { slides.size.coerceAtLeast(1) }
    )
    val wholeListState = rememberLazyListState()
    var activeWholeSectionIndex by rememberSaveable(currentSong.id) { mutableIntStateOf(0) }
    var lastLoadedSongId by rememberSaveable { mutableStateOf(currentSong.id) }
    val stageFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            stageFocusRequester.requestFocus()
        } catch (_: IllegalStateException) {
            // Ignore if focus target is not yet attached
        }
    }

    // Only reset slide/scroll position when switching to a DIFFERENT song (never on screen rotation)
    LaunchedEffect(currentSong.id) {
        if (lastLoadedSongId != currentSong.id) {
            lastLoadedSongId = currentSong.id
            pagerState.scrollToPage(0)
            wholeListState.scrollToItem(0)
            activeWholeSectionIndex = 0
        }
    }

    val activeSlideIndex = if (liveMode == LiveMode.SLIDE_DECK) {
        pagerState.currentPage
    } else {
        activeWholeSectionIndex
    }
    val activeLabel = slides.getOrNull(activeSlideIndex)?.label.orEmpty()

    EaglyricTheme(stageDark = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EaglyricColors.StageCanvas)
                .focusRequester(stageFocusRequester)
                .focusable()
                // Keyboard & Bluetooth foot-pedal shortcuts for desktop / tablet / accessible stage control
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.Escape -> {
                            if (isFullScreen) {
                                isFullScreen = false
                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                true
                            } else {
                                false
                            }
                        }

                        Key.DirectionRight, Key.PageDown, Key.Spacebar -> {
                            if (liveMode == LiveMode.SLIDE_DECK && pagerState.currentPage < slides.lastIndex) {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage + 1,
                                        animationSpec = tween(260, easing = EaglyricMotion.GlideOutEasing)
                                    )
                                }
                                true
                            } else if (safeSongIndex < lineup.lastIndex) {
                                currentSongIndex = safeSongIndex + 1
                                true
                            } else {
                                false
                            }
                        }

                        Key.DirectionLeft, Key.PageUp -> {
                            if (liveMode == LiveMode.SLIDE_DECK && pagerState.currentPage > 0) {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage - 1,
                                        animationSpec = tween(260, easing = EaglyricMotion.GlideOutEasing)
                                    )
                                }
                                true
                            } else if (safeSongIndex > 0) {
                                currentSongIndex = safeSongIndex - 1
                                true
                            } else {
                                false
                            }
                        }

                        else -> false
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Collapsible Top Stage Chrome (hides smoothly in Full Screen mode; compact in Landscape)
                AnimatedVisibility(
                    visible = !isFullScreen,
                    enter = slideInVertically(
                        animationSpec = tween(280, easing = EaglyricMotion.GlideOutEasing)
                    ) { -it } + fadeIn(tween(EaglyricMotion.SMALL_MS)),
                    exit = slideOutVertically(
                        animationSpec = tween(220, easing = EaglyricMotion.GlideOutEasing)
                    ) { -it } + fadeOut(tween(EaglyricMotion.MICRO_MS))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EaglyricColors.StageSurface)
                            .statusBarsPadding()
                            .displayCutoutPadding()
                    ) {
                        // Row 1: Back | Song Title (+ optional Song X of Y / Author) | Key | Font A-/A+ | Fullscreen
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 8.dp,
                                    end = 8.dp,
                                    top = if (isLandscape) 4.dp else 6.dp,
                                    bottom = 4.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        activity?.requestedOrientation =
                                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                        onBack()
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Leave live mode",
                                        tint = EaglyricColors.StageInkPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                AnimatedContent(
                                    targetState = safeSongIndex,
                                    transitionSpec = {
                                        val forward = targetState >= initialState
                                        if (forward) {
                                            EaglyricMotion.forwardEnter(reducedMotion) togetherWith
                                                EaglyricMotion.forwardExit(reducedMotion)
                                        } else {
                                            EaglyricMotion.backwardEnter(reducedMotion) togetherWith
                                                EaglyricMotion.backwardExit(reducedMotion)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = "songHeaderTransition"
                                ) { songIdx ->
                                    val song = lineup[songIdx.coerceIn(0, lineup.lastIndex)]
                                    val metaLine = buildList {
                                        if (!isSingleSongPreview && lineup.size > 1) {
                                            add("Song ${songIdx + 1} of ${lineup.size}")
                                        }
                                        if (song.author.isNotBlank()) {
                                            add(song.author)
                                        }
                                    }.joinToString(" · ")

                                    Column {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = EaglyricColors.StageInkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        if (metaLine.isNotEmpty() && !isLandscape) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EaglyricColors.StageInkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!currentSong.customKey.isNullOrBlank()) {
                                    KeycapBadge(
                                        keyText = "Key ${currentSong.customKey}",
                                        darkMode = true
                                    )
                                }

                                // Accessible A- / A+ font control
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EaglyricColors.StageCanvas)
                                        .border(1.dp, EaglyricColors.StageBorder, RoundedCornerShape(8.dp)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .widthIn(min = 36.dp)
                                            .heightIn(min = 34.dp)
                                            .semantics {
                                                contentDescription = "Decrease lyric font size"
                                            }
                                            .clickable(role = Role.Button) { onAdjustFontSize(-2f) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "A-",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = EaglyricColors.StageInkPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(14.dp)
                                            .background(EaglyricColors.StageBorder)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .widthIn(min = 36.dp)
                                            .heightIn(min = 34.dp)
                                            .semantics {
                                                contentDescription = "Increase lyric font size"
                                            }
                                            .clickable(role = Role.Button) { onAdjustFontSize(2f) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "A+",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = EaglyricColors.StageInkPrimary
                                        )
                                    }
                                }

                                // Full Screen button
                                IconButton(
                                    onClick = { isFullScreen = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fullscreen,
                                        contentDescription = "Enter full screen",
                                        tint = EaglyricColors.StageInkPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Row 2: Compact Mode Switcher (Slides | Whole) + Spontaneous Section Jump Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 2.dp,
                                    bottom = if (isLandscape) 6.dp else 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EaglyricColors.StageCanvas)
                                    .border(1.dp, EaglyricColors.StageBorder, RoundedCornerShape(8.dp))
                                    .padding(2.dp)
                            ) {
                                LiveMode.entries.forEach { mode ->
                                    val isSelected = liveMode == mode
                                    val tabBg by animateColorAsState(
                                        targetValue = if (isSelected) EaglyricColors.StageInkPrimary else EaglyricColors.StageCanvas,
                                        animationSpec = tween(EaglyricMotion.SMALL_MS),
                                        label = "modeTabBg"
                                    )
                                    val tabFg by animateColorAsState(
                                        targetValue = if (isSelected) EaglyricColors.StageCanvas else EaglyricColors.StageInkMuted,
                                        animationSpec = tween(EaglyricMotion.SMALL_MS),
                                        label = "modeTabFg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 30.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tabBg)
                                            .semantics {
                                                role = Role.Tab
                                                selected = isSelected
                                            }
                                            .clickable { onModeChange(mode) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (mode == LiveMode.SLIDE_DECK) "Slides" else "Whole",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = tabFg
                                        )
                                    }
                                }
                            }

                            if (jumpSections.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(EaglyricColors.StageBorder)
                                )

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    jumpSections.forEach { jump ->
                                        val isActive = activeLabel.equals(jump.label, ignoreCase = true)
                                        val chipBg by animateColorAsState(
                                            targetValue = if (isActive) {
                                                EaglyricColors.StageInkPrimary
                                            } else {
                                                EaglyricColors.StageSurfaceElevated
                                            },
                                            animationSpec = tween(EaglyricMotion.SMALL_MS),
                                            label = "jumpChipBg"
                                        )
                                        val chipFg by animateColorAsState(
                                            targetValue = if (isActive) {
                                                EaglyricColors.StageCanvas
                                            } else {
                                                EaglyricColors.StageInkPrimary
                                            },
                                            animationSpec = tween(EaglyricMotion.SMALL_MS),
                                            label = "jumpChipFg"
                                        )
                                        Surface(
                                            onClick = {
                                                scope.launch {
                                                    if (liveMode == LiveMode.SLIDE_DECK) {
                                                        pagerState.animateScrollToPage(
                                                            page = jump.firstSlideIndex,
                                                            animationSpec = tween(280, easing = EaglyricMotion.GlideOutEasing)
                                                        )
                                                    } else {
                                                        activeWholeSectionIndex = jump.firstSlideIndex
                                                        wholeListState.animateScrollToItem(jump.firstSlideIndex)
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = chipBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isActive) EaglyricColors.StageInkPrimary else EaglyricColors.StageBorder
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 32.dp)
                                                .semantics {
                                                    role = Role.Tab
                                                    selected = isActive
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(
                                                    horizontal = 10.dp,
                                                    vertical = 5.dp
                                                )
                                            ) {
                                                Text(
                                                    text = jump.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontSize = 12.sp
                                                    ),
                                                    color = chipFg
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = EaglyricColors.StageBorder)
                    }
                }

                // Main Responsive Lyric Stage Canvas (Portrait, Landscape, Foldable & Tablet adaptive)
                AnimatedContent(
                    targetState = liveMode to safeSongIndex,
                    transitionSpec = {
                        val sameMode = initialState.first == targetState.first
                        if (sameMode) {
                            val forward = targetState.second >= initialState.second
                            if (forward) {
                                EaglyricMotion.forwardEnter(reducedMotion) togetherWith
                                    EaglyricMotion.forwardExit(reducedMotion)
                            } else {
                                EaglyricMotion.backwardEnter(reducedMotion) togetherWith
                                    EaglyricMotion.backwardExit(reducedMotion)
                            }
                        } else {
                            fadeIn(tween(EaglyricMotion.SMALL_MS)) togetherWith
                                fadeOut(tween(EaglyricMotion.MICRO_MS))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .displayCutoutPadding(),
                    label = "stageBodyTransition"
                ) { stageState ->
                    val mode = stageState.first
                    val songIdx = stageState.second
                    val activeSong = lineup[songIdx.coerceIn(0, lineup.lastIndex)]
                    val songSlides = activeSong.resolvedSlides

                    if (mode == LiveMode.SLIDE_DECK) {
                        if (songSlides.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No slides in this song",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = EaglyricColors.StageInkMuted
                                )
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val slide = songSlides.getOrNull(page) ?: return@HorizontalPager
                                val stageFontSize = if (isLandscape) {
                                    (animatedFontSize + 2f).coerceIn(20f, 38f)
                                } else {
                                    (animatedFontSize + 4f).coerceIn(22f, 42f)
                                }
                                val lineHeightMultiplier = if (isLandscape) 1.36f else 1.42f
                                val pageOffset = (
                                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    ).absoluteValue.coerceIn(0f, 1f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (!reducedMotion) {
                                                alpha = 1f - (pageOffset * 0.45f)
                                                val scale = 1f - (pageOffset * 0.04f)
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                        }
                                        .pointerInput(page, songSlides.size) {
                                            detectTapGestures { offset ->
                                                val width = size.width
                                                if (offset.x < width * 0.35f) {
                                                    if (page > 0) {
                                                        scope.launch {
                                                            pagerState.animateScrollToPage(
                                                                page = page - 1,
                                                                animationSpec = tween(260, easing = EaglyricMotion.GlideOutEasing)
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    if (page < songSlides.lastIndex) {
                                                        scope.launch {
                                                            pagerState.animateScrollToPage(
                                                                page = page + 1,
                                                                animationSpec = tween(260, easing = EaglyricMotion.GlideOutEasing)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .verticalScroll(rememberScrollState())
                                        .padding(
                                            start = if (isLandscape) 48.dp else 24.dp,
                                            end = if (isLandscape) 48.dp else 24.dp,
                                            top = when {
                                                isFullScreen && isLandscape -> 56.dp
                                                isFullScreen -> 68.dp
                                                isLandscape -> 16.dp
                                                else -> 28.dp
                                            },
                                            bottom = if (isLandscape) 88.dp else 112.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        modifier = Modifier.widthIn(max = 800.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(
                                            if (isLandscape) 12.dp else 16.dp
                                        )
                                    ) {
                                        Text(
                                            text = "${slide.label}  ·  ${page + 1} / ${songSlides.size}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 12.sp
                                            ),
                                            color = EaglyricColors.StageInkMuted
                                        )
                                        Text(
                                            text = slide.lines,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = stageFontSize.sp,
                                                lineHeight = (stageFontSize * lineHeightMultiplier).sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = EaglyricColors.StageInkPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            LazyColumn(
                                state = wholeListState,
                                modifier = Modifier
                                    .widthIn(max = 780.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = if (isLandscape) 32.dp else 20.dp,
                                    end = if (isLandscape) 32.dp else 20.dp,
                                    top = if (isFullScreen) 64.dp else 16.dp,
                                    bottom = if (isLandscape) 80.dp else 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(
                                    if (isLandscape) 16.dp else 20.dp
                                )
                            ) {
                                itemsIndexed(
                                    items = songSlides,
                                    key = { _, slide -> slide.instanceId }
                                ) { index, slide ->
                                    val isHighlighted = index == activeWholeSectionIndex
                                    val cardBg by animateColorAsState(
                                        targetValue = if (isHighlighted) EaglyricColors.StageSurface else EaglyricColors.StageCanvas,
                                        animationSpec = tween(EaglyricMotion.SMALL_MS),
                                        label = "wholeCardBg"
                                    )
                                    val cardBorder by animateColorAsState(
                                        targetValue = if (isHighlighted) EaglyricColors.StageBorder else EaglyricColors.StageCanvas,
                                        animationSpec = tween(EaglyricMotion.SMALL_MS),
                                        label = "wholeCardBorder"
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .semantics { selected = isHighlighted }
                                            .clickable(role = Role.Button) { activeWholeSectionIndex = index }
                                            .background(cardBg)
                                            .border(1.dp, cardBorder, RoundedCornerShape(8.dp))
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = slide.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isHighlighted) {
                                                EaglyricColors.StageJoyfulAccent
                                            } else {
                                                EaglyricColors.StageInkMuted
                                            }
                                        )
                                        Text(
                                            text = slide.lines,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = animatedFontSize.sp,
                                                lineHeight = (animatedFontSize * 1.45f).sp
                                            ),
                                            color = EaglyricColors.StageInkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Minimalist floating top overlay when in Full Screen mode (with Landscape / Portrait switch)
            AnimatedVisibility(
                visible = isFullScreen,
                enter = fadeIn(tween(EaglyricMotion.SMALL_MS)),
                exit = fadeOut(tween(EaglyricMotion.MICRO_MS)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EaglyricColors.StageSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, EaglyricColors.StageBorder),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentSong.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = EaglyricColors.StageInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!currentSong.customKey.isNullOrBlank()) {
                                Text(
                                    text = currentSong.customKey,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EaglyricColors.StageJoyfulAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Switch Landscape / Portrait button in Full Screen Live mode
                        Surface(
                            onClick = {
                                activity?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = EaglyricColors.StageSurface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, EaglyricColors.StageBorder),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ScreenRotation,
                                    contentDescription = if (isLandscape) {
                                        "Switch to portrait"
                                    } else {
                                        "Switch to landscape"
                                    },
                                    tint = EaglyricColors.StageInkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isLandscape) "Portrait" else "Landscape",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = EaglyricColors.StageInkPrimary
                                )
                            }
                        }

                        // Exit Full Screen button
                        Surface(
                            onClick = {
                                isFullScreen = false
                                activity?.requestedOrientation =
                                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            },
                            shape = CircleShape,
                            color = EaglyricColors.StageSurface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, EaglyricColors.StageBorder),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.FullscreenExit,
                                    contentDescription = "Exit full screen",
                                    tint = EaglyricColors.StageInkPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Floating Stack: Continuous Moving Slide Indicator + Floating Transport (< 1 / 2 >)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isLandscape) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
            ) {
                if (liveMode == LiveMode.SLIDE_DECK && slides.size > 1) {
                    InteractiveMovingPagerIndicator(
                        pagerState = pagerState,
                        pageCount = slides.size,
                        onSelectPage = { targetPage ->
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = targetPage,
                                    animationSpec = tween(260, easing = EaglyricMotion.GlideOutEasing)
                                )
                            }
                        }
                    )
                }

                if (!isSingleSongPreview) {
                    FloatingStageTransport(
                        currentSongNumber = safeSongIndex + 1,
                        totalSongs = lineup.size,
                        hasPrevSong = safeSongIndex > 0,
                        isLastSong = safeSongIndex == lineup.lastIndex,
                        compact = isLandscape,
                        onPrevSong = {
                            if (safeSongIndex > 0) currentSongIndex = safeSongIndex - 1
                        },
                        onNextOrComplete = {
                            if (safeSongIndex == lineup.lastIndex) {
                                activity?.requestedOrientation =
                                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                onCompleteLineup()
                            } else {
                                currentSongIndex = safeSongIndex + 1
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Functional, real-time moving slide indicator with full TalkBack progress/scrubbing semantics.
 */
@Composable
private fun InteractiveMovingPagerIndicator(
    pagerState: PagerState,
    pageCount: Int,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dotSize: Dp = 6.dp,
    activePillExtraWidth: Dp = 14.dp,
    dotSpacing: Dp = 8.dp
) {
    if (pageCount <= 1) return

    val maxVisibleDots = 14
    val windowStart = if (pageCount <= maxVisibleDots) {
        0
    } else {
        (pagerState.currentPage - maxVisibleDots / 2)
            .coerceIn(0, pageCount - maxVisibleDots)
    }
    val visibleCount = pageCount.coerceAtMost(maxVisibleDots)

    val trackWidth = (dotSize * visibleCount) +
        (dotSpacing * (visibleCount - 1)) +
        activePillExtraWidth
    val trackHeight = 24.dp

    val inactiveColor = EaglyricColors.StageInkMuted.copy(alpha = 0.34f)
    val activeColor = EaglyricColors.StageInkPrimary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(EaglyricColors.StageSurface.copy(alpha = 0.72f))
            .border(1.dp, EaglyricColors.StageBorder.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
            .semantics {
                contentDescription = "Slide ${pagerState.currentPage + 1} of $pageCount"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = (pagerState.currentPage + 1).toFloat(),
                    range = 1f..pageCount.toFloat(),
                    steps = (pageCount - 2).coerceAtLeast(0)
                )
                setProgress { targetValue ->
                    val targetIdx = (targetValue.roundToInt() - 1).coerceIn(0, pageCount - 1)
                    onSelectPage(targetIdx)
                    true
                }
            }
            .padding(horizontal = 12.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .pointerInput(pageCount, windowStart, visibleCount) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val slot = (ratio * (visibleCount - 1)).roundToInt()
                        val target = (windowStart + slot).coerceIn(0, pageCount - 1)
                        onSelectPage(target)
                    }
                }
                .pointerInput(pageCount, windowStart, visibleCount) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val slot = (ratio * (visibleCount - 1)).roundToInt()
                        val target = (windowStart + slot).coerceIn(0, pageCount - 1)
                        if (target != pagerState.currentPage) {
                            onSelectPage(target)
                        }
                    }
                }
        ) {
            val dotPx = dotSize.toPx()
            val extraPx = activePillExtraWidth.toPx()
            val spacingPx = dotSpacing.toPx()
            val stepPx = dotPx + spacingPx
            val centerY = size.height / 2f

            val rawContinuousPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (pageCount - 1).toFloat())
            val localPos = (rawContinuousPage - windowStart)
                .coerceIn(0f, (visibleCount - 1).toFloat())

            val baseIdx = floor(localPos).toInt().coerceIn(0, visibleCount - 1)
            val fraction = (localPos - baseIdx).coerceIn(0f, 1f)

            for (i in 0 until visibleCount) {
                val shift = when {
                    i < baseIdx -> 0f
                    i == baseIdx -> extraPx * (1f - fraction) * 0.5f
                    i == baseIdx + 1 -> extraPx * (1f - fraction * 0.5f)
                    else -> extraPx
                }
                val cx = (dotPx / 2f) + (i * stepPx) + shift
                drawCircle(
                    color = inactiveColor,
                    radius = dotPx / 2f,
                    center = Offset(cx, centerY)
                )
            }

            val startLead = baseIdx * stepPx
            val endLead = ((baseIdx + 1).coerceAtMost(visibleCount - 1)) * stepPx

            val pillLeft = if (fraction <= 0.5f) {
                startLead
            } else {
                startLead + (endLead - startLead) * ((fraction - 0.5f) * 2f)
            }
            val pillRight = if (fraction <= 0.5f) {
                startLead + dotPx + extraPx + (endLead - startLead) * (fraction * 2f)
            } else {
                endLead + dotPx + extraPx
            }

            val pillWidth = (pillRight - pillLeft).coerceAtLeast(dotPx)
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(pillLeft, centerY - dotPx / 2f),
                size = Size(pillWidth, dotPx),
                cornerRadius = CornerRadius(dotPx / 2f, dotPx / 2f)
            )
        }
    }
}

@Composable
private fun FloatingStageTransport(
    currentSongNumber: Int,
    totalSongs: Int,
    hasPrevSong: Boolean,
    isLastSong: Boolean,
    compact: Boolean,
    onPrevSong: () -> Unit,
    onNextOrComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonSize = if (compact) 40.dp else 44.dp
    val iconSize = if (compact) 20.dp else 22.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)
    ) {
        Surface(
            onClick = onPrevSong,
            enabled = hasPrevSong,
            shape = CircleShape,
            color = EaglyricColors.StageSurfaceElevated.copy(alpha = if (hasPrevSong) 0.94f else 0.45f),
            border = BorderStroke(1.dp, EaglyricColors.StageBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.size(buttonSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Previous song",
                    tint = if (hasPrevSong) {
                        EaglyricColors.StageInkPrimary
                    } else {
                        EaglyricColors.StageInkMuted.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = EaglyricColors.StageSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, EaglyricColors.StageBorder),
            modifier = Modifier.semantics {
                contentDescription = "Song $currentSongNumber of $totalSongs"
            }
        ) {
            AnimatedContent(
                targetState = "$currentSongNumber / $totalSongs",
                transitionSpec = {
                    fadeIn(tween(EaglyricMotion.SMALL_MS)) togetherWith
                        fadeOut(tween(EaglyricMotion.MICRO_MS))
                },
                label = "songCounterText"
            ) { counter ->
                Text(
                    text = counter,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = EaglyricColors.StageInkPrimary,
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = if (compact) 6.dp else 8.dp
                    )
                )
            }
        }

        val rightButtonBg by animateColorAsState(
            targetValue = if (isLastSong) EaglyricColors.StageJoyfulAccent else EaglyricColors.StageInkPrimary,
            animationSpec = tween(EaglyricMotion.SMALL_MS),
            label = "nextBtnBg"
        )
        Surface(
            onClick = onNextOrComplete,
            shape = CircleShape,
            color = rightButtonBg,
            shadowElevation = 4.dp,
            modifier = Modifier.size(buttonSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = isLastSong,
                    transitionSpec = {
                        fadeIn(tween(EaglyricMotion.SMALL_MS)) togetherWith
                            fadeOut(tween(EaglyricMotion.MICRO_MS))
                    },
                    label = "nextOrFinishIcon"
                ) { finish ->
                    Icon(
                        imageVector = if (finish) {
                            Icons.Outlined.Check
                        } else {
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight
                        },
                        contentDescription = if (finish) "Finish lineup" else "Next song",
                        tint = EaglyricColors.StageCanvas,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@FormFactorPreviews
@Composable
private fun LiveLeadingScreenPreview() {
    val sample1 = SongWithCustomization(
        id = "1",
        title = "Salamat Panginoon",
        masterSlides = listOf(
            LyricSlide("s1", "Verse 1", "Ikaw ay mabuti bawat sandali\nSa habang buhay ay mananatili"),
            LyricSlide("s2", "Chorus", "Salamat Panginoon sa kabutihan Mo\nPurihin Ka ng buong puso ko")
        ),
        resolvedSlides = listOf(
            ResolvedSlide("s1", "s1", "Verse 1", "Ikaw ay mabuti bawat sandali\nSa habang buhay ay mananatili"),
            ResolvedSlide("s2", "s2", "Chorus", "Salamat Panginoon sa kabutihan Mo\nPurihin Ka ng buong puso ko")
        ),
        isUsingCustomOrder = false,
        language = SongLanguage.TAGALOG,
        mood = SongMood.JOYFUL,
        creatorUid = "u1",
        updatedAt = 0L,
        syncStatus = SyncStatus.SYNCED,
        customKey = "G",
        customSlideEntries = null,
        lastLinedUpAt = null,
        linedUpCount = 6,
        isInActiveLineup = true,
        addedToLineupAt = 1L
    )
    val sample2 = sample1.copy(id = "2", title = "Tapat Kailanman", mood = SongMood.SOLEMN)

    LiveLeadingScreen(
        lineup = listOf(sample1, sample2),
        liveMode = LiveMode.SLIDE_DECK,
        fontSizeSp = 22f,
        onModeChange = {},
        onAdjustFontSize = {},
        onBack = {},
        onCompleteLineup = {}
    )
}
