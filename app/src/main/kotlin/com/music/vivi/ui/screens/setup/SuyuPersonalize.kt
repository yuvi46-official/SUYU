package com.music.vivi.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.models.ArtistItem
import com.music.vivi.LocalDatabase
import com.music.vivi.db.entities.ArtistEntity
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.painterResource
import com.music.vivi.R
import com.music.vivi.ui.theme.SuyuColors
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

private val Bg = SuyuColors.Bg
private val Accent = SuyuColors.Accent
private val OnAccent = SuyuColors.OnAccent
private val Text1 = SuyuColors.Text1
private val Muted = SuyuColors.Muted
private val Languages = listOf("Hindi", "English", "Punjabi", "Tamil", "Telugu", "Bengali", "Marathi", "Bhojpuri", "Haryanvi", "Gujarati", "Malayalam", "Kannada")
private val Green = SuyuColors.Green
private val PopularArtists = listOf("Arijit Singh", "Shreya Ghoshal", "Anuv Jain", "Shaan", "Yo Yo Honey Singh",
    "Sonu Nigam", "Armaan Malik", "Neha Kakkar", "Jubin Nautiyal", "Atif Aslam", "KK", "Sunidhi Chauhan",
    "A. R. Rahman", "Pritam", "Badshah", "Diljit Dosanjh", "AP Dhillon", "Karan Aujla", "Sidhu Moose Wala",
    "Darshan Raval", "B Praak", "Mohit Chauhan", "Kishore Kumar", "Lata Mangeshkar", "Udit Narayan",
    "Alka Yagnik", "Anirudh Ravichander", "Sid Sriram", "Taylor Swift", "The Weeknd")
// back jaakar aane par pasand bani rahe
private var savedPicks = listOf<ArtistItem>()

private suspend fun findArtists(query: String) =
    YouTube.search(query, YouTube.SearchFilter.FILTER_ARTIST)
        .getOrNull()?.items?.filterIsInstance<ArtistItem>()

