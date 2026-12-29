package com.music.vivi.ui.screens.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.models.ArtistItem
import com.music.vivi.LocalDatabase
import com.music.vivi.account.SuyuAuth
import com.music.vivi.constants.*
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.ui.screens.account.SuyuAccountScreen
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

private const val PRIVACY_URL = "https://github.com/yuvi46-official/SUYU/blob/main/docs/privacy/PRIVACY.md"

// Steps: 0 welcome (+ terms popup), 1 artists, 2 account, 3 all set
@Composable
fun SuyuOnboarding(
    step: Int,
    onStep: (Int) -> Unit,
    picks: SnapshotStateList<ArtistItem>,
    onFinished: () -> Unit,
) {
    var terms by rememberSaveable { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onStep(1) }

    BackHandler(enabled = step > 0) { onStep(step - 1) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(if (step == 2) 0.dp else 24.dp)) {
            when (step) {
                0 -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    Text("SUYU", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Your music, your way.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    BigButton("Get started") { terms = true }
                }
                1 -> Artists(picks) { onStep(2) }
                2 -> SuyuAccountScreen(onDone = { onStep(3) }, skipLabel = "Continue without account")
                else -> AllSet(picks, onFinished)
            }
        }
    }

    if (terms && step == 0) {
        AlertDialog(
            onDismissRequest = { terms = false },
            title = { Text("Terms and Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("By tapping Continue, you agree to our Terms and Privacy Policy. SUYU checks for app updates automatically. Your music stays yours.")
                    TextButton(onClick = { uri.openUri(PRIVACY_URL) }) { Text("Read Terms and Privacy Policy") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    terms = false
                    val list = buildList {
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        if (Build.VERSION.SDK_INT >= 31) add(Manifest.permission.BLUETOOTH_CONNECT)
                        add(Manifest.permission.RECORD_AUDIO)
                    }
                    permissions.launch(list.toTypedArray())
                }) { Text("Continue") }
            },
        )
    }
}

@Composable
private fun BigButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(54.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Artists(picks: SnapshotStateList<ArtistItem>, onNext: () -> Unit) {
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val shown = remember { mutableStateListOf<ArtistItem>() }
    var loading by remember { mutableStateOf(true) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        loading = true
        val found = withContext(Dispatchers.IO) {
            val charts = YouTube.getChartsPage().getOrNull()?.sections.orEmpty()
                .flatMap { it.items }.filterIsInstance<ArtistItem>()
            val extra = if (charts.size >= 18) emptyList() else
                YouTube.search("top artists", YouTube.SearchFilter.FILTER_ARTIST)
                    .getOrNull()?.items.orEmpty().filterIsInstance<ArtistItem>()
            (charts + extra).distinctBy { it.id }
        }
        val all = (picks + found).distinctBy { it.id }
        shown.clear()
        shown.addAll(all)
        loading = false
    }

    Column(Modifier.fillMaxSize()) {
        Text("Choose 3 or more artists you like", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Similar artists appear as you choose", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (loading) CircularProgressIndicator()
            else if (shown.isEmpty()) TextButton(onClick = { attempt++ }) { Text("Could not load. Retry") }
            else LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(shown, key = { it.id }) { artist ->
                    val selected = picks.any { it.id == artist.id }
                    Column(
                        Modifier.clickable {
                            if (selected) {
                                picks.removeAll { it.id == artist.id }
                            } else {
                                picks.add(artist)
                                scope.launch {
                                    val similar = withContext(Dispatchers.IO) {
                                        YouTube.artist(artist.id).getOrNull()?.sections.orEmpty()
                                            .flatMap { it.items }.filterIsInstance<ArtistItem>()
                                    }
                                    val fresh = similar.filter { s -> shown.none { it.id == s.id } }.distinctBy { it.id }.take(3)
                                    val at = shown.indexOfFirst { it.id == artist.id }
                                    if (at >= 0) shown.addAll(at + 1, fresh.filter { s -> shown.none { it.id == s.id } })
                                }
                            }
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AsyncImage(
                            model = artist.thumbnail,
                            contentDescription = artist.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(artist.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        BigButton("Continue (${picks.size} selected)", enabled = picks.size >= 3) {
            val chosen = picks.toList()
            database.query {
                chosen.forEach { a ->
                    val old = getArtistById(a.id)
                    if (old == null) {
                        insert(ArtistEntity(id = a.id, name = a.title, thumbnailUrl = a.thumbnail, channelId = a.channelId, bookmarkedAt = LocalDateTime.now()))
                    } else if (old.bookmarkedAt == null) {
                        update(old.copy(bookmarkedAt = LocalDateTime.now()))
                    }
                }
            }
            onNext()
        }
        TextButton(onClick = onNext, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Skip") }
    }
}

@Composable
internal fun Letter(text: String, size: Int) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
internal fun ConnectRow(name: String, connected: Boolean, label: String = if (connected) "Connected" else "Connect", onClick: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Letter(name.take(1), 36)
            Spacer(Modifier.width(12.dp))
            Text(name, Modifier.weight(1f))
            Text("$label ›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AllSet(picks: List<ArtistItem>, onFinished: () -> Unit) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy((-20).dp), verticalAlignment = Alignment.CenterVertically) {
            picks.take(3).forEachIndexed { i, a ->
                AsyncImage(
                    model = a.thumbnail,
                    contentDescription = a.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(if (i == 1) 120.dp else 96.dp).clip(CircleShape)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("You're all set!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (picks.isEmpty()) "Enjoy your music." else "Your picks are ready.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        Text("Join our community", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        ConnectRow("Yuvraj Urang", connected = false, label = "GitHub") { uri.openUri("https://github.com/yuvi46-official") }
        Spacer(Modifier.height(12.dp))
        BigButton("Start listening", onClick = onFinished)
    }
}
