/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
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
import com.music.vivi.lyrics.HindiRomanizer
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
    visible: Boolean = true,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val context = LocalContext.current
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val text = remember(currentLyrics) {
        currentLyrics?.lyrics?.trim()?.let { HindiRomanizer.romanize(it) }
    }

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

    // Lyrics fetch upar hota rahe, sirf line chhupti hai
    if (!visible) return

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

    val line = when {
        synced -> lines.getOrNull(index)?.text ?: "\u266A"
        available -> LyricsUtils.removeCredits(text!!.lines().filter { it.isNotBlank() }) { it }.firstOrNull().orEmpty()
        text == LyricsEntity.LYRICS_NOT_FOUND -> "Lyrics not found"
        else -> "\u266A"
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = line,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
