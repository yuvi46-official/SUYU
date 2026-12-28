/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.screens.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.music.vivi.R
import com.music.vivi.account.SuyuAuth
import kotlinx.coroutines.launch

/** Welcome page, then the email form. [onDone] is called after login or skip. */
@Composable
fun SuyuAccountScreen(
    onDone: () -> Unit,
    skipLabel: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signedInAs by remember { mutableStateOf(SuyuAuth.email(context)) }
    // null = welcome page, true = sign up, false = sign in
    var creating by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    BackHandler(enabled = creating != null && signedInAs == null) {
        creating = null
        error = null
    }

    fun submit() {
        val address = email.trim()
        error = when {
            !address.contains("@") -> "Enter a valid email address."
            password.length < 6 -> "Password needs at least 6 characters."
            else -> null
        }
        if (error != null) return
        busy = true
        scope.launch {
            val result = if (creating == true) {
                SuyuAuth.signUp(context, address, password)
            } else {
                SuyuAuth.signIn(context, address, password)
            }
            busy = false
            error = result
            if (result == null) {
                password = ""
                com.music.vivi.account.SuyuSync.start(context)
                onDone()
                signedInAs = SuyuAuth.email(context)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(modifier)
            .imePadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8B45F5))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "SUYU",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = signedInAs?.let { "Signed in as $it" } ?: "Create your SUYU account",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))

            val wide = Modifier.fillMaxWidth().height(52.dp)
            when {
                signedInAs != null -> {
                    Button(onClick = onDone, modifier = wide) { Text("Continue") }
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        enabled = !syncing,
                        onClick = {
                            syncing = true
                            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                syncStatus = com.music.vivi.account.SuyuSync.sync(context.applicationContext)
                                syncing = false
                            }
                        },
                        modifier = wide
                    ) { Text(if (syncing) "Syncing..." else "Sync now") }
                    syncStatus?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            signedInAs = null
                            creating = null
                            SuyuAuth.signOut(context)
                        }
                    }) { Text("Log out") }
                }

                creating == null -> {
                    Button(onClick = { creating = true }, modifier = wide) { Text("Create account") }
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { creating = false }, modifier = wide) {
                        Text("I already have an account")
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onDone) { Text(skipLabel) }
                }

                else -> {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { submit() }, enabled = !busy, modifier = wide) {
                        Text(
                            if (busy) "Please wait..."
                            else if (creating == true) "Create account" else "Sign in"
                        )
                    }
                    TextButton(onClick = {
                        creating = null
                        error = null
                    }) { Text("Back") }
                }
            }
        }
    }
}
