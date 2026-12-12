package com.hannah.eaglyric.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hannah.eaglyric.data.parser.LyricParser
import com.hannah.eaglyric.model.LyricSlide
import com.hannah.eaglyric.model.SectionLabels
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.model.SongWithCustomization
import com.hannah.eaglyric.model.normalizeAuthorName
import com.hannah.eaglyric.model.normalizeSongTitle
import com.hannah.eaglyric.ui.components.HairlineCard
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.EaglyricTheme
import com.hannah.eaglyric.ui.theme.FormFactorPreviews
import com.hannah.eaglyric.ui.theme.WindowWidthSize
import com.hannah.eaglyric.ui.theme.rememberWindowWidthSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private val LabelOverridesSaver = Saver<Map<Int, String>, List<String>>(
    save = { map -> map.entries.map { (k, v) -> "$k:$v" } },
    restore = { list ->
        list.mapNotNull { entry ->
            val sep = entry.indexOf(':')
            if (sep <= 0) null
            else entry.substring(0, sep).toIntOrNull()?.let { idx -> idx to entry.substring(sep + 1) }
        }.toMap()
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongScreen(
    existingSong: SongWithCustomization? = null,
    isAdmin: Boolean = false,
    duplicateError: String? = null,
    onClearDuplicateError: () -> Unit = {},
    observeDuplicateExists: (
        title: String,
        mood: SongMood?,
        language: SongLanguage?
    ) -> Flow<Boolean> = { _, _, _ -> flowOf(false) },
    onBack: () -> Unit,
    onSaveSong: (
        title: String,
        author: String,
        slides: List<LyricSlide>,
        language: SongLanguage,
        mood: SongMood,
        publish: Boolean
    ) -> Unit
) {
    val songKey = existingSong?.id ?: "new_song"
    val alreadyPublished = existingSong?.isPublished == true
    var title by rememberSaveable(songKey) {
        mutableStateOf(existingSong?.title.orEmpty())
    }
    var author by rememberSaveable(songKey) {
        mutableStateOf(existingSong?.author.orEmpty())
    }
    var rawLyrics by rememberSaveable(songKey) {
        mutableStateOf(
            existingSong?.masterSlides?.joinToString("\n\n") { slide -> "[${slide.label}]\n${slide.lines}" }.orEmpty()
        )
    }
    var selectedMoodName by rememberSaveable(songKey) {
        mutableStateOf(existingSong?.mood?.name)
    }
    var selectedLanguageName by rememberSaveable(songKey) {
        mutableStateOf(existingSong?.language?.name)
    }
    var attemptedSubmit by rememberSaveable(songKey) {
        mutableStateOf(false)
    }

    val effectivePublish = isAdmin

    val selectedMood = selectedMoodName?.let { runCatching { SongMood.valueOf(it) }.getOrNull() }
    val selectedLanguage = selectedLanguageName?.let { runCatching { SongLanguage.valueOf(it) }.getOrNull() }

    val duplicateFlow = remember(title, selectedMood, selectedLanguage, existingSong?.id) {
        observeDuplicateExists(title, selectedMood, selectedLanguage)
    }
    val liveDuplicate by duplicateFlow.collectAsStateWithLifecycle(initialValue = false)
    val isDuplicate = liveDuplicate || duplicateError != null

    val parsedSlides = remember { mutableStateListOf<LyricSlide>() }
    var labelOverrides by rememberSaveable(songKey, stateSaver = LabelOverridesSaver) {
        mutableStateOf(emptyMap())
    }
    var editingSlideIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(rawLyrics, labelOverrides) {
        val freshlyParsed = LyricParser.parsePastedLyrics(rawLyrics)
        parsedSlides.clear()
        parsedSlides.addAll(
            freshlyParsed.mapIndexed { index, slide ->
                val override = labelOverrides[index]
                if (override != null) slide.copy(label = override) else slide
            }
        )
    }

    val titleMissing = title.isBlank()
    val lyricsMissing = parsedSlides.isEmpty()
    val categoryMissing = selectedMood == null || selectedLanguage == null
    val canSave = !titleMissing && !lyricsMissing && !categoryMissing && !isDuplicate

    val duplicateBannerMessage = when {
        duplicateError != null -> duplicateError
        liveDuplicate && selectedMood != null && selectedLanguage != null ->
            "\"${normalizeSongTitle(title)}\" already exists as ${selectedMood.displayName} · ${selectedLanguage.displayName}. Change mood or language if this is another version."
        else -> null
    }

    val widthSize = rememberWindowWidthSize()
    val useTwoPaneEditor = widthSize != WindowWidthSize.COMPACT
    val compactListState = rememberLazyListState()
    val previewListState = rememberLazyListState()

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
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = EaglyricColors.InkCharcoal
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (existingSong == null) "New Song" else "Edit Song",
                        style = MaterialTheme.typography.titleLarge,
                        color = EaglyricColors.InkCharcoal,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                HorizontalDivider(color = EaglyricColors.BorderHairline)
            }
        }
    ) { innerPadding ->
        val buttonLabel = when {
            effectivePublish && alreadyPublished -> "Publish Changes"
            effectivePublish -> "Publish Song"
            existingSong == null -> "Save Song"
            else -> "Save Changes"
        }
        val validationHint = when {
            !attemptedSubmit && !isDuplicate -> null
            titleMissing -> "Enter a song title"
            categoryMissing -> "Select mood and language"
            isDuplicate -> "Duplicate song"
            lyricsMissing -> "Paste song lyrics"
            else -> null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            if (useTwoPaneEditor) {
                // Adaptive Two-Pane Editor for landscape, foldables, tablets, and desktop
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SongEditorFormFields(
                            title = title,
                            onTitleChange = {
                                title = it
                                onClearDuplicateError()
                            },
                            author = author,
                            onAuthorChange = { author = it },
                            rawLyrics = rawLyrics,
                            onRawLyricsChange = { rawLyrics = it },
                            selectedMood = selectedMood,
                            selectedLanguage = selectedLanguage,
                            onSelectMood = {
                                selectedMoodName = it.name
                                onClearDuplicateError()
                            },
                            onSelectLanguage = {
                                selectedLanguageName = it.name
                                onClearDuplicateError()
                            },
                            showTitleError = (attemptedSubmit && titleMissing) || isDuplicate,
                            showLyricsError = attemptedSubmit && lyricsMissing,
                            showCategoryError = attemptedSubmit && categoryMissing,
                            duplicateMessage = duplicateBannerMessage
                        )
                    }

                    VerticalDivider(color = EaglyricColors.BorderHairline)

                    LazyColumn(
                        state = previewListState,
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 20.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "preview_header", contentType = "preview_header") {
                            SlidesPreviewHeaderAndStrip(
                                slides = parsedSlides,
                                onEditSlide = { editingSlideIndex = it }
                            )
                        }

                        if (parsedSlides.isEmpty()) {
                            item(key = "preview_placeholder", contentType = "preview_placeholder") {
                                HairlineCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(20.dp)
                                ) {
                                    Text(
                                        text = "Slides preview appears here as you type or paste lyrics.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EaglyricColors.InkMuted
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = parsedSlides,
                                key = { index, slide -> "${index}_${slide.id}" },
                                contentType = { _, _ -> "slide_preview_card" }
                            ) { index, slide ->
                                ParsedSlidePreviewCard(
                                    index = index,
                                    slide = slide,
                                    onEditLabel = { editingSlideIndex = index },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(EaglyricMotion.SMALL_MS),
                                        fadeOutSpec = tween(EaglyricMotion.MICRO_MS),
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = compactListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "editor_fields", contentType = "editor_fields") {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SongEditorFormFields(
                                title = title,
                                onTitleChange = {
                                    title = it
                                    onClearDuplicateError()
                                },
                                author = author,
                                onAuthorChange = { author = it },
                                rawLyrics = rawLyrics,
                                onRawLyricsChange = { rawLyrics = it },
                                selectedMood = selectedMood,
                                selectedLanguage = selectedLanguage,
                                onSelectMood = {
                                    selectedMoodName = it.name
                                    onClearDuplicateError()
                                },
                                onSelectLanguage = {
                                    selectedLanguageName = it.name
                                    onClearDuplicateError()
                                },
                                showTitleError = (attemptedSubmit && titleMissing) || isDuplicate,
                                showLyricsError = attemptedSubmit && lyricsMissing,
                                showCategoryError = attemptedSubmit && categoryMissing,
                                duplicateMessage = duplicateBannerMessage
                            )
                        }
                    }

                    if (parsedSlides.isNotEmpty()) {
                        item(key = "quick_review_strip", contentType = "preview_header") {
                            SlidesPreviewHeaderAndStrip(
                                slides = parsedSlides,
                                onEditSlide = { editingSlideIndex = it }
                            )
                        }

                        itemsIndexed(
                            items = parsedSlides,
                            key = { index, slide -> "${index}_${slide.id}" },
                            contentType = { _, _ -> "slide_preview_card" }
                        ) { index, slide ->
                            ParsedSlidePreviewCard(
                                index = index,
                                slide = slide,
                                onEditLabel = { editingSlideIndex = index },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(EaglyricMotion.SMALL_MS),
                                    fadeOutSpec = tween(EaglyricMotion.MICRO_MS),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            )
                        }
                    }
                }
            }

            // Floating Publish / Save CTA button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = validationHint != null && !canSave,
                    enter = fadeIn(tween(EaglyricMotion.SMALL_MS)),
                    exit = fadeOut(tween(EaglyricMotion.MICRO_MS))
                ) {
                    if (validationHint != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EaglyricColors.DangerBg,
                            border = BorderStroke(1.dp, EaglyricColors.DangerBorder),
                            shadowElevation = 3.dp,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Text(
                                text = validationHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = EaglyricColors.DangerInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (titleMissing || lyricsMissing || selectedMood == null || selectedLanguage == null || isDuplicate) {
                            attemptedSubmit = true
                            return@Surface
                        }
                        onSaveSong(
                            normalizeSongTitle(title),
                            normalizeAuthorName(author),
                            parsedSlides.toList(),
                            selectedLanguage,
                            selectedMood,
                            effectivePublish
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = EaglyricColors.InkCharcoal,
                    border = BorderStroke(1.dp, EaglyricColors.InkCharcoal),
                    shadowElevation = 5.dp,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = EaglyricColors.SurfaceWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = EaglyricColors.SurfaceWhite
                        )
                    }
                }
            }
        }
    }

    val targetIdx = editingSlideIndex
    if (targetIdx != null && targetIdx in parsedSlides.indices) {
        ModalBottomSheet(
            onDismissRequest = { editingSlideIndex = null },
            containerColor = EaglyricColors.SurfaceWhite
        ) {
            SectionLabelPickerSheet(
                currentLabel = parsedSlides[targetIdx].label,
                onSelectLabel = { newLabel ->
                    labelOverrides = labelOverrides + (targetIdx to newLabel)
                    parsedSlides[targetIdx] = parsedSlides[targetIdx].copy(label = newLabel)
                    editingSlideIndex = null
                }
            )
        }
    }
}

