/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import com.music.vivi.ui.theme.SuyuColors
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.utils.parseCookieString
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.constants.*
import com.music.vivi.ui.component.*
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.ui.utils.safeOpenUri
import com.music.vivi.utils.SyncStatus
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.AccountSettingsViewModel
import com.music.vivi.viewmodels.HomeViewModel
import com.music.vivi.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountSettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    homeViewModel: HomeViewModel
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val (accountNamePref, _) = rememberPreference(AccountNameKey, "")
    val (accountEmail, _) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, _) = rememberPreference(AccountChannelHandleKey, "")
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val (visitorData, _) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, _) = rememberPreference(DataSyncIdKey, "")
    val (lastFullSync, _) = rememberPreference(LastFullSyncKey, 0L)

    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }
    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (ytmSync, onYtmSyncChange) = rememberPreference(YtmSyncKey, true)


    val accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel()
    val accountName by homeViewModel.accountName.collectAsState()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()

    var showToken by remember { mutableStateOf(false) }
    var showTokenEditor by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val syncState by accountSettingsViewModel.syncState.collectAsState()
    val isSyncing = syncState.overallStatus is SyncStatus.Syncing
    var syncTriggerCount by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(horizontal = 16.dp)
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )
        Spacer(Modifier.height(16.dp))

            val (spotifySession, _) = rememberPreference(SpotifySessionKey, "")
            val (discordToken, _) = rememberPreference(DiscordTokenKey, "")
            val (lastfmSession, _) = rememberPreference(LastFMSessionKey, "")
            val (listenBrainzToken, _) = rememberPreference(com.music.vivi.constants.ListenBrainzTokenKey, "")
            val connect = stringResource(R.string.suyu_s_connect)
            val connected = stringResource(R.string.suyu_s_connected)

            Text(
                stringResource(R.string.account),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            SuyuCard { navController.navigate("suyu_account") }

            Spacer(Modifier.height(24.dp))
            Text(
                connect,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            OptionalLoginRow(R.drawable.google, "YouTube Music", if (isLoggedIn) accountName else connect) {
                navController.navigate(if (isLoggedIn) "account" else "login")
            }
            OptionalLoginRow(R.drawable.spotify, "Spotify", if (spotifySession.isNotEmpty()) connected else connect) {
                navController.navigate("settings/integrations/spotify")
            }
            OptionalLoginRow(R.drawable.discord, "Discord", if (discordToken.isNotEmpty()) connected else connect) {
                navController.navigate("settings/integrations/discord")
            }
            OptionalLoginRow(R.drawable.lastfm, "Last.fm", if (lastfmSession.isNotEmpty()) connected else connect) {
                navController.navigate("settings/integrations/lastfm")
            }
            OptionalLoginRow(R.drawable.listenbrainz, "ListenBrainz", if (listenBrainzToken.isNotEmpty()) connected else connect) {
                navController.navigate("settings/integrations/listenbrainz")
            }

            if (isLoggedIn) {
                Spacer(modifier = Modifier.height(20.dp))

                ExpressiveSettingGroup(
                    items = listOf(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.add_circle),
                            title = { Text(stringResource(R.string.more_content)) },
                            searchKey = R.string.more_content,
                            trailingContent = {
                                Switch(
                                    checked = useLoginForBrowse,
                                    onCheckedChange = {
                                        YouTube.useLoginForBrowse = it
                                        onUseLoginForBrowseChange(it)
                                    },
                                    thumbContent = {
                                        Icon(
                                            painter = painterResource(
                                                id = if (useLoginForBrowse) R.drawable.check else R.drawable.close
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    }
                                )
                            },
                            onClick = {
                                val newValue = !useLoginForBrowse
                                YouTube.useLoginForBrowse = newValue
                                onUseLoginForBrowseChange(newValue)
                            }
                        ),
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.cached),
                            title = { Text(stringResource(R.string.yt_sync)) },
                            searchKey = R.string.yt_sync,
                            trailingContent = {
                                Switch(
                                    checked = ytmSync,
                                    onCheckedChange = onYtmSyncChange,
                                    thumbContent = {
                                        Icon(
                                            painter = painterResource(
                                                id = if (ytmSync) R.drawable.check else R.drawable.close
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    }
                                )
                            },
                            onClick = { onYtmSyncChange(!ytmSync) }
                        ),
                        // Overall Force Library Sync button
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.sync),
                            title = {
                                Text(
                                    text = if (isSyncing)
                                        stringResource(R.string.library_syncing)
                                    else
                                        stringResource(R.string.library_force_sync)
                                )
                            },
                            description = {
                                if (syncState.overallStatus is SyncStatus.Completed) {
                                    Text(
                                        text = stringResource(R.string.library_sync_done),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (syncState.overallStatus is SyncStatus.Error) {
                                    Text(
                                        text = stringResource(R.string.library_sync_error),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            },
                            trailingContent = {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            },
                            onClick = {
                                syncTriggerCount++
                                if (!isSyncing) {
                                    accountSettingsViewModel.forceSyncLibrary()
                                }
                            }
                        ),
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.logout),
                            title = { Text(stringResource(R.string.action_logout)) },
                            searchKey = R.string.action_logout,
                            onClick = { showLogoutDialog = true }
                        )
                    )
                )

//                Spacer(modifier = Modifier.height(16.dp))
//
//                val formattedLastSync = remember(lastFullSync, syncState) {
//                    val isAnySyncing = syncState.overallStatus is SyncStatus.Syncing ||
//                        syncState.likedSongs is SyncStatus.Syncing ||
//                        syncState.likedAlbums is SyncStatus.Syncing ||
//                        syncState.artists is SyncStatus.Syncing ||
//                        syncState.playlists is SyncStatus.Syncing
//
//                    if (isAnySyncing) {
//                        "Syncing now..."
//                    } else if (lastFullSync > 0L) {
//                        java.text.DateFormat.getDateTimeInstance(
//                            java.text.DateFormat.MEDIUM,
//                            java.text.DateFormat.SHORT
//                        ).format(java.util.Date(lastFullSync * 1000))
//                    } else {
//                        "Never"
//                    }
//                }
//
//                ExpressiveSettingGroup(
//                    title = stringResource(R.string.individual_category_sync),
//                    items = listOf(
//                        Material3SettingsItem(
//                            icon = painterResource(R.drawable.timer),
//                            title = { Text("Last synced: $formattedLastSync") },
//                            enabled = false
//                        ),
//                        buildSyncCategoryItem(
//                            title = stringResource(R.string.songs),
//                            status = syncState.likedSongs,
//                            onSyncClick = { accountSettingsViewModel.forceSyncSongs() }
//                        ),
//                        buildSyncCategoryItem(
//                            title = stringResource(R.string.albums),
//                            status = syncState.likedAlbums,
//                            onSyncClick = { accountSettingsViewModel.forceSyncAlbums() }
//                        ),
//                        buildSyncCategoryItem(
//                            title = stringResource(R.string.artists),
//                            status = syncState.artists,
//                            onSyncClick = { accountSettingsViewModel.forceSyncArtists() }
//                        ),
//                        buildSyncCategoryItem(
//                            title = stringResource(R.string.playlists),
//                            status = syncState.playlists,
//                            onSyncClick = { accountSettingsViewModel.forceSyncPlaylists() }
//                        )
//                    )
//                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    onClick = {
                        uriHandler.safeOpenUri(context, "https://github.com/yuvi46-official/SUYU/issues")
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(MaterialShapes.Cookie7Sided.toShape())
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.feedback),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.give_feedback),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showTokenEditor) {
            val text = """
                ***INNERTUBE COOKIE*** =$innerTubeCookie
                ***VISITOR DATA*** =$visitorData
                ***DATASYNC ID*** =$dataSyncId
                ***ACCOUNT NAME*** =$accountNamePref
                ***ACCOUNT EMAIL*** =$accountEmail
                ***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandle
            """.trimIndent()

            TextFieldDialog(
                initialTextFieldValue = TextFieldValue(text),
                onDone = { data ->
                    var cookie = ""
                    var visitorDataValue = ""
                    var dataSyncIdValue = ""
                    var accountNameValue = ""
                    var accountEmailValue = ""
                    var accountChannelHandleValue = ""

                    data.split("\n").forEach {
                        when {
                            it.startsWith("***INNERTUBE COOKIE*** =") -> cookie = it.substringAfter("=")
                            it.startsWith("***VISITOR DATA*** =") -> visitorDataValue = it.substringAfter("=")
                            it.startsWith("***DATASYNC ID*** =") -> dataSyncIdValue = it.substringAfter("=")
                            it.startsWith("***ACCOUNT NAME*** =") -> accountNameValue = it.substringAfter("=")
                            it.startsWith("***ACCOUNT EMAIL*** =") -> accountEmailValue = it.substringAfter("=")
                            it.startsWith("***ACCOUNT CHANNEL HANDLE*** =") -> accountChannelHandleValue = it.substringAfter("=")
                        }
                    }
                    accountSettingsViewModel.saveTokenAndRestart(
                        context = context,
                        cookie = cookie,
                        visitorData = visitorDataValue,
                        dataSyncId = dataSyncIdValue,
                        accountName = accountNameValue,
                        accountEmail = accountEmailValue,
                        accountChannelHandle = accountChannelHandleValue,
                    )
                },
                onDismiss = { showTokenEditor = false },
                singleLine = false,
                maxLines = 20,
                isInputValid = { fullText ->
                    val cookieLine = fullText.lines()
                        .find { it.startsWith("***INNERTUBE COOKIE*** =") }
                    val cookieValue = cookieLine?.substringAfter("***INNERTUBE COOKIE*** =")?.trim() ?: ""
                    cookieValue.isNotEmpty() && "SAPISID" in parseCookieString(cookieValue)
                },
                extraContent = {
                    InfoLabel(text = stringResource(R.string.token_adv_login_description))
                }
            )
        }
        if (showLogoutDialog) {
            DefaultDialog(
                onDismiss = { showLogoutDialog = false },
                title = { Text(stringResource(R.string.logout_dialog_title)) },
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.logout_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Spacer(Modifier.height(16.dp))

                val isDark = isSystemInDarkTheme()
                val actions = listOf(
                    Triple(
                        stringResource(R.string.logout_keep_data),
                        MaterialTheme.colorScheme.primary
                    ) {
                        accountSettingsViewModel.logoutKeepData(context, onInnerTubeCookieChange)
                        showLogoutDialog = false
                        navController.navigateUp()
                    },
                    Triple(
                        stringResource(R.string.logout_clear_data),
                        MaterialTheme.colorScheme.error
                    ) {
                        accountSettingsViewModel.logoutAndClearSyncedContent(context, onInnerTubeCookieChange)
                        showLogoutDialog = false
                    },
                    Triple(
                        stringResource(android.R.string.cancel),
                        MaterialTheme.colorScheme.primary
                    ) {
                        showLogoutDialog = false
                    }
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    actions.forEachIndexed { index, (label, textColor, action) ->
                        val shape = listItemShape(index, actions.size)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp)
                                .clip(shape)
                                .clickable { action() },
                            shape = shape,
                            color = if (isDark) {
                                textColor.copy(alpha = 0.15f)
                            } else {
                                textColor.copy(alpha = 0.08f)
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }
            }
        }

    TopAppBar(
        title = {},
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )
}

