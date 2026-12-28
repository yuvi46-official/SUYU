/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.account

import android.content.Context
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.db.entities.PlaylistEntity
import com.music.vivi.db.entities.PlaylistSongMap
import com.music.vivi.db.entities.SongArtistMap
import com.music.vivi.db.entities.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.time.LocalDateTime
import java.util.UUID

/**
 * Two way sync of liked songs and local playlists.
 * The last synced state tells apart "removed here" from "added on another phone".
 */
object SuyuSync {
    var database: MusicDatabase? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun start(context: Context) {
        val app = context.applicationContext
        scope.launch { sync(app) }
    }

    /** Returns a short status message. */
    suspend fun sync(context: Context): String = mutex.withLock {
        val db = database ?: return@withLock "Sync is not ready yet."
        if (SuyuAuth.email(context) == null) return@withLock "Please sign in first."
        try {
            val session = SuyuAuth.session(context) ?: return@withLock "Please log out and sign in again."
            val (token, userId) = session
            // noBackupFilesDir: a restored backup must never look like "user deleted everything"
            val file = File(context.noBackupFilesDir, "suyu_sync_$userId.json")
            val base = JSONObject(if (file.exists()) file.readText() else "{}")
            val songs = syncLikes(db, token, userId, base.optJSONArray("songs").strings())
            base.put("songs", JSONArray(songs))
            file.writeText(base.toString())
            val playlists = syncPlaylists(db, token, userId, base.optJSONObject("playlists") ?: JSONObject())
            base.put("playlists", playlists)
            file.writeText(base.toString())
            "Synced ${songs.size} liked songs and ${playlists.length()} playlists."
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("SuyuSync", "Sync failed", e)
            "Sync failed. Check your internet and try again."
        }
    }

    private fun JSONArray?.strings(): Set<String> =
        if (this == null) emptySet() else (0 until length()).map { getString(it) }.toSet()

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    private fun fetchAll(path: String, token: String): List<JSONObject> {
        val rows = mutableListOf<JSONObject>()
        while (true) {
            val page = JSONArray(SuyuAuth.rest("GET", "$path&limit=1000&offset=${rows.size}", token))
            rows += page.objects()
            if (page.length() < 1000) return rows
        }
    }

    private suspend fun syncLikes(
        db: MusicDatabase,
        token: String,
        userId: String,
        saved: Set<String>,
    ): Set<String> {
        val local = db.likedSongsByCreateDateAsc().first()
            .filterNot { it.song.isLocal }
            .associateBy { it.song.id }
        val remote = fetchAll("/rest/v1/favorites?select=*&order=song_id", token)
            .associateBy { it.getString("song_id") }
        // A suddenly empty side is more likely a reset than the user removing everything
        val base = if (saved.size > 5 && (local.isEmpty() || remote.isEmpty())) emptySet() else saved

        val removedHere = base - local.keys
        val removedThere = base - remote.keys

        removedHere.filter { it in remote }.chunked(100).forEach { ids ->
            val list = ids.joinToString(",") { "\"$it\"" }
            SuyuAuth.rest("DELETE", "/rest/v1/favorites?song_id=in.${encode("($list)")}", token)
        }

        (local.keys - remote.keys - base).chunked(500).forEach { ids ->
            val rows = JSONArray()
            ids.forEach { id ->
                val song = local.getValue(id)
                rows.put(
                    JSONObject()
                        .put("user_id", userId)
                        .put("song_id", id)
                        .put("title", song.song.title)
                        .put("artists", JSONArray(song.artists.map { it.name }).toString())
                        .put("thumbnail", song.song.thumbnailUrl ?: JSONObject.NULL)
                )
            }
            SuyuAuth.rest("POST", "/rest/v1/favorites?on_conflict=user_id,song_id", token, rows.toString())
        }

        val download = remote.keys - local.keys - base
        val unlike = removedThere.filter { it in local }
        db.withTransaction {
            download.forEach { id ->
                val row = remote.getValue(id)
                val names = if (row.isNull("artists")) emptyList() else
                    JSONArray(row.getString("artists")).let { a -> (0 until a.length()).map { a.getString(it) } }
                saveSong(
                    this, id, row.getString("title"),
                    if (row.isNull("thumbnail")) null else row.getString("thumbnail"),
                    -1, names
                )
                getSongByIdBlocking(id)?.let {
                    val now = LocalDateTime.now()
                    update(it.song.copy(liked = true, likedDate = now, inLibrary = it.song.inLibrary ?: now))
                }
            }
            unlike.forEach { id ->
                getSongByIdBlocking(id)?.let { update(it.song.copy(liked = false, likedDate = null)) }
            }
        }
        return (local.keys + remote.keys) - removedHere - removedThere
    }