@Composable
private fun SongEditorFormFields(
    title: String,
    onTitleChange: (String) -> Unit,
    author: String,
    onAuthorChange: (String) -> Unit,
    rawLyrics: String,
    onRawLyricsChange: (String) -> Unit,
    selectedMood: SongMood?,
    selectedLanguage: SongLanguage?,
    onSelectMood: (SongMood) -> Unit,
    onSelectLanguage: (SongLanguage) -> Unit,
    showTitleError: Boolean,
    showLyricsError: Boolean,
    showCategoryError: Boolean,
    duplicateMessage: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Title",
                style = MaterialTheme.typography.titleMedium,
                color = EaglyricColors.InkCharcoal,
                modifier = Modifier.semantics { heading() }
            )
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                isError = showTitleError,
                placeholder = {
                    Text(
                        text = "Salamat Panginoon",
                        color = EaglyricColors.InkMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = EaglyricColors.SurfaceWhite,
                    unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                    errorContainerColor = EaglyricColors.SurfaceWhite,
                    focusedBorderColor = EaglyricColors.InkCharcoal,
                    unfocusedBorderColor = EaglyricColors.BorderHairline,
                    errorBorderColor = EaglyricColors.DangerInk,
                    focusedTextColor = EaglyricColors.InkCharcoal,
                    unfocusedTextColor = EaglyricColors.InkCharcoal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Song title" }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Author",
                    style = MaterialTheme.typography.titleMedium,
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = EaglyricColors.InkMuted
                )
            }
            OutlinedTextField(
                value = author,
                onValueChange = onAuthorChange,
                placeholder = {
                    Text(
                        text = "e.g., Musikatha, Hillsong Worship",
                        color = EaglyricColors.InkMuted
                    )
                },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Song author (optional)" }
            )
        }

        // Single place to pick the song's category (mood + language)
        CompactInlineCategoryRow(
            selectedMood = selectedMood,
            selectedLanguage = selectedLanguage,
            showError = showCategoryError,
            onSelectMood = onSelectMood,
            onSelectLanguage = onSelectLanguage
        )

        AnimatedVisibility(
            visible = duplicateMessage != null,
            enter = expandVertically() + fadeIn(tween(EaglyricMotion.SMALL_MS)),
            exit = shrinkVertically() + fadeOut(tween(EaglyricMotion.MICRO_MS))
        ) {
            if (duplicateMessage != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EaglyricColors.DangerBg,
                    border = BorderStroke(1.dp, EaglyricColors.DangerBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = duplicateMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = EaglyricColors.DangerInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Lyrics",
            style = MaterialTheme.typography.titleMedium,
            color = EaglyricColors.InkCharcoal,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Paste the whole song here. Blank lines split slides automatically, and tags like [Chorus] or Koro: become section labels.",
            style = MaterialTheme.typography.bodyMedium,
            color = EaglyricColors.InkMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        OutlinedTextField(
            value = rawLyrics,
            onValueChange = onRawLyricsChange,
            isError = showLyricsError,
            placeholder = {
                Text(
                    text = "[Verse 1]\nIkaw ay mabuti bawat sandali\n\n[Chorus]\nSalamat Panginoon sa kabutihan Mo",
                    color = EaglyricColors.InkMuted
                )
            },
            minLines = 7,
            maxLines = 14,
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = EaglyricColors.SurfaceWhite,
                unfocusedContainerColor = EaglyricColors.SurfaceWhite,
                errorContainerColor = EaglyricColors.SurfaceWhite,
                focusedBorderColor = EaglyricColors.InkCharcoal,
                unfocusedBorderColor = EaglyricColors.BorderHairline,
                errorBorderColor = EaglyricColors.DangerInk,
                focusedTextColor = EaglyricColors.InkCharcoal,
                unfocusedTextColor = EaglyricColors.InkCharcoal
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Song lyrics" }
        )
    }
}

@Composable
private fun SlidesPreviewHeaderAndStrip(
    slides: List<LyricSlide>,
    onEditSlide: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(
                text = "Slides preview",
                style = MaterialTheme.typography.titleMedium,
                color = EaglyricColors.InkCharcoal,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Tap any section tag to rename it",
                style = MaterialTheme.typography.labelSmall,
                color = EaglyricColors.InkMuted
            )
        }
        if (slides.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slides.forEachIndexed { index, slide ->
                    Surface(
                        onClick = { onEditSlide(index) },
                        shape = RoundedCornerShape(8.dp),
                        color = EaglyricColors.SurfaceWhite,
                        border = BorderStroke(1.dp, EaglyricColors.BorderStrong),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${index + 1}. ${slide.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EaglyricColors.InkCharcoal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParsedSlidePreviewCard(
    index: Int,
    slide: LyricSlide,
    onEditLabel: () -> Unit,
    modifier: Modifier = Modifier
) {
    HairlineCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onEditLabel,
                shape = RoundedCornerShape(6.dp),
                color = EaglyricColors.CanvasWarm,
                border = BorderStroke(1.dp, EaglyricColors.BorderStrong)
            ) {
                Text(
                    text = slide.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = EaglyricColors.InkCharcoal,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(
                text = (index + 1).toString(),
                style = MaterialTheme.typography.labelMedium,
                color = EaglyricColors.InkMuted
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = slide.lines,
            style = MaterialTheme.typography.bodyLarge,
            color = EaglyricColors.InkCharcoal
        )
    }
}

@Composable
private fun CompactInlineCategoryRow(
    selectedMood: SongMood?,
    selectedLanguage: SongLanguage?,
    showError: Boolean,
    onSelectMood: (SongMood) -> Unit,
    onSelectLanguage: (SongLanguage) -> Unit
) {
    var moodMenuOpen by rememberSaveable { mutableStateOf(value = false) }
    var languageMenuOpen by rememberSaveable { mutableStateOf(value = false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Category",
            style = MaterialTheme.typography.labelLarge,
            color = if (showError) EaglyricColors.DangerInk else EaglyricColors.InkMuted
        )

        Spacer(modifier = Modifier.width(4.dp))

        Box {
            val moodBg = when (selectedMood) {
                SongMood.JOYFUL -> EaglyricColors.JoyfulBg
                SongMood.SOLEMN -> EaglyricColors.SolemnBg
                null -> EaglyricColors.SurfaceWhite
            }
            val moodBorder = when {
                showError && selectedMood == null -> EaglyricColors.DangerInk
                selectedMood == SongMood.JOYFUL -> EaglyricColors.JoyfulBorder
                selectedMood == SongMood.SOLEMN -> EaglyricColors.SolemnBorder
                else -> EaglyricColors.BorderStrong
            }
            val moodInk = when (selectedMood) {
                SongMood.JOYFUL -> EaglyricColors.JoyfulInk
                SongMood.SOLEMN -> EaglyricColors.SolemnInk
                null -> EaglyricColors.InkCharcoal
            }

            Surface(
                onClick = { moodMenuOpen = true },
                shape = RoundedCornerShape(8.dp),
                color = moodBg,
                border = BorderStroke(1.dp, moodBorder),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .semantics {
                        contentDescription = selectedMood?.let { "Mood: ${it.displayName}" } ?: "Select mood"
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedMood?.displayName ?: "Mood",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = moodInk
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = moodInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = moodMenuOpen,
                onDismissRequest = { moodMenuOpen = false },
                containerColor = EaglyricColors.SurfaceWhite
            ) {
                SongMood.entries.forEach { mood ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = mood.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EaglyricColors.InkCharcoal
                            )
                        },
                        trailingIcon = if (selectedMood == mood) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = EaglyricColors.InkCharcoal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectMood(mood)
                            moodMenuOpen = false
                        }
                    )
                }
            }
        }

        Box {
            val hasLang = selectedLanguage != null
            val langBorder = if (showError && !hasLang) {
                EaglyricColors.DangerInk
            } else {
                EaglyricColors.BorderStrong
            }
            Surface(
                onClick = { languageMenuOpen = true },
                shape = RoundedCornerShape(8.dp),
                color = if (hasLang) EaglyricColors.SurfaceMuted else EaglyricColors.SurfaceWhite,
                border = BorderStroke(1.dp, langBorder),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .semantics {
                        contentDescription = selectedLanguage?.let { "Language: ${it.displayName}" } ?: "Select language"
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedLanguage?.displayName ?: "Language",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = EaglyricColors.InkCharcoal
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = EaglyricColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = languageMenuOpen,
                onDismissRequest = { languageMenuOpen = false },
                containerColor = EaglyricColors.SurfaceWhite
            ) {
                SongLanguage.entries.forEach { language ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = language.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = EaglyricColors.InkCharcoal
                            )
                        },
                        trailingIcon = if (selectedLanguage == language) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = EaglyricColors.InkCharcoal,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectLanguage(language)
                            languageMenuOpen = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabelPickerSheet(
    currentLabel: String,
    onSelectLabel: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Rename section",
            style = MaterialTheme.typography.titleLarge,
            color = EaglyricColors.InkCharcoal,
            modifier = Modifier.semantics { heading() }
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabels.PRESETS.chunked(3).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val isSelected = preset.equals(currentLabel, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) EaglyricColors.InkCharcoal else EaglyricColors.CanvasWarm
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) EaglyricColors.InkCharcoal else EaglyricColors.BorderHairline,
                                    RoundedCornerShape(8.dp)
                                )
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                                .clickable { onSelectLabel(preset) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) EaglyricColors.SurfaceWhite else EaglyricColors.InkCharcoal
                            )
                        }
                    }
                    repeat(3 - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun AddSongScreenPreview() {
    EaglyricTheme {
        AddSongScreen(
            isAdmin = true,
            onBack = {},
            onSaveSong = { _, _, _, _, _, _ -> }
        )
    }
}
