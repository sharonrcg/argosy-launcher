package com.nendo.argosy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import com.nendo.argosy.R
import com.nendo.argosy.ui.theme.Dimens
import com.nendo.argosy.ui.util.clickableNoFocus

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toArgb(): Int = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
}

private fun Int.toHsv(): Hsv {
    val out = FloatArray(3)
    android.graphics.Color.colorToHSV(this, out)
    return Hsv(out[0], out[1], out[2])
}

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color =
    Color(Hsv(hue, saturation, value).toArgb())

/**
 * An inline touch colour picker: hue, saturation and brightness bars over [color]. Each drag
 * reports the resulting opaque ARGB through [onColorChange]. [onReset] is offered while
 * [isDefault] is false.
 */
@Composable
fun HsvColorPreference(
    title: String,
    color: Int,
    isDefault: Boolean,
    isFocused: Boolean,
    onColorChange: (Int) -> Unit,
    onReset: () -> Unit
) {
    var hsv by remember { mutableStateOf(color.toHsv()) }
    LaunchedEffect(color) {
        if (hsv.toArgb() != color) hsv = color.toHsv()
    }
    val update: (Hsv) -> Unit = { next ->
        hsv = next
        onColorChange(next.toArgb())
    }

    Column(modifier = preferenceModifier(isFocused)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = preferenceContentColor(isFocused),
                modifier = Modifier.weight(1f)
            )
            if (!isDefault) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.settings_builtin_background_color_reset),
                    tint = preferenceContentColor(isFocused),
                    modifier = Modifier
                        .size(Dimens.iconMd)
                        .clickableNoFocus { onReset() }
                )
            }
            Box(
                modifier = Modifier
                    .size(Dimens.iconMd)
                    .clip(CircleShape)
                    .background(Color(color))
                    .border(Dimens.borderMedium, MaterialTheme.colorScheme.outline, CircleShape)
            )
        }
        Box(modifier = Modifier.height(Dimens.spacingSm))
        GradientBar(
            brush = Brush.horizontalGradient((0..36).map { hsvColor(it * 10f, 1f, 1f) }),
            position = hsv.hue / 360f,
            onPositionChange = { update(hsv.copy(hue = it * 360f)) }
        )
        Box(modifier = Modifier.height(Dimens.spacingXs))
        GradientBar(
            brush = Brush.horizontalGradient(listOf(hsvColor(hsv.hue, 0f, 1f), hsvColor(hsv.hue, 1f, 1f))),
            position = hsv.saturation,
            onPositionChange = { update(hsv.copy(saturation = it)) }
        )
        Box(modifier = Modifier.height(Dimens.spacingXs))
        GradientBar(
            brush = Brush.horizontalGradient(listOf(Color.Black, hsvColor(hsv.hue, hsv.saturation, 1f))),
            position = hsv.value,
            onPositionChange = { update(hsv.copy(value = it)) }
        )
    }
}

@Composable
private fun GradientBar(
    brush: Brush,
    position: Float,
    onPositionChange: (Float) -> Unit
) {
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val latestChange by rememberUpdatedState(onPositionChange)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(Dimens.iconLg)
            .clip(RoundedCornerShape(Dimens.radiusSm))
            .background(brush)
            .onSizeChanged { barSize = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed } ?: continue
                        val width = barSize.width.toFloat()
                        if (width > 0f) {
                            latestChange((change.position.x / width).coerceIn(0f, 1f))
                            change.consume()
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(position.coerceIn(0f, 1f))
                .align(Alignment.CenterStart)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(Dimens.spacingMd, Dimens.iconLg)
                    .background(Color.White, RoundedCornerShape(Dimens.radiusSm))
                    .border(Dimens.borderMedium, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(Dimens.radiusSm))
            )
        }
    }
}