    private fun saveSong(
        db: MusicDatabase,
        id: String,
        title: String,
        thumbnail: String?,
        duration: Int,
        artists: List<String>,
    ) {
        val inserted = db.insert(SongEntity(id = id, title = title, duration = duration, thumbnailUrl = thumbnail))
        if (inserted == -1L) return
        artists.forEachIndexed { index, name ->
            val artistId = db.artistByName(name)?.id ?: ArtistEntity.generateArtistId()
            db.insert(ArtistEntity(id = artistId, name = name))
            db.insert(SongArtistMap(songId = id, artistId = artistId, position = index))
        }
    }

    private fun signature(name: String, ids: List<String>) = name + "\n" + ids.joinToString(",")

    private fun remoteId(userId: String, localId: String): String =
        if (localId.startsWith("SU_")) localId.removePrefix("SU_")
        else UUID.nameUUIDFromBytes("$userId:$localId".toByteArray()).toString()

    private suspend fun syncPlaylists(
        db: MusicDatabase,
        token: String,
        userId: String,
        saved: JSONObject,
    ): JSONObject {
        // Playlists linked to YouTube already sync through YouTube
        val local = db.editablePlaylistsByCreateDateAsc().first()
            .filter { it.playlist.browseId == null }
            .associateBy { remoteId(userId, it.playlist.id) }
        val remote = fetchAll("/rest/v1/playlists?select=*&order=id", token)
            .associateBy { it.getString("id") }
        val base = if (saved.length() > 2 && (local.isEmpty() || remote.isEmpty())) JSONObject() else saved
        val result = JSONObject()

        for (id in local.keys + remote.keys) {
            val mine = local[id]
            val theirs = remote[id]
            val songs = mine?.let { playlist ->
                db.playlistSongs(playlist.playlist.id).first().map { it.song }.filterNot { it.song.isLocal }
            }.orEmpty()
            val mineSign = mine?.let { p -> signature(p.playlist.name, songs.map { it.song.id }) }
            val theirSign = theirs?.let { row ->
                signature(row.getString("name"), row.getJSONArray("songs").objects().map { it.getString("id") })
            }
            val old = if (base.has(id)) base.getString(id) else null

            val push: Boolean
            val pull: Boolean
            when {
                mineSign != null && theirSign != null -> {
                    pull = mineSign != theirSign && old == mineSign
                    push = mineSign != theirSign && !pull
                }
                mineSign != null -> {
                    if (old == mineSign) {
                        db.withTransaction { delete(mine!!.playlist) }
                        continue
                    }
                    push = true
                    pull = false
                }
                else -> {
                    if (old == theirSign) {
                        SuyuAuth.rest("DELETE", "/rest/v1/playlists?id=eq.$id", token)
                        continue
                    }
                    push = false
                    pull = true
                }
            }

            if (push) {
                val array = JSONArray()
                songs.forEach { song ->
                    array.put(
                        JSONObject()
                            .put("id", song.song.id)
                            .put("title", song.song.title)
                            .put("thumbnail", song.song.thumbnailUrl ?: JSONObject.NULL)
                            .put("duration", song.song.duration)
                            .put("artists", JSONArray(song.artists.map { it.name }))
                    )
                }
                val row = JSONObject()
                    .put("id", id)
                    .put("user_id", userId)
                    .put("name", mine!!.playlist.name)
                    .put("songs", array)
                SuyuAuth.rest("POST", "/rest/v1/playlists?on_conflict=id", token, row.toString())
            }

            if (pull) {
                val row = theirs!!
                db.withTransaction {
                    val playlistId = mine?.playlist?.id ?: "SU_$id"
                    if (mine == null) {
                        insert(PlaylistEntity(id = playlistId, name = row.getString("name"), bookmarkedAt = LocalDateTime.now()))
                    } else {
                        update(mine.playlist.copy(name = row.getString("name")))
                        clearPlaylist(playlistId)
                    }
                    row.getJSONArray("songs").objects().forEachIndexed { position, song ->
                        val artists = song.optJSONArray("artists")
                        saveSong(
                            this, song.getString("id"), song.getString("title"),
                            if (song.isNull("thumbnail")) null else song.getString("thumbnail"),
                            song.optInt("duration", -1),
                            if (artists == null) emptyList() else (0 until artists.length()).map { artists.getString(it) }
                        )
                        insert(PlaylistSongMap(playlistId = playlistId, songId = song.getString("id"), position = position))
                    }
                }
            }
            result.put(id, if (pull) theirSign else mineSign)
        }
        return result
    }
}
