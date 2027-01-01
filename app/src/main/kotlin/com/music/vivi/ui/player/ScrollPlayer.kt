package com.music.vivi.ui.player

import com.music.vivi.constants.ShowLyricsTitleKey
import com.music.vivi.ui.component.Lyrics
import com.music.vivi.utils.rememberPreference
import androidx.compose.runtime.mutableLongStateOf
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.innertube.YouTube
import com.music.innertube.models.ArtistItem
import com.music.innertube.pages.ArtistPage
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.LyricsScreenStyle
import com.music.vivi.constants.LyricsScreenStyleKey
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.db.entities.LyricsEntity
import com.music.vivi.lyrics.HindiRomanizer
import com.music.vivi.lyrics.LyricsEntry
import com.music.vivi.lyrics.LyricsUtils
import com.music.vivi.models.MediaMetadata
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.BottomSheetState
import com.music.vivi.ui.component.LocalBottomSheetPageState
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.menu.LyricsMenu
import com.music.vivi.ui.utils.ShowOffsetDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CardShape = RoundedCornerShape(16.dp)
private val CardColor = Color(0xFF1C1C1C)

private fun formatTime(ms: Long): String {
    val s = (ms.coerceAtLeast(0L)) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

/** Artwork ka gehra rang, lyrics card aur screen ke liye. */
@Composable
private fun rememberArtworkColor(url: String?): Color {
    val context = LocalContext.current
    var color by remember { mutableStateOf(Color(0xFF333333)) }
    LaunchedEffect(url) {
        if (url == null) return@LaunchedEffect
        val rgb = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(128, 128)
                    .allowHardware(false)
                    .build()
                val bitmap = context.imageLoader.execute(request).image?.toBitmap()
                bitmap?.let {
                    val palette = Palette.from(it).generate()
                    (palette.darkVibrantSwatch ?: palette.vibrantSwatch ?: palette.dominantSwatch)?.rgb
                }
            }.getOrNull()
        }
        // White text padha ja sake isliye thoda dark
        if (rgb != null) color = lerp(Color(rgb), Color.Black, 0.25f)
    }
    val smooth by animateColorAsState(color, tween(800), label = "artworkColor")
    return smooth
}

private data class PlayerLyrics(
    val loading: Boolean,
    val synced: Boolean,
    val lines: List<LyricsEntry>,
)

@Composable
private fun rememberPlayerLyrics(): PlayerLyrics {
    val playerConnection = LocalPlayerConnection.current ?: return PlayerLyrics(false, false, emptyList())
    val entity by playerConnection.currentLyrics.collectAsState(initial = null)
    return remember(entity) {
        val text = entity?.lyrics?.trim()?.let { HindiRomanizer.romanize(it) }
        when {
            text == null -> PlayerLyrics(true, false, emptyList())
            text.isBlank() || text == LyricsEntity.LYRICS_NOT_FOUND -> PlayerLyrics(false, false, emptyList())
            text.startsWith("[") -> PlayerLyrics(
                false, true, LyricsUtils.parseLyrics(text).filter { it.text.isNotBlank() }
            )
            else -> PlayerLyrics(
                false, false, LyricsUtils.removeCredits(text.lines().filter { it.isNotBlank() }) { it }.map { LyricsEntry(0L, it) }
            )
        }
    }
}

@Composable
private fun rememberCurrentLine(lyrics: PlayerLyrics, positionProvider: () -> Long): Int {
    val playerConnection = LocalPlayerConnection.current ?: return -1
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val position by rememberUpdatedState(positionProvider)
    val offset by rememberUpdatedState(currentSong?.song?.lyricsOffset ?: 0)
    val index by remember(lyrics) {
        derivedStateOf {
            if (lyrics.synced) LyricsUtils.findCurrentLineIndex(lyrics.lines, position() + offset) else -1
        }
    }
    return index
}

/**
 * Player ko ek page banata hai jiske neeche scroll karke cards aate hain.
 * [enabled] false ho to [content] pehle jaisa hi dikhta hai.
 */