private val artistScope = kotlinx.coroutines.CoroutineScope(
    kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
private val artistCache =
    java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Deferred<List<ArtistItem>?>>()

private fun cachedArtists(query: String) = artistCache.getOrPut(query) {
    artistScope.async { findArtists(query) }
}

private suspend fun loadArtists(query: String): List<ArtistItem>? {
    val job = cachedArtists(query)
    val result = job.await()
    if (result == null) artistCache.remove(query, job)
    return result
}

internal fun preloadArtists() {
    PopularArtists.forEach { cachedArtists(it) }
}

@Composable
fun SuyuPersonalize(onBack: () -> Unit, onFinished: () -> Unit) {
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    var languages by remember { mutableStateOf(listOf<String>()) }
    var artists by remember { mutableStateOf(listOf<ArtistItem>()) }
    var picked by remember { mutableStateOf(savedPicks) }
    var query by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(picked) { savedPicks = picked }
    BackHandler { if (done) done = false else onBack() }
    LaunchedEffect(languages, query, retry) {
        failed = false
        if (query.isNotBlank()) {
            delay(400)
            val result = findArtists(query)
            failed = result == null
            artists = result.orEmpty()
            return@LaunchedEffect
        }
        val found = mutableListOf<ArtistItem>()
        fun show() { artists = (picked + found).distinctBy { it.id } }
        var error = false
        coroutineScope {
            languages.forEach {
                launch {
                    val result = loadArtists("$it singers")
                    if (result == null) error = true
                    found += result.orEmpty()
                    show()
                }
            }
            PopularArtists.forEach {
                launch {
                    val result = loadArtists(it)
                    if (result == null) error = true
                    result?.firstOrNull()?.let { artist -> found += artist }
                    show()
                }
            }
        }
        failed = error && artists.isEmpty()
    }

    fun toggle(artist: ArtistItem) {
        if (picked.any { it.id == artist.id }) {
            picked = picked.filterNot { it.id == artist.id }
            return
        }
        picked = picked + artist
        if (picked.size < 4) return
        scope.launch {
            val similar = YouTube.artist(artist.id).getOrNull()?.sections
                ?.flatMap { it.items }?.filterIsInstance<ArtistItem>().orEmpty()
                .filter { s -> picked.none { it.id == s.id } }.take(6)
            artists = (picked + similar + artists.shuffled()).distinctBy { it.id }
        }
    }

    fun save() {
        val chosen = picked
        database.query {
            chosen.forEach {
                insert(ArtistEntity(id = it.id, name = it.title, thumbnailUrl = it.thumbnail,
                    channelId = it.channelId, bookmarkedAt = LocalDateTime.now()))
            }
        }
        done = true
    }

    if (failed && artists.isEmpty() && !done) {
        Column(
            Modifier.fillMaxSize().background(Bg).windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
                Icon(painterResource(R.drawable.arrow_back), "Back", tint = Text1)
            }
            Column(Modifier.weight(1f).padding(start = 24.dp, end = 24.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            Icon(painterResource(R.drawable.cloud_off_listentogether), null, Modifier.size(72.dp), tint = Accent)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.suyu_no_internet), color = Text1, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Cta(stringResource(R.string.suyu_retry)) { failed = false; retry++ }
            TextButton(onClick = { picked = emptyList(); done = true }) { Text(stringResource(R.string.suyu_skip), color = Accent) }
            }
        }
        return
    }

    Column(
        Modifier.fillMaxSize().background(Bg).windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = { if (done) done = false else onBack() }, modifier = Modifier.align(Alignment.Start)) {
            Icon(painterResource(R.drawable.arrow_back), "Back", tint = Text1)
        }
        Column(Modifier.weight(1f).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (done) {
            Spacer(Modifier.weight(1f))
            if (picked.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy((-16).dp), verticalAlignment = Alignment.CenterVertically) {
                    picked.take(3).forEachIndexed { i, a -> Face(a, if (i == 1) 80.dp else 64.dp, true) }
                }
                Spacer(Modifier.height(24.dp))
            }
            Text(stringResource(R.string.suyu_all_set), color = Text1, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(if (picked.isEmpty()) R.string.suyu_start_exploring else R.string.suyu_picks_ready), color = Muted)
            Spacer(Modifier.height(32.dp))
            Button(onFinished, Modifier.width(220.dp).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent)) {
                Text(stringResource(R.string.suyu_start_listening), fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
        } else {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.suyu_search_artists)) }, singleLine = true, shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Text1, unfocusedTextColor = Text1,
                    focusedBorderColor = Green, cursorColor = Green))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Languages.forEach { lang ->
                    FilterChip(
                        selected = lang in languages,
                        onClick = { languages = if (lang in languages) languages - lang else languages + lang },
                        label = { Text(lang) },
                        colors = FilterChipDefaults.filterChipColors(
                            labelColor = Muted, selectedContainerColor = Accent, selectedLabelColor = OnAccent)
                    )
                }
            }
            Text(stringResource(R.string.suyu_pick_artists),
                color = Muted, modifier = Modifier.fillMaxWidth())
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(artists, key = { it.id }) { a ->
                    Column(Modifier.clickable { toggle(a) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Face(a, 92.dp, picked.any { it.id == a.id })
                        Text(a.title, color = Text1, fontSize = 13.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
            Cta(if (picked.isEmpty()) stringResource(R.string.suyu_continue) else stringResource(R.string.suyu_continue_selected, picked.size), ::save)
            TextButton(onClick = { picked = emptyList(); done = true }) { Text(stringResource(R.string.suyu_skip), color = Accent) }
        }
        }
    }
}

@Composable
private fun Face(artist: ArtistItem, size: androidx.compose.ui.unit.Dp, ring: Boolean) {
    AsyncImage(
        model = artist.thumbnail, contentDescription = artist.title, contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape).background(SuyuColors.Card)
            .then(if (ring) Modifier.border(4.dp, Green, CircleShape) else Modifier)
    )
}

@Composable
private fun Cta(label: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent)) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}
