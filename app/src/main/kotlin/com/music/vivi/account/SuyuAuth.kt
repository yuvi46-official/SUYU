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

    suspend fun signOut(context: Context) {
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
                code !in 200..299 ->
                    listOf("msg", "error_description", "message")
                        .map { json.optString(it) }
                        .firstOrNull { it.isNotBlank() }
                        ?: "Something went wrong ($code)"
                !json.has("access_token") -> "Please confirm your email, then sign in."
                else -> {
                    prefs(context).edit()
                        .putString("email", email)
                        .putString("access_token", json.getString("access_token"))
                        .putString("refresh_token", json.optString("refresh_token"))
                        .putString("user_id", json.optJSONObject("user")?.optString("id"))
                        .apply()
                    null
                }
            }
        } catch (_: IOException) {
            "No internet connection. Please try again."
        } catch (_: org.json.JSONException) {
            "Server error. Please try again."
        }
    }

    private fun post(path: String, body: JSONObject, token: String?): Pair<Int, JSONObject> {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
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
