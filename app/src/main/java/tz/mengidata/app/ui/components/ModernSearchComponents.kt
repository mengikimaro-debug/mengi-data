package tz.mengidata.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tz.mengidata.app.system.LocalDevicePerformance
import tz.mengidata.app.ui.theme.LocalMengiColors

/**
 * Modern sculpted pill search capsule (replaces boxy legacy OutlinedTextField search inputs).
 * Features focus-reactive elevation/border, tinted leading icon badge, optional live match count
 * pill, and accessible 48.dp clear button.
 */
@Composable
fun ModernSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    clearContentDescription: String = "Clear search",
    accentColor: Color = MaterialTheme.colorScheme.primary,
    matchCount: Int? = null,
    focusRequester: FocusRequester? = null,
    onSearchAction: (() -> Unit)? = null
) {
    val colors = LocalMengiColors.current
    val perf = LocalDevicePerformance.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    val activeHighlight = isFocused || value.isNotEmpty()
    val effectiveAccent = if (colors.isDark && accentColor == MaterialTheme.colorScheme.primary) {
        MaterialTheme.colorScheme.primary
    } else {
        accentColor
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            isFocused -> MaterialTheme.colorScheme.surface
            colors.isDark -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f)
        },
        animationSpec = tween(180),
        label = "modern_search_bg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> effectiveAccent.copy(alpha = if (colors.isDark) 0.72f else 0.65f)
            value.isNotEmpty() -> effectiveAccent.copy(alpha = 0.40f)
            else -> colors.cardBorder.copy(alpha = if (colors.isDark) 0.90f else 0.85f)
        },
        animationSpec = tween(180),
        label = "modern_search_border"
    )

    val badgeBg by animateColorAsState(
        targetValue = if (activeHighlight) {
            effectiveAccent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (colors.isDark) 0.75f else 0.70f)
        },
        animationSpec = tween(180),
        label = "modern_search_icon_bg"
    )

    val iconTint by animateColorAsState(
        targetValue = if (activeHighlight) {
            effectiveAccent
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "modern_search_icon_tint"
    )

    val focusScale by animateFloatAsState(
        targetValue = if (isFocused && perf.animationScale > 0.01f) 1.01f else 1f,
        animationSpec = if (perf.animationScale <= 0.01f) snap() else MengiMotion.luxuryTabSpring(),
        label = "modern_search_focus_scale"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = when {
            isFocused && !colors.isDark -> 6.dp
            !colors.isDark -> 1.5.dp
            else -> 0.dp
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = focusScale
                scaleY = focusScale
            }
            .luxurySpecularTopEdge(
                cornerRadius = 22.dp,
                highlightAlpha = if (isFocused) 0.20f else 0.09f
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val fieldModifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
                    .let { base ->
                        if (focusRequester != null) base.focusRequester(focusRequester) else base
                    }
                    .let { base ->
                        if (inputTestTag != null) base.testTag(inputTestTag) else base
                    }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(effectiveAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSearchAction?.invoke()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = fieldModifier
                )
            }

            AnimatedVisibility(
                visible = value.isNotEmpty() && matchCount != null,
                enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.85f, animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.85f)
            ) {
                if (matchCount != null) {
                    Surface(
                        shape = CircleShape,
                        color = effectiveAccent.copy(alpha = if (colors.isDark) 0.20f else 0.12f),
                        border = BorderStroke(1.dp, effectiveAccent.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "$matchCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = effectiveAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.8f)
            ) {
                IconButton(
                    onClick = { onValueChange("") }
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = clearContentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
