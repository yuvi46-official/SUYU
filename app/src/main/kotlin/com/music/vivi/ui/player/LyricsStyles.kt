/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.player

import com.music.vivi.constants.LyricsClickKey
import com.music.vivi.constants.LyricsScrollKey
import com.music.vivi.constants.LyricsTextPositionKey
import com.music.vivi.ui.screens.settings.LyricsPosition
import com.music.vivi.utils.rememberPreference
import com.music.vivi.utils.rememberEnumPreference
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.vivi.constants.LyricsScreenStyle
import com.music.vivi.lyrics.LyricsEntry
import kotlin.math.abs

/** Synced lyrics ko chune hue style me dikhata hai. */
@Composable
fun StyledLyrics(
    style: LyricsScreenStyle,
    lines: List<LyricsEntry>,
    current: Int,
    positionProvider: () -> Long,
    onLineClick: (LyricsEntry) -> Unit,
) {
    // "Lyrics tap" setting in styles par bhi lagti hai
    val tapToSeek by rememberPreference(LyricsClickKey, true)
    val onTap: (LyricsEntry) -> Unit = { if (tapToSeek) onLineClick(it) }
    when (style) {
        LyricsScreenStyle.M3E -> Unit
        LyricsScreenStyle.APPLE -> AppleLyrics(lines, current, positionProvider, onTap)
        LyricsScreenStyle.SPOTLIGHT -> SpotlightLyrics(lines, current, positionProvider, onTap)
    }
}

/** Apple Music jaisa: baayi taraf badi lines, chalu line upar, baaki dhundhli. */
@Composable
private fun AppleLyrics(
    lines: List<LyricsEntry>,
    current: Int,
    positionProvider: () -> Long,
    onLineClick: (LyricsEntry) -> Unit,
) {
    val state = rememberLazyListState()
    val autoScroll by rememberPreference(LyricsScrollKey, true)
    val position by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.LEFT)
    val align = when (position) {
        LyricsPosition.LEFT -> TextAlign.Start
        LyricsPosition.CENTER -> TextAlign.Center
        LyricsPosition.RIGHT -> TextAlign.End
    }
    val pivot = when (position) {
        LyricsPosition.LEFT -> 0f
        LyricsPosition.CENTER -> 0.5f
        LyricsPosition.RIGHT -> 1f
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val top = maxHeight * 0.18f
        LaunchedEffect(current, lines, autoScroll) {
            if (!autoScroll || state.isScrollInProgress) return@LaunchedEffect
            val target = current.coerceAtLeast(0)
            val item = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
            // paas ki line smooth khiskao, door ki line par seedha jao
            if (item != null) {
                state.animateScrollBy(item.offset.toFloat(), tween(600))
            } else {
                state.animateScrollToItem(target)
            }
        }
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = top, bottom = maxHeight - top),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(lines) { index, line ->
                val active = index == current
                val distance = abs(index - current)
                val scale by animateFloatAsState(if (active) 1f else 0.94f, tween(400), label = "appleScale")
                AppleLine(
                    line = line,
                    active = active,
                    positionProvider = positionProvider,
                    align = align,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(pivot, 0.5f)
                        }
                        // blur Android 12+ pe dikhta hai
                        .blur(if (active || state.isScrollInProgress) 0.dp else distance.coerceAtMost(4).dp)
                        .clickable { onLineClick(line) }
                )
            }
        }
    }
}

@Composable
private fun AppleLine(
    line: LyricsEntry,
    active: Boolean,
    positionProvider: () -> Long,
    align: TextAlign,
    modifier: Modifier,
) {
    val words = line.words
    val position by rememberUpdatedState(positionProvider)
    // sirf chalu line, aur sirf naya word shuru hone par recompose ho
    val sung by remember(line, active) {
        derivedStateOf {
            if (active) words?.count { (it.startTime * 1000).toLong() <= position() } ?: 0 else 0
        }
    }
    val text = buildAnnotatedString {
        if (!active || words.isNullOrEmpty()) {
            append(line.text)
        } else {
            words.forEachIndexed { i, word ->
                val alpha = if (i < sung) 1f else 0.4f
                withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) { append(word.text) }
                if (i < words.lastIndex) append(" ")
            }
        }
    }
    Text(
        text = text,
        color = Color.White.copy(alpha = if (active) 1f else 0.4f),
        fontSize = 30.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = align,
        modifier = modifier
    )
}