@Composable
fun ScrollPlayerContainer(
    enabled: Boolean,
    scrollEnabled: Boolean,
    sheetState: BottomSheetState,
    mediaMetadata: MediaMetadata?,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    navController: NavController,
    onShowLyrics: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scrollState = rememberScrollState()
    val nestedScroll = remember(sheetState) { sheetState.preUpPostDownNestedScrollConnection }

    LaunchedEffect(scrollEnabled, sheetState.isExpanded) {
        if (!scrollEnabled || !sheetState.isExpanded) scrollState.scrollTo(0)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Thoda sa agla card neeche se dikhta rahe
        val pageHeight = if (enabled) maxHeight - 24.dp else maxHeight
        val pageHeightPx = with(LocalDensity.current) { pageHeight.toPx() }

        Column(
            modifier = if (enabled) {
                Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScroll)
                    .verticalScroll(scrollState, enabled = scrollEnabled)
            } else {
                Modifier.fillMaxSize()
            }
        ) {
            Box(Modifier.fillMaxWidth().height(pageHeight)) { content() }

            if (enabled && scrollEnabled && mediaMetadata != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    LyricsPreviewCard(mediaMetadata, positionProvider, onShowLyrics)
                    ArtistCards(mediaMetadata, sheetState, navController)
                }
            }
        }

        if (enabled) {
            val showHeader by remember(pageHeightPx) {
                derivedStateOf { scrollState.value > pageHeightPx * 0.8f }
            }
            AnimatedVisibility(visible = showHeader, enter = fadeIn(), exit = fadeOut()) {
                if (mediaMetadata != null) {
                    StickyHeader(mediaMetadata, positionProvider, durationProvider)
                }
            }
        }
    }
}

@Composable
private fun StickyHeader(
    metadata: MediaMetadata,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val liked = currentSong?.song?.liked == true
    val background = rememberArtworkColor(metadata.thumbnailUrl)

    Column(
        Modifier
            .fillMaxWidth()
            .background(lerp(background, Color.Black, 0.4f))
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp)
        ) {
            Text(
                text = metadata.title + " \u2022 " + metadata.artists.joinToString { it.name },
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = playerConnection::toggleLike) {
                Icon(
                    painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = "Like",
                    tint = Color.White
                )
            }
            IconButton(onClick = { playerConnection.togglePlayPause() }) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                    contentDescription = "Play or pause",
                    tint = Color.White
                )
            }
        }
        LinearProgressIndicator(
            progress = {
                val duration = durationProvider()
                if (duration > 0) (positionProvider().toFloat() / duration).coerceIn(0f, 1f) else 0f
            },
            color = Color.White,
            trackColor = Color.Transparent,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(2.dp)
        )
    }
}

@Composable
private fun LyricsPreviewCard(
    metadata: MediaMetadata,
    positionProvider: () -> Long,
    onShowLyrics: () -> Unit,
) {
    val lyrics = rememberPlayerLyrics()
    if (lyrics.loading) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(rememberArtworkColor(metadata.thumbnailUrl))
                .padding(16.dp)
        ) {
            Text("Lyrics preview", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Loading\u2026", color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)
        }
        return
    }
    if (lyrics.lines.isEmpty()) return
    val current = rememberCurrentLine(lyrics, positionProvider)
    val start = (current - 4).coerceIn(0, (lyrics.lines.size - 5).coerceAtLeast(0))
    val color = rememberArtworkColor(metadata.thumbnailUrl)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(color)
            .clickable(onClick = onShowLyrics)
            .padding(16.dp)
    ) {
        Text("Lyrics preview", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        lyrics.lines.drop(start).take(5).forEachIndexed { i, line ->
            val active = start + i == current
            Text(
                text = line.text,
                color = if (active) Color.White else Color.White.copy(alpha = 0.65f),
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }
        PillButton("Show lyrics", filled = true, onClick = onShowLyrics)
    }
}

@Composable
private fun PillButton(text: String, filled: Boolean = false, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (filled) Color.Black else Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp)
    )
}

