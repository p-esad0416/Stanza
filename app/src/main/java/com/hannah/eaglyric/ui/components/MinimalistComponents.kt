package com.hannah.eaglyric.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hannah.eaglyric.model.SongLanguage
import com.hannah.eaglyric.model.SongMood
import com.hannah.eaglyric.ui.theme.EaglyricColors
import com.hannah.eaglyric.ui.theme.EaglyricMotion
import com.hannah.eaglyric.ui.theme.rememberReducedMotion

@Composable
fun HairlineCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = EaglyricColors.SurfaceWhite,
    borderColor: Color = EaglyricColors.BorderHairline,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(width = 1.dp, color = borderColor, shape = shape)
        .let {
            if (onClick != null) {
                it.clickable(role = Role.Button, onClick = onClick)
            } else {
                it
            }
        }
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun MoodPill(
    mood: SongMood,
    modifier: Modifier = Modifier
) {
    val (bg, ink, border) = when (mood) {
        SongMood.JOYFUL -> Triple(
            EaglyricColors.JoyfulBg,
            EaglyricColors.JoyfulInk,
            EaglyricColors.JoyfulBorder
        )
        SongMood.SOLEMN -> Triple(
            EaglyricColors.SolemnBg,
            EaglyricColors.SolemnInk,
            EaglyricColors.SolemnBorder
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = mood.displayName,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = ink
        )
    }
}

@Composable
fun LanguageTag(
    language: SongLanguage,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EaglyricColors.SurfaceMuted)
            .border(1.dp, EaglyricColors.BorderHairline, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = language.displayName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = EaglyricColors.InkSecondary
        )
    }
}

@Composable
fun KeycapBadge(
    keyText: String,
    modifier: Modifier = Modifier,
    darkMode: Boolean = false
) {
    val bg = if (darkMode) EaglyricColors.StageSurfaceElevated else EaglyricColors.CanvasWarm
    val border = if (darkMode) EaglyricColors.StageBorder else EaglyricColors.BorderStrong
    val ink = if (darkMode) EaglyricColors.StageInkPrimary else EaglyricColors.InkCharcoal

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = keyText,
            style = MaterialTheme.typography.labelMedium,
            color = ink
        )
    }
}

@Composable
fun EditorialFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chipScale"
    )

    val bg by animateColorAsState(
        targetValue = if (selected) EaglyricColors.InkCharcoal else EaglyricColors.SurfaceWhite,
        animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) EaglyricColors.SurfaceWhite else EaglyricColors.InkSecondary,
        animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing),
        label = "chipFg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) EaglyricColors.InkCharcoal else EaglyricColors.BorderHairline,
        animationSpec = tween(EaglyricMotion.SMALL_MS, easing = EaglyricMotion.GlideOutEasing),
        label = "chipBorder"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 36.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = fg
            )
        }
    }
}

@Composable
fun PrimaryInkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btnScale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(8.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = EaglyricColors.InkCharcoal,
            contentColor = EaglyricColors.SurfaceWhite,
            disabledContainerColor = EaglyricColors.BorderStrong,
            disabledContentColor = EaglyricColors.InkMuted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun SecondaryHairlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = EaglyricColors.InkCharcoal,
    borderColor: Color = EaglyricColors.BorderStrong,
    backgroundColor: Color = EaglyricColors.SurfaceWhite
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "secondaryBtnScale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
