/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.account

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Supabase auth over plain HTTPS. The publishable key is meant to ship in the app. */
object SuyuAuth {
    private const val BASE = "https://bgduijoyloyzoqabipmw.supabase.co"
    private const val KEY = "sb_publishable_486zczg-yWQoZOrjIWyW0A_ajk8bb8l"

    private fun prefs(context: Context) =
        context.getSharedPreferences("suyu_account", Context.MODE_PRIVATE)

    fun email(context: Context): String? = prefs(context).getString("email", null)

    /** Returns null on success, otherwise a message for the user. */
    suspend fun signIn(context: Context, email: String, password: String): String? =
        authenticate(context, "/auth/v1/token?grant_type=password", email, password)

    suspend fun signUp(context: Context, email: String, password: String): String? =
        authenticate(context, "/auth/v1/signup", email, password)

    fun name(context: Context): String = prefs(context).getString("name", "").orEmpty()

    fun avatarFile(context: Context): java.io.File? =
        prefs(context).getString("user_id", null)?.let { java.io.File(context.filesDir, "suyu_avatar_$it.jpg") }

    /** Emails a one time code for resetting the password. */
    suspend fun sendCode(email: String): String? = request {
        val (code, json) = post("/auth/v1/recover", JSONObject().put("email", email), null)
        if (code in 200..299) null else message(code, json)
    }

    /** The session is only returned. It is saved after the new password is set. */
    suspend fun verifyCode(email: String, otp: String, onSession: (JSONObject) -> Unit): String? = request {
        val body = JSONObject().put("type", "recovery").put("email", email).put("token", otp)
        val (code, json) = post("/auth/v1/verify", body, null)
        if (code in 200..299 && json.has("access_token")) {
            onSession(json)
            null
        } else {
            message(code, json)
        }
    }

    suspend fun resetPassword(context: Context, email: String, session: JSONObject, password: String): String? = request {
        val body = JSONObject().put("password", password)
        val (code, json) = post("/auth/v1/user", body, session.getString("access_token"), "PUT")
        if (code in 200..299) {
            save(context, email, session)
            null
        } else {
            message(code, json)
        }
    }

    suspend fun setName(context: Context, name: String): String? = request {
        val (token, _) = session(context) ?: return@request "Please log out and sign in again."
        val body = JSONObject().put("data", JSONObject().put("full_name", name))
        val (code, json) = post("/auth/v1/user", body, token, "PUT")
        if (code in 200..299) {
            prefs(context).edit().putString("name", name).apply()
            null
        } else {
            message(code, json)
        }
    }

    suspend fun uploadAvatar(context: Context, jpeg: ByteArray): String? = request {
        val (token, userId) = session(context) ?: return@request "Please log out and sign in again."
        val connection = avatarConnection("/storage/v1/object/avatars/$userId.jpg", token)
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "image/jpeg")
            connection.setRequestProperty("x-upsert", "true")
            connection.outputStream.use { it.write(jpeg) }
            if (connection.responseCode in 200..299) {
                avatarFile(context)?.writeBytes(jpeg)
                null
            } else {
                "Photo upload failed (${connection.responseCode})"
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun removeAvatar(context: Context): String? = request {
        val (token, userId) = session(context) ?: return@request "Please log out and sign in again."
        val connection = avatarConnection("/storage/v1/object/avatars/$userId.jpg", token)
        try {
            connection.requestMethod = "DELETE"
            if (connection.responseCode in 200..299 || connection.responseCode == 404) {
                avatarFile(context)?.delete()
                null
            } else {
                "Photo remove failed (${connection.responseCode})"
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Downloads the photo if it was set on this or another phone. */
    suspend fun fetchAvatar(context: Context) {
        request {
            val (token, userId) = session(context) ?: return@request null
            val connection = avatarConnection("/storage/v1/object/authenticated/avatars/$userId.jpg", token)
            try {
                if (connection.responseCode == 200) {
                    val bytes = connection.inputStream.use { it.readBytes() }
                    avatarFile(context)?.writeBytes(bytes)
                }
                null
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun avatarConnection(path: String, token: String) =
        (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("apikey", KEY)
            setRequestProperty("Authorization", "Bearer $token")
        }

    private suspend fun request(block: () -> String?): String? = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (_: IOException) {
            "No internet connection. Please try again."
        } catch (_: org.json.JSONException) {
            "Server error. Please try again."
        }
    }

    private fun message(code: Int, json: JSONObject): String =
        listOf("msg", "error_description", "message")
            .map { json.optString(it) }
            .firstOrNull { it.isNotBlank() }
            ?: "Something went wrong ($code)"

    suspend fun signOut(context: Context) {
        avatarFile(context)?.delete()
        val token = prefs(context).getString("access_token", null)
        prefs(context).edit().clear().apply()
        if (token != null) {
            withContext(Dispatchers.IO) {
                runCatching { post("/auth/v1/logout?scope=local", JSONObject(), token) }
            }
        }
    }

    private suspend fun authenticate(
        context: Context,
        path: String,
        email: String,
        password: String,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().put("email", email).put("password", password)
            val (code, json) = post(path, body, null)
            when {
                code !in 200..299 -> message(code, json)
                !json.has("access_token") -> "Please confirm your email, then sign in."
                else -> {
                    save(context, email, json)
                    null
                }
            }
        } catch (_: IOException) {
            "No internet connection. Please try again."
        } catch (_: org.json.JSONException) {
            "Server error. Please try again."
        }
    }

    private fun save(context: Context, email: String, json: JSONObject) {
        prefs(context).edit()
            .putString("email", email)
            .putString("access_token", json.getString("access_token"))
            .putString("refresh_token", json.optString("refresh_token"))
            .putString("name", json.optJSONObject("user")?.optJSONObject("user_metadata")?.optString("full_name").orEmpty())
            .putString("user_id", json.optJSONObject("user")?.optString("id"))
            .putLong("expires_at", System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000)
            .apply()
    }

    /** Access token and user id, refreshed when about to expire. Call off the main thread. */
    @Synchronized
    fun session(context: Context): Pair<String, String>? {
        val saved = prefs(context)
        val email = email(context) ?: return null
        if (System.currentTimeMillis() > saved.getLong("expires_at", 0) - 60_000) {
            val refresh = saved.getString("refresh_token", null) ?: return null
            val (code, json) = post(
                "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", refresh),
                null
            )
            if (code == 400 || code == 401 || code == 403) return null
            if (code !in 200..299) throw IOException("Refresh failed: $code")
            if (email(context) == null) return null
            save(context, email, json)
        }
        val token = saved.getString("access_token", null) ?: return null
        val userId = saved.getString("user_id", null) ?: return null
        return token to userId
    }

    /** Database request. POST merges rows that already exist. */
    fun rest(method: String, path: String, token: String, body: String? = null): String {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.setRequestProperty("apikey", KEY)
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("Request failed $code: $text")
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun post(path: String, body: JSONObject, token: String?, method: String = "POST"): Pair<Int, JSONObject> {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true
            connection.setRequestProperty("apikey", KEY)
            connection.setRequestProperty("Content-Type", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            return code to JSONObject(text.ifBlank { "{}" })
        } finally {
            connection.disconnect()
        }
    }
}