@Composable
private fun ArtistCards(
    metadata: MediaMetadata,
    sheetState: BottomSheetState,
    navController: NavController,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val artist = metadata.artists.firstOrNull { it.id != null } ?: return
    val artistId = artist.id ?: return

    val page by produceState<ArtistPage?>(initialValue = null, artistId) {
        value = null
        value = withContext(Dispatchers.IO) { YouTube.artist(artistId).getOrNull() }
    }
    val artistPage = page ?: return
    val saved by remember(artistId) { database.artist(artistId) }.collectAsState(initial = null)
    val following = saved?.artist?.bookmarkedAt != null
    var expanded by remember(artistId) { mutableStateOf(false) }

    val openArtist = {
        navController.navigate("artist/$artistId")
        sheetState.collapseSoft()
    }

    // About the artist
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardColor)
    ) {
        Box(Modifier.fillMaxWidth().height(240.dp).clickable { openArtist() }) {
            AsyncImage(
                model = artistPage.artist.thumbnail,
                contentDescription = artistPage.artist.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                "About the artist",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(artistPage.artist.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    val listeners = artistPage.monthlyListenerCount ?: artistPage.subscriberCountText
                    if (listeners != null) {
                        Text(listeners, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
                PillButton(if (following) "Following" else "Follow") {
                    val entity = saved?.artist
                    database.query {
                        if (entity != null) {
                            update(entity.toggleLike())
                        } else {
                            insert(
                                ArtistEntity(
                                    id = artistId,
                                    name = artistPage.artist.title,
                                    thumbnailUrl = artistPage.artist.thumbnail,
                                    channelId = artistPage.artist.channelId,
                                ).toggleLike()
                            )
                        }
                    }
                }
            }
            artistPage.description?.let {
                Text(
                    text = it,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { expanded = !expanded }
                )
            }
        }
    }

    // Explore artist
    val similar = artistPage.sections
        .flatMap { it.items }
        .filterIsInstance<ArtistItem>()
        .firstOrNull()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardColor)
            .padding(12.dp)
    ) {
        Text(
            "Explore ${artistPage.artist.title}",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ExploreTile("Songs by ${artistPage.artist.title}", artistPage.artist.thumbnail) { openArtist() }
            ExploreTile(
                "Similar to ${artistPage.artist.title}",
                similar?.thumbnail ?: artistPage.artist.thumbnail
            ) {
                val radio = similar?.radioEndpoint ?: artistPage.artist.radioEndpoint
                if (radio != null) playerConnection.playQueue(YouTubeQueue(radio)) else openArtist()
            }
            ExploreTile("Similar to ${metadata.title}", metadata.thumbnailUrl) {
                playerConnection.startRadioSeamlessly()
            }
        }
    }
}

@Composable
private fun RowScope.ExploreTile(label: String, image: String?, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .aspectRatio(0.56f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
        Text(
            label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
        )
    }
}

@Composable
fun FullLyricsScreen(
    mediaMetadata: MediaMetadata,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val view = LocalView.current
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val lyrics = rememberPlayerLyrics()
    val current = rememberCurrentLine(lyrics, positionProvider)
    val color = rememberArtworkColor(mediaMetadata.thumbnailUrl)
    val listState = rememberLazyListState()
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    val style by rememberEnumPreference(LyricsScreenStyleKey, LyricsScreenStyle.M3E)

    val showTitle by rememberPreference(ShowLyricsTitleKey, false)

    BackHandler(onBack = onDismiss)

    // Lyrics khuli ho to screen band na ho
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    LaunchedEffect(mediaMetadata.id) { listState.scrollToItem(0) }
    Box(Modifier.fillMaxSize().background(color)) {
    Column(
        Modifier
            .fillMaxSize()
            // neeche wale player tak touch na jaye
            .pointerInput(Unit) { detectVerticalDragGestures { change, _ -> change.consume() } }
            .systemBarsPadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDismiss) {
                Icon(painterResource(R.drawable.expand_more), "Close", tint = Color.White)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (showTitle) {
                Text(
                    mediaMetadata.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    mediaMetadata.artists.joinToString { it.name },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                }
            }
            IconButton(onClick = {
                menuState.show {
                    LyricsMenu(
                        lyricsProvider = { currentLyrics },
                        songProvider = { currentSong?.song },
                        mediaMetadataProvider = { mediaMetadata },
                        onDismiss = menuState::dismiss,
                        onShowOffsetDialog = {
                            bottomSheetPageState.show {
                                ShowOffsetDialog(songProvider = { currentSong?.song })
                            }
                        },
                    )
                }
            }) {
                Icon(painterResource(R.drawable.more_vert), "Lyrics options", tint = Color.White)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                style == LyricsScreenStyle.M3E -> Lyrics(
                    sliderPositionProvider = { dragPosition?.toLong() },
                    modifier = Modifier.padding(horizontal = 12.dp),
                    showLyrics = true
                )
                lyrics.loading -> Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    listOf(0.7f, 0.85f, 0.6f, 0.7f, 0.85f, 0.6f).forEach {
                        Box(
                            Modifier
                                .fillMaxWidth(it)
                                .height(20.dp)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                    }
                }
                lyrics.lines.isEmpty() -> Text(
                    "Lyrics not found",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
                lyrics.synced -> StyledLyrics(
                    style = style,
                    lines = lyrics.lines,
                    current = current,
                    positionProvider = {
                        positionProvider() + (currentSong?.song?.lyricsOffset ?: 0)
                    },
                    onLineClick = { line ->
                        val offset = currentSong?.song?.lyricsOffset ?: 0
                        playerConnection.seekTo((line.time - offset).coerceAtLeast(0L))
                    }
                )
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(lyrics.lines) { _, line ->
                        Text(
                            text = line.text,
                            color = Color.White,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        val duration = durationProvider().coerceAtLeast(0L)
        val shown = dragPosition ?: positionProvider().toFloat()
        Column(Modifier.padding(horizontal = 16.dp)) {
            Slider(
                value = shown.coerceIn(0f, duration.toFloat()),
                valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                onValueChange = { dragPosition = it },
                onValueChangeFinished = {
                    dragPosition?.let { playerConnection.seekTo(it.toLong()) }
                    dragPosition = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                )
            )
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(formatTime(shown.toLong()), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                Text(formatTime(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }

        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { playerConnection.togglePlayPause() }
            ) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                    "Play or pause",
                    tint = Color.Black
                )
            }
            IconButton(
                modifier = Modifier.align(Alignment.CenterEnd),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=${mediaMetadata.id}")
                    }
                    context.startActivity(Intent.createChooser(intent, null))
                }
            ) {
                Icon(painterResource(R.drawable.share), "Share", tint = Color.White)
            }
        }
    }
    }
}

/** Ek badi line beech me, aage-peeche ki lines dhundhli. */
@Composable
internal fun SpotlightLyrics(
    lines: List<LyricsEntry>,
    current: Int,
    positionProvider: () -> Long,
    onLineClick: (LyricsEntry) -> Unit,
) {
    AnimatedContent(
        targetState = current,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(tween(350)) { direction * it / 4 } + fadeIn(tween(350))) togetherWith
                (slideOutVertically(tween(350)) { -direction * it / 4 } + fadeOut(tween(200)))
        },
        label = "spotlightLyrics",
        modifier = Modifier.fillMaxSize()
    ) { index ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
        ) {
            SideLine(lines.getOrNull(index - 1), onLineClick)
            val line = lines.getOrNull(index)
            if (line == null) {
                Text("\u266A", color = Color.White, fontSize = 48.sp)
            } else {
                ActiveLine(line, positionProvider)
            }
            SideLine(lines.getOrNull(index + 1), onLineClick)
        }
    }
}

