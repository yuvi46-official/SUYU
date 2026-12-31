package com.music.vivi.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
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
    isPlaying: Boolean,
    artworkUrl: String?,
    onLineClick: (LyricsEntry) -> Unit,
) {
    when (style) {
        LyricsScreenStyle.SPOTLIGHT -> SpotlightLyrics(lines, current, positionProvider, onLineClick)
        LyricsScreenStyle.KARAOKE -> KaraokeLyrics(lines, current, positionProvider)
        LyricsScreenStyle.BUBBLES -> BubbleLyrics(lines, current, onLineClick)
        LyricsScreenStyle.WHEEL -> WheelLyrics(lines, current, onLineClick)
        LyricsScreenStyle.POSTER -> PosterLyrics(lines, current)
        LyricsScreenStyle.VINYL -> VinylLyrics(lines, current, isPlaying, artworkUrl)
        LyricsScreenStyle.CINEMA -> CinemaLyrics(lines, current)
    }
}

/** Cinema style ke liye dhundhla artwork. Chhoti image kheenchne se purane phone pe bhi blur dikhta hai. */
@Composable
fun CinemaBackdrop(artworkUrl: String?) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(artworkUrl).size(48, 48).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(24.dp)
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
    }
}

/** Line ka kitna hissa gaya ja chuka hai (0 se 1). */
private fun lineProgress(lines: List<LyricsEntry>, index: Int, position: Long): Float {
    val line = lines.getOrNull(index) ?: return 0f
    val words = line.words
    if (!words.isNullOrEmpty()) {
        val done = words.count { (it.startTime * 1000).toLong() <= position }
        return done.toFloat() / words.size
    }
    val end = lines.getOrNull(index + 1)?.time ?: (line.time + 4000L)
    val length = (end - line.time).coerceIn(1L, 8000L)
    return ((position - line.time).toFloat() / length).coerceIn(0f, 1f)
}

@Composable
private fun KaraokeLyrics(lines: List<LyricsEntry>, current: Int, positionProvider: () -> Long) {
    val position by rememberUpdatedState(positionProvider)
    val first = current.coerceAtLeast(0)
    // do lines: pehli gaayi ja rahi, doosri aane wali
    val line = lines.getOrNull(current)
    val chars by remember(line) {
        derivedStateOf {
            if (line == null) 0 else (lineProgress(lines, current, position()) * line.text.length).toInt()
        }
    }
    val next = if (current < 0) first else current + 1

    Column(
        verticalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
    ) {
        if (line == null) {
            Text("\u266A", color = Color.White, fontSize = 48.sp)
        } else {
            val filled = chars.coerceIn(0, line.text.length)
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFFFFD54F))) { append(line.text.take(filled)) }
                    withStyle(SpanStyle(color = Color.White)) { append(line.text.drop(filled)) }
                },
                fontSize = 32.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.fillMaxWidth()
            )
        }
        lines.getOrNull(next)?.let {
            Text(
                text = it.text,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 26.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FollowCurrentLine(state: LazyListState, current: Int, above: Int) {
    LaunchedEffect(current) {
        if (!state.isScrollInProgress) {
            state.animateScrollToItem((current - above).coerceAtLeast(0))
        }
    }
}

@Composable
private fun BubbleLyrics(lines: List<LyricsEntry>, current: Int, onLineClick: (LyricsEntry) -> Unit) {
    val state = rememberLazyListState()
    FollowCurrentLine(state, current, above = 3)

    LazyColumn(
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(lines) { i, line ->
            val active = i == current
            val left = i % 2 == 0
            Box(
                contentAlignment = if (left) Alignment.CenterStart else Alignment.CenterEnd,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = line.text,
                    color = if (active) Color.Black else Color.White,
                    fontSize = if (active) 20.sp else 16.sp,
                    lineHeight = if (active) 26.sp else 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .wrapContentWidth(if (left) Alignment.Start else Alignment.End)
                        .clip(
                            RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (left) 4.dp else 20.dp,
                                bottomEnd = if (left) 20.dp else 4.dp
                            )
                        )
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.16f))
                        .clickable { onLineClick(line) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun WheelLyrics(lines: List<LyricsEntry>, current: Int, onLineClick: (LyricsEntry) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val state = rememberLazyListState()
        // upar-neeche aadhi jagah, taaki current line beech me ruke
        val edge = (maxHeight / 2 - 40.dp).coerceAtLeast(0.dp)
        FollowCurrentLine(state, current, above = 0)

        LazyColumn(
            state = state,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = edge),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(lines) { i, line ->
                val distance = i - current.coerceAtLeast(0)
                Text(
                    text = line.text,
                    color = Color.White,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationX = (-distance * 20f).coerceIn(-70f, 70f)
                            val scale = (1.1f - abs(distance) * 0.12f).coerceAtLeast(0.6f)
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - abs(distance) * 0.28f).coerceAtLeast(0.12f)
                        }
                        .clickable { onLineClick(line) }
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PosterLyrics(lines: List<LyricsEntry>, current: Int) {
    AnimatedContent(
        targetState = current,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
        label = "posterLyrics",
        modifier = Modifier.fillMaxSize()
    ) { index ->
        val words = lines.getOrNull(index)?.text?.split(" ")?.filter { it.isNotBlank() }
            ?: listOf("\u266A")
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            words.chunked(if (words.size > 8) 2 else 1).forEachIndexed { row, group ->
                val big = row % 2 == 0
                Text(
                    text = group.joinToString(" ").let { if (big) it.uppercase() else it },
                    color = if (big) Color.White else Color.White.copy(alpha = 0.7f),
                    fontSize = if (big) 48.sp else 30.sp,
                    lineHeight = if (big) 54.sp else 36.sp,
                    fontWeight = if (big) FontWeight.Black else FontWeight.Medium,
                    fontStyle = if (big) FontStyle.Normal else FontStyle.Italic,
                    textAlign = when (row % 3) {
                        0 -> TextAlign.Start
                        1 -> TextAlign.Center
                        else -> TextAlign.End
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun VinylLyrics(
    lines: List<LyricsEntry>,
    current: Int,
    isPlaying: Boolean,
    artworkUrl: String?,
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // 8 second me ek chakkar
            angle = (angle + (now - last) / 1_000_000_000f * 45f) % 360f
            last = now
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f, fill = false)
                .sizeIn(maxWidth = 260.dp, maxHeight = 260.dp)
                .aspectRatio(1f)
                .graphicsLayer { rotationZ = angle }
                .clip(CircleShape)
                .background(Color(0xFF111111))
        ) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(0.66f).clip(CircleShape)
            )
            Box(Modifier.size(14.dp).clip(CircleShape).background(Color.Black))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = lines.getOrNull(current)?.text ?: "\u266A",
                color = Color.White,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = lines.getOrNull(current + 1)?.text.orEmpty(),
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 17.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CinemaLyrics(lines: List<LyricsEntry>, current: Int) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        AnimatedContent(
            targetState = current,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
            label = "cinemaLyrics"
        ) { index ->
            Text(
                text = lines.getOrNull(index)?.text ?: "\u266A",
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}
