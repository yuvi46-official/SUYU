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

private val Bg = Color(0xFF151112)
private val Accent = Color(0xFFFF8590)
private val OnAccent = Color(0xFF2A070B)
private val Text1 = Color(0xFFF4EEEF)
private val Muted = Color(0xFFB9B0B2)
private val Languages = listOf("Hindi", "English", "Punjabi", "Tamil", "Telugu", "Bengali", "Marathi", "Bhojpuri")

@Composable
fun SuyuPersonalize(onFinished: () -> Unit) {
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    var languages by remember { mutableStateOf(listOf<String>()) }
    var artists by remember { mutableStateOf(listOf<ArtistItem>()) }
    var picked by remember { mutableStateOf(listOf<ArtistItem>()) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(languages) {
        val found = languages.flatMap { lang ->
            YouTube.search("$lang singers", YouTube.SearchFilter.FILTER_ARTIST)
                .getOrNull()?.items?.filterIsInstance<ArtistItem>().orEmpty()
        }
        artists = (picked + found).distinctBy { it.id }
    }

    fun toggle(artist: ArtistItem) {
        if (picked.any { it.id == artist.id }) {
            picked = picked.filterNot { it.id == artist.id }
            return
        }
        picked = picked + artist
        scope.launch {
            val similar = YouTube.artist(artist.id).getOrNull()?.sections
                ?.flatMap { it.items }?.filterIsInstance<ArtistItem>().orEmpty()
                .filter { s -> artists.none { it.id == s.id } }.take(3)
            val at = artists.indexOfFirst { it.id == artist.id } + 1
            artists = (artists.take(at) + similar + artists.drop(at)).distinctBy { it.id }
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

    Column(
        Modifier.fillMaxSize().background(Bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (done) {
            Spacer(Modifier.weight(1f))
            if (picked.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy((-16).dp), verticalAlignment = Alignment.CenterVertically) {
                    picked.take(3).forEachIndexed { i, a -> Face(a, if (i == 1) 132.dp else 104.dp, true) }
                }
                Spacer(Modifier.height(24.dp))
            }
            Text("You’re all set!", color = Text1, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(if (picked.isEmpty()) "Start exploring music." else "Your picks are ready.", color = Muted)
            Spacer(Modifier.weight(1f))
            Cta("Start listening", onFinished)
        } else {
            Text("Choose 3 or more artists you like", color = Text1, fontSize = 28.sp,
                lineHeight = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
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
            Text(if (languages.isEmpty()) "Pick your music language" else "Similar artists appear as you choose",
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
            Cta(if (picked.isEmpty()) "Continue" else "Continue (${picked.size} selected)", ::save)
            TextButton(onClick = { picked = emptyList(); done = true }) { Text("Skip", color = Accent) }
        }
    }
}

@Composable
private fun Face(artist: ArtistItem, size: androidx.compose.ui.unit.Dp, ring: Boolean) {
    AsyncImage(
        model = artist.thumbnail, contentDescription = artist.title, contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape).background(Color(0xFF2B2426))
            .then(if (ring) Modifier.border(3.dp, Accent, CircleShape) else Modifier)
    )
}

@Composable
private fun Cta(label: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent)) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}
