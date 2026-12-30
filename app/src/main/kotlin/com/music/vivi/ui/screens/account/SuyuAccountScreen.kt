/**
 * SUYU (C) 2026 Yuvraj Urang
 * Licensed under GPL-3.0
 */

package com.music.vivi.ui.screens.account

import com.music.vivi.ui.theme.SuyuColors
import com.music.vivi.R
import androidx.compose.ui.res.stringResource
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.vivi.account.SuyuAuth
import com.music.vivi.account.SuyuSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private val Accent = SuyuColors.Accent
private val Field = SuyuColors.Field
private val Muted = SuyuColors.Muted
private val Colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF2A070B),
    background = Color(0xFF151112),
    onBackground = Color(0xFFF4EEEF),
    surface = Color(0xFF151112),
    onSurface = Color(0xFFF4EEEF),
    onSurfaceVariant = Muted,
    outline = Color(0xFF4A4244),
)

private enum class Step { LOGIN, CREATE, FORGOT, CODE, NEW_PASSWORD }

/** Login, account creation, password reset and profile. [onDone] is called after login or skip. */
@Composable
fun SuyuAccountScreen(
    onDone: () -> Unit,
    skipLabel: String,
    modifier: Modifier = Modifier,
    showContinue: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var signedInAs by remember { mutableStateOf(SuyuAuth.email(context)) }
    var step by rememberSaveable { mutableStateOf(Step.LOGIN) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var session by remember { mutableStateOf<JSONObject?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun go(next: Step) {
        step = next
        password = ""
        confirm = ""
        error = null
    }

    // The verified session is not saved across process restarts, so ask for a new code
    LaunchedEffect(Unit) {
        if (step == Step.NEW_PASSWORD && session == null) step = Step.FORGOT
    }

    BackHandler(enabled = signedInAs == null && step != Step.LOGIN) {
        go(Step.LOGIN)
    }

    fun run(action: suspend () -> String?, onSuccess: () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val result = action()
            busy = false
            if (result == null) onSuccess() else error = result
        }
    }

    fun loggedIn() {
        password = ""
        confirm = ""
        code = ""
        session = null
        step = Step.LOGIN
        SuyuSync.start(context)
        signedInAs = SuyuAuth.email(context)
        onDone()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val chosen = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (result.resultCode == Activity.RESULT_OK && chosen != null) {
            email = chosen
            go(Step.CREATE)
        }
    }

    fun validEmail(): Boolean {
        email = email.trim()
        if (!email.contains("@")) error = context.getString(R.string.suyu_a_bad_email)
        return email.contains("@")
    }

    fun validNewPassword(): Boolean {
        error = when {
            !isStrongPassword(password) -> context.getString(R.string.suyu_a_weak_pw)
            password != confirm -> context.getString(R.string.suyu_a_pw_mismatch)
            else -> null
        }
        return error == null
    }

    MaterialTheme(colorScheme = Colors, typography = MaterialTheme.typography) {
        Surface(color = Colors.background, modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                if (signedInAs != null) {
                    Profile(
                        email = signedInAs.orEmpty(),
                        onContinue = if (showContinue) onDone else null,
                        onLogout = {
                            scope.launch {
                                signedInAs = null
                                email = ""
                                go(Step.LOGIN)
                                SuyuAuth.signOut(context)
                            }
                        }
                    )
                    return@Column
                }
                when (step) {
                    Step.LOGIN -> {
                        Header("SUYU", stringResource(R.string.suyu_a_sign_in_sub))
                        Input(stringResource(R.string.suyu_a_email), email, KeyboardType.Email) { email = it }
                        Input(stringResource(R.string.suyu_a_password), password, KeyboardType.Password) { password = it }
                        TextButton(onClick = { go(Step.FORGOT) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text(stringResource(R.string.suyu_a_forgot_q))
                        }
                        ErrorText(error)
                        MainButton(stringResource(R.string.suyu_a_login), busy) {
                            if (validEmail()) run({ SuyuAuth.signIn(context, email, password) }, ::loggedIn)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.HorizontalDivider(Modifier.weight(1f), color = Color(0xFF4A4244))
                            Text(stringResource(R.string.suyu_a_or), color = Muted, modifier = Modifier.padding(horizontal = 12.dp))
                            androidx.compose.material3.HorizontalDivider(Modifier.weight(1f), color = Color(0xFF4A4244))
                        }
                        SecondButton(stringResource(R.string.suyu_a_create)) {
                            error = null
                            val intent = AccountManager.newChooseAccountIntent(
                                null, null, arrayOf("com.google"), null, null, null, null
                            )
                            try {
                                picker.launch(intent)
                            } catch (_: android.content.ActivityNotFoundException) {
                                error = context.getString(R.string.suyu_a_no_chooser)
                            }
                        }
                        TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text(skipLabel)
                        }
                    }

                    Step.CREATE -> {
                        Header(stringResource(R.string.suyu_a_set_pw), email)
                        Input(stringResource(R.string.suyu_a_password), password, KeyboardType.Password) { password = it }
                        Input(stringResource(R.string.suyu_a_confirm_pw), confirm, KeyboardType.Password) { confirm = it }
                        Text(stringResource(R.string.suyu_a_weak_pw), fontSize = 12.sp, color = Muted)
                        ErrorText(error)
                        MainButton(stringResource(R.string.suyu_a_create), busy) {
                            if (validNewPassword()) run({ SuyuAuth.signUp(context, email, password) }, ::loggedIn)
                        }
                    }

                    Step.FORGOT -> {
                        Header(stringResource(R.string.suyu_a_forgot), stringResource(R.string.suyu_a_forgot_sub))
                        Input(stringResource(R.string.suyu_a_email), email, KeyboardType.Email) { email = it }
                        ErrorText(error)
                        MainButton(stringResource(R.string.suyu_a_send_code), busy) {
                            if (validEmail()) run({ SuyuAuth.sendCode(email) }) {
                                code = ""
                                go(Step.CODE)
                            }
                        }
                    }

                    Step.CODE -> {
                        Header(stringResource(R.string.suyu_a_enter_code), stringResource(R.string.suyu_a_sent_to, email))
                        Input(stringResource(R.string.suyu_a_code), code, KeyboardType.Number) { value -> code = value.filter { it.isDigit() } }
                        ErrorText(error)
                        MainButton(stringResource(R.string.suyu_a_verify), busy) {
                            run({ SuyuAuth.verifyCode(email, code) { session = it } }) { go(Step.NEW_PASSWORD) }
                        }
                        TextButton(
                            onClick = { run({ SuyuAuth.sendCode(email) }) { error = context.getString(R.string.suyu_a_code_again) } },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) { Text(stringResource(R.string.suyu_a_resend)) }
                    }

                    Step.NEW_PASSWORD -> {
                        Header(stringResource(R.string.suyu_a_new_pw), stringResource(R.string.suyu_a_new_sub))
                        Input(stringResource(R.string.suyu_a_new_pw), password, KeyboardType.Password) { password = it }
                        Input(stringResource(R.string.suyu_a_confirm_pw), confirm, KeyboardType.Password) { confirm = it }
                        ErrorText(error)
                        MainButton(stringResource(R.string.suyu_a_save_login), busy) {
                            val verified = session
                            if (verified != null && validNewPassword()) {
                                run({ SuyuAuth.resetPassword(context, email, verified, password) }, ::loggedIn)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Profile(email: String, onContinue: (() -> Unit)?, onLogout: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(SuyuAuth.name(context)) }
    var draft by remember { mutableStateOf<String?>(null) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var liked by remember { mutableIntStateOf(0) }
    var playlists by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    suspend fun loadPhoto() {
        photo = withContext(Dispatchers.IO) { SuyuAuth.avatarFile(context)?.let { BitmapFactory.decodeFile(it.path) } }
    }

    suspend fun loadCounts() {
        val db = SuyuSync.database ?: return
        liked = db.likedSongsByCreateDateAsc().first().count { !it.song.isLocal }
        playlists = db.editablePlaylistsByCreateDateAsc().first().count { it.playlist.browseId == null }
    }

    LaunchedEffect(email) {
        loadCounts()
        loadPhoto()
        SuyuAuth.fetchAvatar(context)
        loadPhoto()
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            status = context.getString(R.string.suyu_a_uploading)
            val jpeg = withContext(Dispatchers.IO) { runCatching { compress(context, uri) }.getOrNull() }
            status = if (jpeg == null) context.getString(R.string.suyu_a_bad_photo) else SuyuAuth.uploadAvatar(context, jpeg)
            loadPhoto()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
    ) {
        Surface(
            onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            shape = CircleShape,
            color = Color(0xFF2B2426),
            border = BorderStroke(2.dp, Accent),
            modifier = Modifier.size(104.dp)
        ) {
            val image = photo
            if (image != null) {
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = stringResource(R.string.suyu_a_change_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    Text(name.ifBlank { email }.take(1).uppercase(), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(name.ifBlank { stringResource(R.string.suyu_a_your_name) }, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(email, fontSize = 13.sp, color = Muted)
    }

    Item(stringResource(R.string.suyu_a_edit_name), "\u203a") { draft = name }
    Item(stringResource(R.string.suyu_a_liked), "$liked")
    Item(stringResource(R.string.suyu_a_playlists), "$playlists")
    Item(stringResource(R.string.suyu_a_sync_now), if (syncing) stringResource(R.string.suyu_a_syncing) else stringResource(R.string.suyu_a_auto_on)) {
        if (!syncing) {
            syncing = true
            scope.launch {
                status = withContext(Dispatchers.IO) { SuyuSync.sync(context) }
                loadCounts()
                syncing = false
            }
        }
    }
    status?.let { Text(it, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
    if (onContinue != null) MainButton(stringResource(R.string.suyu_a_continue2), false, onContinue)
    SecondButton(stringResource(R.string.suyu_a_logout), onLogout)

    draft?.let { value ->
        AlertDialog(
            onDismissRequest = { draft = null },
            title = { Text(stringResource(R.string.suyu_a_your_name)) },
            text = { Input(stringResource(R.string.suyu_a_name), value, KeyboardType.Text) { draft = it.take(40) } },
            confirmButton = {
                TextButton(onClick = {
                    draft = null
                    scope.launch {
                        val result = SuyuAuth.setName(context, value.trim())
                        if (result == null) name = value.trim()
                        status = result
                    }
                }) { Text(stringResource(R.string.suyu_a_save)) }
            },
            dismissButton = { TextButton(onClick = { draft = null }) { Text(stringResource(R.string.suyu_a_cancel)) } }
        )
    }
}

/** Small JPEG, at most 512 px on the longer side. */
internal fun compress(context: Context, uri: Uri): ByteArray {
    val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > 1024) decoder.setTargetSampleSize(longest / 512)
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 512)
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }!!
    }
    val scale = minOf(1f, 512f / maxOf(source.width, source.height))
    val small = Bitmap.createScaledBitmap(
        source,
        maxOf(1, (source.width * scale).toInt()),
        maxOf(1, (source.height * scale).toInt()),
        true
    )
    return ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }.toByteArray()
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(Modifier.padding(top = 40.dp, bottom = 12.dp)) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 14.sp, color = Muted)
    }
}

@Composable
private fun Input(label: String, value: String, type: KeyboardType, onChange: (String) -> Unit) {
    // PasswordField: eye button se show/hide
    var show by remember { mutableStateOf(false) }
    val secret = type == KeyboardType.Password
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        visualTransformation = if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (secret) {
            {
                androidx.compose.material3.IconButton(onClick = { show = !show }) {
                    androidx.compose.material3.Icon(
                        androidx.compose.ui.res.painterResource(if (show) R.drawable.suyu_eye_off else R.drawable.suyu_eye),
                        contentDescription = stringResource(if (show) R.string.suyu_a_hide_pw else R.string.suyu_a_show_pw)
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ErrorText(error: String?) {
    if (error != null) Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun MainButton(text: String, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(if (busy) stringResource(R.string.suyu_a_wait) else text)
    }
}

@Composable
private fun SecondButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, border = BorderStroke(1.dp, Accent), modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Text(text)
    }
}

@Composable
private fun Item(title: String, value: String, onClick: (() -> Unit)? = null) {
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        color = Field,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(title, fontSize = 15.sp)
            Text(value, fontSize = 14.sp, color = Muted)
        }
    }
}

/** 8+ characters with a capital letter, a small letter, a number and a symbol. */
private fun isStrongPassword(p: String) = p.length >= 8 &&
    p.any { it.isUpperCase() } && p.any { it.isLowerCase() } && p.any { it.isDigit() } &&
    p.any { !it.isLetterOrDigit() && !it.isWhitespace() }
