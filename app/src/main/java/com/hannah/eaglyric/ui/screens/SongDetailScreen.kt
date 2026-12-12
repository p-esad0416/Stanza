package com.hannah.eaglyric.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hannah.eaglyric.model.CustomSlideEntry
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.MusicalKeys
import com.hannah.eaglyric.model.ResolvedSlide
import com.hannah.eaglyric.model.SectionLabels
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.SyncStatus
import com.hannah.eaglyric.ui.components.HairlineCard
import com.hannah.eaglyric.ui.components.PrimaryInkButton
import com.hannah.eaglyric.ui.components.SecondaryHairlineButton
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.EaglyricTheme
import com.hannah.eaglyric.ui.theme.FormFactorPreviews
import com.hannah.eaglyric.ui.theme.WindowWidthSize
import com.hannah.eaglyric.ui.theme.rememberWindowWidthSize
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongDetailScreen(
    song: SongWithCustomization?,
    fontSizeSp: Float,
    canEditMaster: Boolean,
    onBack: () -> Unit,
    onSelectKey: (String?) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSaveCustomSlides: (List<CustomSlideEntry>) -> Unit,
    onResetCustomSlides: () -> Unit,
    onToggleLineup: () -> Unit,
    onViewFullScreen: () -> Unit,
    onEditMaster: () -> Unit,
    onDeleteMaster: () -> Unit
) {
    if (song == null) {
        Scaffold(containerColor = EaglyricColors.CanvasWarm) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Song unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = EaglyricColors.InkMuted
                )
            }
        }
        return
    }

    var showKeySheet by rememberSaveable { mutableStateOf(false) }
    var showArrangeSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val widthSize = rememberWindowWidthSize()
    val isWide = widthSize != WindowWidthSize.COMPACT
    val gridState = rememberLazyGridState()

    val animatedFontSize by animateFloatAsState(
        targetValue = fontSizeSp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "detailFontSize"
    )

    Scaffold(
        containerColor = EaglyricColors.CanvasWarm,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EaglyricColors.SurfaceWhite)
                    .statusBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back to songbook",
                                tint = EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = EaglyricColors.InkCharcoal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            val subline = when {
                                song.author.isNotBlank() && song.syncStatus == SyncStatus.FAILED ->
                                    "${song.author} · Retry needed"
                                song.author.isNotBlank() -> song.author
                                song.syncStatus == SyncStatus.FAILED -> "Retry needed"
                                else -> null
                            }
                            if (subline != null) {
                                Text(
                                    text = subline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (song.syncStatus == SyncStatus.FAILED) {
                                        EaglyricColors.DangerInk
                                    } else {
                                        EaglyricColors.InkMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (canEditMaster) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onEditMaster,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit lyrics",
                                    tint = EaglyricColors.InkCharcoal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete song",
                                    tint = EaglyricColors.DangerInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Compact Customization Strip: Key Selector | Font A-/A+ | Slide Flow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showKeySheet = true },
                        shape = RoundedCornerShape(8.dp),
                        color = EaglyricColors.CanvasWarm,
                        border = BorderStroke(1.dp, EaglyricColors.BorderStrong),
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (song.customKey.isNullOrBlank()) "Pick Key" else "Key ${song.customKey}",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = EaglyricColors.InkCharcoal
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EaglyricColors.CanvasWarm)
                            .border(1.dp, EaglyricColors.BorderHairline, RoundedCornerShape(8.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .widthIn(min = 44.dp)
                                .heightIn(min = 34.dp)
                                .semantics {
                                    contentDescription = "Decrease lyric font size"
                                }
                                .clickable(role = Role.Button) { onAdjustFontSize(-2f) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "A-",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = EaglyricColors.InkCharcoal,
                                textAlign = TextAlign.Center
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(EaglyricColors.BorderHairline)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .widthIn(min = 44.dp)
                                .heightIn(min = 34.dp)
                                .semantics {
                                    contentDescription = "Increase lyric font size"
                                }
                                .clickable(role = Role.Button) { onAdjustFontSize(2f) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = EaglyricColors.InkCharcoal,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Surface(
                        onClick = { showArrangeSheet = true },
                        shape = RoundedCornerShape(8.dp),
                        color = if (song.isUsingCustomOrder) EaglyricColors.ReadyBg else EaglyricColors.CanvasWarm,
                        border = BorderStroke(
                            1.dp,
                            if (song.isUsingCustomOrder) EaglyricColors.ReadyBorder else EaglyricColors.BorderStrong
                        ),
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = if (song.isUsingCustomOrder) EaglyricColors.ReadyInk else EaglyricColors.InkCharcoal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (song.isUsingCustomOrder) "Custom Flow" else "Slide Flow",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = if (song.isUsingCustomOrder) EaglyricColors.ReadyInk else EaglyricColors.InkCharcoal
                            )
                        }
                    }
                }
                HorizontalDivider(color = EaglyricColors.BorderHairline)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .displayCutoutPadding()
        ) {
            LazyVerticalGrid(
                columns = if (isWide) {
                    GridCells.Adaptive(minSize = 340.dp)
                } else {
                    GridCells.Fixed(1)
                },
                state = gridState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 1040.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = 96.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isWide) 16.dp else 20.dp)
            ) {
                itemsIndexed(
                    items = song.resolvedSlides,
                    key = { _, slide -> slide.instanceId },
                    contentType = { _, _ -> "resolved_slide" }
                ) { _, slide ->
                    if (isWide) {
                        HairlineCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = tween(EaglyricMotion.SMALL_MS),
                                    fadeOutSpec = tween(EaglyricMotion.MICRO_MS),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = slide.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = EaglyricColors.InkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = slide.lines,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = animatedFontSize.sp,
                                    lineHeight = (animatedFontSize * 1.48f).sp
                                ),
                                color = EaglyricColors.InkCharcoal
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(EaglyricMotion.SMALL_MS),
                                fadeOutSpec = tween(EaglyricMotion.MICRO_MS),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = slide.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = EaglyricColors.InkMuted
                            )
                            Text(
                                text = slide.lines,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = animatedFontSize.sp,
                                    lineHeight = (animatedFontSize * 1.48f).sp
                                ),
                                color = EaglyricColors.InkCharcoal
                            )
                        }
                    }
                }
            }

            // Floating Action Buttons: Add to Lineup + Fullscreen
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = song.isInActiveLineup,
                    transitionSpec = {
                        fadeIn(tween(EaglyricMotion.SMALL_MS)) togetherWith
                            fadeOut(tween(EaglyricMotion.MICRO_MS))
                    },
                    label = "detailLineupFloatingAction"
                ) { inLineup ->
                    if (inLineup) {
                        Surface(
                            onClick = onToggleLineup,
                            shape = RoundedCornerShape(999.dp),
                            color = EaglyricColors.ReadyBg,
                            border = BorderStroke(1.dp, EaglyricColors.ReadyBorder),
                            shadowElevation = 5.dp,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = EaglyricColors.ReadyInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "In Lineup · Remove",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = EaglyricColors.ReadyInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = onToggleLineup,
                            shape = RoundedCornerShape(999.dp),
                            color = EaglyricColors.InkCharcoal,
                            border = BorderStroke(1.dp, EaglyricColors.InkCharcoal),
                            shadowElevation = 5.dp,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = EaglyricColors.SurfaceWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add to Lineup",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = EaglyricColors.SurfaceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onViewFullScreen,
                    shape = RoundedCornerShape(999.dp),
                    color = EaglyricColors.SurfaceWhite,
                    border = BorderStroke(1.dp, EaglyricColors.BorderStrong),
                    shadowElevation = 5.dp,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "View song in fullscreen live mode",
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Fullscreen",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = EaglyricColors.InkCharcoal
                        )
                    }
                }
            }
        }
    }

    if (showKeySheet) {
        ModalBottomSheet(
            onDismissRequest = { showKeySheet = false },
            containerColor = EaglyricColors.SurfaceWhite
        ) {
            KeyPickerSheet(
                selectedKey = song.customKey,
                onSelectKey = { key ->
                    onSelectKey(key)
                    showKeySheet = false
                }
            )
        }
    }

    if (showArrangeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArrangeSheet = false },
            containerColor = EaglyricColors.SurfaceWhite
        ) {
            ArrangeSlidesSheet(
                song = song,
                onSave = { entries ->
                    onSaveCustomSlides(entries)
                    showArrangeSheet = false
                },
                onResetToMaster = {
                    onResetCustomSlides()
                    showArrangeSheet = false
                }
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = EaglyricColors.SurfaceWhite,
            title = {
                Text(
                    text = "Remove this song",
                    style = MaterialTheme.typography.titleLarge,
                    color = EaglyricColors.InkCharcoal
                )
            },
            text = {
                Text(
                    text = if (song.isPublished) {
                        "\"${song.title}\" is a published song and will be removed for everyone on their next sync."
                    } else {
                        "\"${song.title}\" will be removed from this device."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = EaglyricColors.InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteMaster()
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = EaglyricColors.DangerInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Keep", color = EaglyricColors.InkCharcoal)
                }
            }
        )
    }
}