@Composable
fun buildSyncCategoryItem(
    title: String,
    status: SyncStatus,
    onSyncClick: () -> Unit
): Material3SettingsItem {
    val isSyncing = status is SyncStatus.Syncing
    val isDone = status is SyncStatus.Completed
    
    return Material3SettingsItem(
        icon = painterResource(R.drawable.cloud),
        title = { Text(title) },
        description = {
            Column {
                if (status is SyncStatus.Error) {
                    Text(
                        text = stringResource(R.string.library_sync_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                
                val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isSyncing) 1f else 0f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = if (isSyncing) 2000 else 0,
                        easing = androidx.compose.animation.core.LinearOutSlowInEasing
                    )
                )
                androidx.compose.animation.AnimatedVisibility(visible = isSyncing) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                }
            }
        }
    )
}

@Composable
private fun SuyuCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val email = com.music.vivi.account.SuyuAuth.email(context)
    var name by remember { mutableStateOf(com.music.vivi.account.SuyuAuth.name(context)) }
    var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun loadPhoto() {
        photo = com.music.vivi.account.SuyuAuth.avatarFile(context)?.takeIf { email != null && it.exists() }
            ?.let { android.graphics.BitmapFactory.decodeFile(it.path) }
    }
    androidx.compose.runtime.LaunchedEffect(email) {
        loadPhoto()
        if (email != null) {
            com.music.vivi.account.SuyuAuth.fetchAvatar(context)
            loadPhoto()
        }
    }
    fun change(action: suspend () -> String?) {
        if (busy) return
        busy = true
        status = null
        scope.launch {
            status = action()
            loadPhoto()
            busy = false
        }
    }
    val badPhoto = stringResource(R.string.suyu_a_bad_photo)
    val gallery = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) change {
            val jpeg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { com.music.vivi.ui.screens.account.compress(context, uri) }.getOrNull()
            }
            if (jpeg == null) badPhoto else com.music.vivi.account.SuyuAuth.uploadAvatar(context, jpeg)
        }
    }

    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        color = Color(0xFF2A1A1D),
        border = androidx.compose.foundation.BorderStroke(1.dp, SuyuColors.Accent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(72.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(SuyuColors.Card)
            ) {
                val image = photo
                if (image != null) {
                    androidx.compose.foundation.Image(image.asImageBitmap(), null, Modifier.size(72.dp),
                        contentScale = ContentScale.Crop)
                } else {
                    Text((name.ifBlank { email ?: "S" }).take(1).uppercase(), color = SuyuColors.Text1,
                        style = MaterialTheme.typography.headlineMedium)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                if (email != null) {
                    Text(name.ifBlank { stringResource(R.string.suyu_a_your_name) }, color = SuyuColors.Text1,
                        style = MaterialTheme.typography.titleMedium)
                    Text(email, color = SuyuColors.Muted, style = MaterialTheme.typography.bodySmall)
                    Row(
                        Modifier.clickable { draft = name; status = null; editing = true }.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(R.drawable.edit), null, Modifier.size(16.dp), tint = SuyuColors.Accent)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.suyu_p_edit), color = SuyuColors.Accent,
                            style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Text(stringResource(R.string.suyu_s_sign_in), color = SuyuColors.Text1)
                }
            }
        }
    }

    if (editing) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.suyu_p_edit)) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(draft, { draft = it.take(40) }, singleLine = true,
                        label = { Text(stringResource(R.string.suyu_a_name)) })
                    androidx.compose.material3.TextButton(enabled = !busy, onClick = {
                        gallery.launch(androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(stringResource(R.string.suyu_p_upload)) }
                    if (photo != null) {
                        androidx.compose.material3.TextButton(enabled = !busy, onClick = {
                            change { com.music.vivi.account.SuyuAuth.removeAvatar(context) }
                        }) { Text(stringResource(R.string.suyu_p_remove)) }
                    }
                    if (busy) Text(stringResource(R.string.suyu_a_wait))
                    status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(enabled = !busy, onClick = {
                    change {
                        val value = draft.trim()
                        val result = com.music.vivi.account.SuyuAuth.setName(context, value)
                        if (result == null) { name = value; editing = false }
                        result
                    }
                }) { Text(stringResource(R.string.suyu_a_save)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { editing = false }) {
                    Text(stringResource(R.string.suyu_a_cancel))
                }
            }
        )
    }
}

@Composable
private fun OptionalLoginRow(icon: Int, name: String, status: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        color = SuyuColors.Field,
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFF4A4244))
            ) {
                Icon(painterResource(icon), null, Modifier.size(20.dp), tint = SuyuColors.Text1)
            }
            Spacer(Modifier.width(14.dp))
            Text(name, color = SuyuColors.Text1, style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f))
            Text("$status \u203a", color = SuyuColors.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}
