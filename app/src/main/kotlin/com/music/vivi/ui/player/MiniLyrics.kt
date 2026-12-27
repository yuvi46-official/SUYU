/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.db.entities.LyricsEntity
import com.music.vivi.di.LyricsHelperEntryPoint
import com.music.vivi.lyrics.LyricsUtils
import com.music.vivi.models.MediaMetadata
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Three lyric lines: previous, current (highlighted), next. */
@Composable
fun MiniLyrics(
    mediaMetadata: MediaMetadata?,
    positionProvider: () -> Long,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val context = LocalContext.current
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val text = currentLyrics?.lyrics?.trim()

    LaunchedEffect(mediaMetadata?.id, currentLyrics) {
        val meta = mediaMetadata ?: return@LaunchedEffect
        if (currentLyrics == null) {
            delay(500)
            withContext(Dispatchers.IO) {
                runCatching {
                    val helper = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        LyricsHelperEntryPoint::class.java
                    ).lyricsHelper()
                    val result = helper.getLyrics(meta)
                    database.query {
                        upsert(LyricsEntity(meta.id, result.lyrics, result.provider))
                    }
                }
            }
        }
    }

    val available = !text.isNullOrBlank() && text != LyricsEntity.LYRICS_NOT_FOUND
    val synced = available && text!!.startsWith("[")
    val lines = remember(text) {
        when {
            !available -> emptyList()
            synced -> LyricsUtils.parseLyrics(text!!).filter { it.text.isNotBlank() }
            else -> emptyList()
        }
    }
    val position by rememberUpdatedState(positionProvider)
    val offset by rememberUpdatedState(currentSong?.song?.lyricsOffset ?: 0)
    val index by remember(lines) {
        derivedStateOf { LyricsUtils.findCurrentLineIndex(lines, position() + offset) }
    }

    val shown = when {
        synced -> listOf(
            lines.getOrNull(index - 1)?.text.orEmpty(),
            lines.getOrNull(index)?.text ?: "\u266A",
            lines.getOrNull(index + 1)?.text.orEmpty()
        )
        available -> {
            val plain = text!!.lines().filter { it.isNotBlank() }.take(3)
            List(3) { plain.getOrNull(it).orEmpty() }
        }
        text == LyricsEntity.LYRICS_NOT_FOUND -> listOf("", "Lyrics not found", "")
        else -> listOf("", "", "")
    }

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        shown.forEachIndexed { i, line ->
            val current = i == 1
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = if (current) 15.sp else 12.sp,
                lineHeight = if (current) 22.sp else 20.sp,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                color = if (current) color else color.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(vertical = 0.dp)
            )
        }
    }
}