@Composable
private fun KeyPickerSheet(
    selectedKey: String?,
    onSelectKey: (String?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Your Key",
                    style = MaterialTheme.typography.titleLarge,
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Saved on this device",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EaglyricColors.InkMuted
                )
            }
            if (!selectedKey.isNullOrBlank()) {
                TextButton(onClick = { onSelectKey(null) }) {
                    Text("Clear", color = EaglyricColors.InkMuted)
                }
            }
        }

        MusicalKeys.ALL.chunked(4).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowKeys.forEach { key ->
                    val isSelected = key == selectedKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) EaglyricColors.InkCharcoal else EaglyricColors.CanvasWarm)
                            .border(
                                1.dp,
                                if (isSelected) EaglyricColors.InkCharcoal else EaglyricColors.BorderHairline,
                                RoundedCornerShape(8.dp)
                            )
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = "Key $key"
                            }
                            .clickable { onSelectKey(key) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrangeSlidesSheet(
    song: SongWithCustomization,
    onSave: (List<CustomSlideEntry>) -> Unit,
    onResetToMaster: () -> Unit
) {
    val editableItems = remember(song.id, song.resolvedSlides) {
        mutableStateListOf<CustomSlideEntry>().apply {
            song.resolvedSlides.forEach { slide ->
                add(
                    CustomSlideEntry(
                        instanceId = slide.instanceId,
                        masterSlideId = slide.masterSlideId,
                        labelOverride = slide.label
                    )
                )
            }
        }
    }
    val masterById = remember(song.masterSlides) {
        song.masterSlides.associateBy { it.id }
    }
    var relabelTargetIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "Slide Flow",
                style = MaterialTheme.typography.titleLarge,
                color = EaglyricColors.InkCharcoal,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Reorder or repeat sections for how you lead without altering the shared song.",
                style = MaterialTheme.typography.bodyMedium,
                color = EaglyricColors.InkMuted
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = editableItems,
                key = { _, item -> item.instanceId },
                contentType = { _, _ -> "arrange_slide_entry" }
            ) { index, entry ->
                val masterSlide = masterById[entry.masterSlideId]
                val preview = masterSlide?.lines?.lineSequence()?.firstOrNull()?.take(48).orEmpty()
                val label = entry.labelOverride ?: masterSlide?.label ?: "Section"

                HairlineCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { relabelTargetIndex = index },
                                shape = RoundedCornerShape(6.dp),
                                color = EaglyricColors.CanvasWarm,
                                border = BorderStroke(1.dp, EaglyricColors.BorderStrong)
                            ) {
                                Text(
                                    text = "${index + 1}. $label",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EaglyricColors.InkCharcoal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (preview.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EaglyricColors.InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    val item = editableItems.removeAt(index)
                                    editableItems.add(index - 1, item)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "Move $label up",
                                    tint = if (index > 0) EaglyricColors.InkCharcoal else EaglyricColors.BorderStrong,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                enabled = index < editableItems.lastIndex,
                                onClick = {
                                    val item = editableItems.removeAt(index)
                                    editableItems.add(index + 1, item)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = "Move $label down",
                                    tint = if (index < editableItems.lastIndex) EaglyricColors.InkCharcoal else EaglyricColors.BorderStrong,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    editableItems.add(
                                        index + 1,
                                        entry.copy(instanceId = UUID.randomUUID().toString())
                                    )
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Duplicate $label",
                                    tint = EaglyricColors.InkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (editableItems.size > 1) {
                                IconButton(
                                    onClick = { editableItems.removeAt(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove $label",
                                        tint = EaglyricColors.DangerInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            song.masterSlides.forEach { masterSlide ->
                Surface(
                    onClick = {
                        editableItems.add(
                            CustomSlideEntry(
                                instanceId = UUID.randomUUID().toString(),
                                masterSlideId = masterSlide.id,
                                labelOverride = masterSlide.label
                            )
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = EaglyricColors.CanvasWarm,
                    border = BorderStroke(1.dp, EaglyricColors.BorderHairline),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = EaglyricColors.InkCharcoal,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = masterSlide.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = EaglyricColors.InkCharcoal
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecondaryHairlineButton(
                text = "Use Default",
                onClick = onResetToMaster,
                modifier = Modifier.weight(1f)
            )
            PrimaryInkButton(
                text = "Save Flow",
                onClick = { onSave(editableItems.toList()) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    val idx = relabelTargetIndex
    if (idx != null && idx in editableItems.indices) {
        AlertDialog(
            onDismissRequest = { relabelTargetIndex = null },
            containerColor = EaglyricColors.SurfaceWhite,
            title = { Text("Rename section", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabels.PRESETS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { label ->
                                Surface(
                                    onClick = {
                                        editableItems[idx] = editableItems[idx].copy(labelOverride = label)
                                        relabelTargetIndex = null
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = EaglyricColors.CanvasWarm,
                                    border = BorderStroke(1.dp, EaglyricColors.BorderHairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EaglyricColors.InkCharcoal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { relabelTargetIndex = null }) {
                    Text("Close", color = EaglyricColors.InkCharcoal)
                }
            }
        )
    }
}

@FormFactorPreviews
@Composable
private fun SongDetailScreenPreview() {
    val sample = SongWithCustomization(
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
        linedUpCount = 2,
        isInActiveLineup = false,
        addedToLineupAt = null
    )
    EaglyricTheme {
        SongDetailScreen(
            song = sample,
            fontSizeSp = 22f,
            canEditMaster = true,
            onBack = {},
            onSelectKey = {},
            onAdjustFontSize = {},
            onSaveCustomSlides = {},
            onResetCustomSlides = {},
            onToggleLineup = {},
            onViewFullScreen = {},
            onEditMaster = {},
            onDeleteMaster = {}
        )
    }
}
