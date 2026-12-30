package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.appPreferences

/**
 * 左栏占比。横屏、竖屏各记一份，所有分栏页面共用；0 表示使用默认宽度。
 */
object SplitRatio {
    private var loaded = false
    private var portrait by mutableFloatStateOf(0f)
    private var landscape by mutableFloatStateOf(0f)

    fun get(context: Context, isPortrait: Boolean): Float {
        if (!loaded) {
            loaded = true
            portrait = context.appPreferences.splitRatioPortrait
            landscape = context.appPreferences.splitRatioLandscape
        }
        return if (isPortrait) portrait else landscape
    }

    fun set(context: Context, isPortrait: Boolean, value: Float) {
        if (isPortrait) {
            portrait = value
            context.appPreferences.splitRatioPortrait = value
        } else {
            landscape = value
            context.appPreferences.splitRatioLandscape = value
        }
    }
}

/**
 * 中缝拖动手柄：拖动时只移动一条预览线，松手才真正改变宽度，
 * 避免两侧列表逐帧重新测量。双击恢复默认宽度。
 */
@Composable
fun BoxScope.SplitDragHandle(
    leftWidth: Dp,
    totalWidth: Dp,
    onRatioChange: (Float) -> Unit,
) {
    val currentLeft by rememberUpdatedState(leftWidth)
    val currentTotal by rememberUpdatedState(totalWidth)
    val currentOnChange by rememberUpdatedState(onRatioChange)
    var dragging by remember { mutableStateOf(false) }
    var dragDp by remember { mutableFloatStateOf(0f) }

    val previewLeft = if (dragging) {
        WideScreenSplitDefaults.clampLeftWidth(leftWidth + dragDp.dp, totalWidth)
    } else {
        leftWidth
    }

    if (dragging) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = previewLeft - 1.dp)
                .width(2.dp)
                .fillMaxHeight()
                .background(ExtendedTheme.colors.primary)
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .align(Alignment.CenterStart)
            .offset(x = previewLeft - 12.dp)
            .size(width = 24.dp, height = 112.dp)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { currentOnChange(0f) })
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragDp = 0f
                        dragging = true
                    },
                    onDragCancel = { dragging = false },
                    onDragEnd = {
                        val target = WideScreenSplitDefaults.clampLeftWidth(
                            currentLeft + dragDp.dp,
                            currentTotal
                        )
                        dragging = false
                        currentOnChange(target / currentTotal)
                    },
                ) { change, amount ->
                    change.consume()
                    dragDp += amount / density
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 48.dp)
                .clip(RoundedCornerShape(100))
                .background(
                    if (dragging) ExtendedTheme.colors.primary
                    else ExtendedTheme.colors.textSecondary.copy(alpha = 0.45f)
                )
        )
    }
}