@Composable
private fun SideLine(line: LyricsEntry?, onClick: (LyricsEntry) -> Unit) {
    if (line == null) {
        Spacer(Modifier.height(24.dp))
        return
    }
    // blur Android 12+ pe dikhta hai, purane phone pe sirf halki line
    Text(
        text = line.text,
        color = Color.White.copy(alpha = 0.4f),
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(line) }
            .blur(1.5.dp)
    )
}

@Composable
private fun ActiveLine(line: LyricsEntry, positionProvider: () -> Long) {
    val words = line.words
    // sirf tab recompose ho jab naya word shuru ho
    val position by rememberUpdatedState(positionProvider)
    val sung by remember(line) {
        derivedStateOf {
            words?.count { (it.startTime * 1000).toLong() <= position() } ?: 0
        }
    }
    val text = buildAnnotatedString {
        if (words.isNullOrEmpty()) {
            append(line.text)
        } else {
            words.forEachIndexed { i, word ->
                val alpha = if (i < sung) 1f else 0.35f
                withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) { append(word.text) }
                if (i < words.lastIndex) append(" ")
            }
        }
    }
    val size = when {
        line.text.length > 70 -> 28.sp
        line.text.length > 40 -> 34.sp
        else -> 40.sp
    }
    Text(
        text = text,
        color = Color.White,
        fontSize = size,
        lineHeight = size * 1.25f,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Baaki players me bhi Apple / Spotlight style; M3E ya bina timing wali lyrics me purana view. */
@Composable
internal fun StyledOrDefaultLyrics(default: @Composable () -> Unit) {
    val style by rememberEnumPreference(LyricsScreenStyleKey, LyricsScreenStyle.M3E)
    if (style == LyricsScreenStyle.M3E) return default()
    val playerConnection = LocalPlayerConnection.current ?: return
    val lyrics = rememberPlayerLyrics()
    if (!lyrics.synced || lyrics.lines.isEmpty()) return default()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val offset = currentSong?.song?.lyricsOffset ?: 0
    var position by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            position = playerConnection.player.currentPosition
            kotlinx.coroutines.delay(50)
        }
    }
    val current = rememberCurrentLine(lyrics) { position }
    StyledLyrics(
        style = style,
        lines = lyrics.lines,
        current = current,
        positionProvider = { position + offset },
        onLineClick = { line -> playerConnection.seekTo((line.time - offset).coerceAtLeast(0L)) }
    )
}
