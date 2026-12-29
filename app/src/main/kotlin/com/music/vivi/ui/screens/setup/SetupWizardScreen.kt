// Onboarding accent: #FF8590 | background: #151112 (same as SuyuAccountScreen)
/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalTextApi::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.music.vivi.ui.screens.setup

import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import com.music.vivi.ui.screens.account.SuyuAccountScreen
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.music.innertube.YouTube
import com.music.innertube.models.ArtistItem
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.music.vivi.BuildConfig
import com.music.vivi.R
import com.music.vivi.constants.AppLanguageKey
import com.music.vivi.constants.LanguageCodeToName
import com.music.vivi.constants.SYSTEM_DEFAULT
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.utils.safeOpenUri
import com.music.vivi.utils.rememberPreference
import com.music.vivi.utils.setAppLocale
import com.music.vivi.vivimusic.updater.getAutoUpdateCheckSetting
import com.music.vivi.vivimusic.updater.saveAutoUpdateCheckSetting
import com.music.vivi.vivimusic.updater.saveUpdateAvailableState
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.util.Locale

val GoogleSansFlex = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 100f)
        )
    )
)

private fun buildWavyRingPath(
    cx: Float,
    cy: Float,
    radius: Float,
    amplitude: Float,
    ripples: Int,
    startAngleDeg: Float = 0f,
    sweepAngleDeg: Float = 360f,
    isClosed: Boolean = true
): Path {
    val path = Path()
    val steps = (sweepAngleDeg * 1.5f).toInt().coerceAtLeast(30)
    val degToRad = (Math.PI / 180.0).toFloat()
    val startRad = startAngleDeg * degToRad
    val sweepRad = sweepAngleDeg * degToRad
    for (i in 0..steps) {
        val fraction = i.toFloat() / steps.toFloat()
        val theta = startRad + fraction * sweepRad
        val r = radius + amplitude * kotlin.math.sin(ripples * theta)
        val x = cx + r * kotlin.math.cos(theta)
        val y = cy + r * kotlin.math.sin(theta)
        if (i == 0) {
            path.moveTo(x, y)
        } else {
            path.lineTo(x, y)
        }
    }
    if (isClosed) {
        path.close()
    }
    return path
}

@Composable
fun SetupWizardScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var askSuyuLogin by rememberSaveable { mutableStateOf(false) }
    var pickedArtists by remember { mutableStateOf(listOf<ArtistItem>()) }
    var artistChoices by remember { mutableStateOf(listOf<ArtistItem>()) }
    var artistQuery by remember { mutableStateOf("") }
    var artistContinuation by remember { mutableStateOf<String?>(null) }
    var artistsLoading by remember { mutableStateOf(true) }
    var artistsLoadingMore by remember { mutableStateOf(false) }
    LaunchedEffect(artistQuery) {
        artistsLoading = true
        delay(400)
        val typed = artistQuery.trim()
        val seeds = if (typed.isNotEmpty()) {
            listOf(typed)
        } else {
            listOf("a", "e", "i", "o", "s", "m", "k", "r", "pop", "hindi", "punjabi", "hip hop")
        }
        val found = mutableListOf<ArtistItem>()
        var cont: String? = null
        for (seed in seeds) {
            val page = withContext(Dispatchers.IO) {
                YouTube.search(seed, YouTube.SearchFilter.FILTER_ARTIST).getOrNull()
            }
            found += page?.items.orEmpty().filterIsInstance<ArtistItem>()
            if (cont == null) cont = page?.continuation
        }
        artistChoices = found.distinctBy { it.id }
        artistContinuation = cont
        artistsLoading = false
    }
    if (askSuyuLogin) {
        SuyuAccountScreen(
            onDone = {
                askSuyuLogin = false
                currentStep = 5
            },
            skipLabel = "Continue without account",
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
        )
        return
    }

    var showLanguage by rememberSaveable { mutableStateOf(false) }
    val (language, onLanguageChange) = rememberPreference(key = AppLanguageKey, defaultValue = SYSTEM_DEFAULT)
    var selectedLanguage by rememberSaveable { mutableStateOf(language) }
    val currentLanguageName = remember(language) {
        if (language == SYSTEM_DEFAULT) "System default"
        else LanguageCodeToName[language] ?: language
    }

    val isGms = BuildConfig.FLAVOR.contains("gms", ignoreCase = true)
    val editionLabel = (if (isGms) "Gms Edition" else "Foss Edition") + " v${BuildConfig.VERSION_NAME}"

    var notificationsOn by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var installAllowed by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        )
    }
    var autoUpdateEnabled by rememberSaveable {
        mutableStateOf(getAutoUpdateCheckSetting(context))
    }

    var privacyText by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoadingPrivacy by remember { mutableStateOf(false) }
    var loadPrivacyFailed by remember { mutableStateOf(false) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    var showTerms by rememberSaveable { mutableStateOf(false) }
    var showPolicy by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { notificationsOn = it }

    if (showPolicy) {
        AlertDialog(
            onDismissRequest = { showPolicy = false },
            title = { Text("Terms and Privacy Policy") },
            text = {
                // Markdown ke nishaan hata kar saada text
                val plain = privacyText
                    ?.replace(Regex("\\[([^\\]]+)]\\([^)]*\\)"), "$1")
                    ?.replace(Regex("(?m)^#{1,6}\\s*|\\*\\*|`|(?m)^>\\s?"), "")
                Text(
                    text = plain ?: if (isLoadingPrivacy) "Loading..."
                    else "Unable to load. Check your internet and try again.",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton(onClick = { showPolicy = false }) { Text("Close") } },
            dismissButton = {
                if (privacyText == null && !isLoadingPrivacy) {
                    TextButton(onClick = { retryTrigger++ }) { Text("Retry") }
                }
            }
        )
    } else if (showTerms) {
        val linkStyle = TextLinkStyles(
            style = SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline
            )
        )
        val message = buildAnnotatedString {
            append("By tapping Continue, you agree to our ")
            withLink(LinkAnnotation.Clickable("terms", linkStyle) { showPolicy = true }) { append("Terms") }
            append(" and ")
            withLink(LinkAnnotation.Clickable("privacy", linkStyle) { showPolicy = true }) { append("Privacy Policy") }
            append(". SUYU checks for app updates automatically. Your music stays yours.")
        }
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text("Terms and Privacy Policy") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    showTerms = false
                    askSuyuLogin = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsOn) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) { Text("Continue") }
            }
        )
    }

    LaunchedEffect(retryTrigger) {
        if (privacyText == null) {
            isLoadingPrivacy = true
            loadPrivacyFailed = false
            withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://raw.githubusercontent.com/yuvi46-official/SUYU/main/docs/privacy/PRIVACY.md")
                    val fetched = url.openStream().bufferedReader().use { it.readText() }
                    if (fetched.isNotBlank()) {
                        privacyText = fetched
                        loadPrivacyFailed = false
                    }
                } catch (_: Exception) {
                    loadPrivacyFailed = true
                } finally {
                    isLoadingPrivacy = false
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }


    val installLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    // Extra permissions
    fun granted(permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    fun batteryIgnored() =
        (context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager)
            .isIgnoringBatteryOptimizations(context.packageName)
    fun bluetoothGranted() =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || granted(Manifest.permission.BLUETOOTH_CONNECT)

    var batteryAllowed by remember { mutableStateOf(batteryIgnored()) }
    var bluetoothAllowed by remember { mutableStateOf(bluetoothGranted()) }
    var micAllowed by remember { mutableStateOf(granted(Manifest.permission.RECORD_AUDIO)) }
    var askedAll by rememberSaveable { mutableStateOf(false) }

    fun openAppSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        )
    }

    fun askBattery() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }.onFailure { openAppSettings() }
    }

    fun openAutostart() {
        runCatching {
            context.startActivity(
                Intent().setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            )
        }.onFailure { openAppSettings() }
    }

    val allLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        notificationsOn = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            granted(Manifest.permission.POST_NOTIFICATIONS)
        bluetoothAllowed = bluetoothGranted()
        micAllowed = granted(Manifest.permission.RECORD_AUDIO)
        if (!batteryIgnored()) askBattery()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryAllowed = batteryIgnored()
                bluetoothAllowed = bluetoothGranted()
                micAllowed = granted(Manifest.permission.RECORD_AUDIO)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep = when {
            currentStep == 5 -> {
                askSuyuLogin = true
                0
            }
            currentStep == 4 -> 5
            currentStep == 3 -> 0
            else -> (currentStep - 1).coerceAtLeast(0)
        }
    }

    val bounceAnim = remember { Animatable(0f) }
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        AnimatedVisibility(
            visible = currentStep == 0,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(250))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            scope.launch {
                                bounceAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                )
                                bounceAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                        }
                    }
            ) {
                val baseWidth = 390f
                val scale = if (size.width > size.height) {
                    size.height / baseWidth
                } else {
                    size.width / baseWidth
                }

                val bounceOffset = 45f * scale * bounceAnim.value

                val topRing = buildWavyRingPath(
                    cx = size.width - (65f * scale),
                    cy = (106f * scale) - bounceOffset,
                    radius = 160f * scale,
                    amplitude = (8f + 3f * bounceAnim.value) * scale,
                    ripples = 12
                )

                val bottomRing = buildWavyRingPath(
                    cx = 139f * scale,
                    cy = size.height - (215f * scale) + bounceOffset,
                    radius = 276f * scale,
                    amplitude = (12f + 4f * bounceAnim.value) * scale,
                    ripples = 14,
                    startAngleDeg = 180f,
                    sweepAngleDeg = 180f,
                    isClosed = false
                )

                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    join = StrokeJoin.Round,
                    cap = StrokeCap.Round
                )

                val ringColor = primaryColor.copy(alpha = 0.5f)

                drawPath(path = topRing, color = ringColor, style = stroke)
                drawPath(path = bottomRing, color = ringColor, style = stroke)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            TopAppBar(
                title = {},
                navigationIcon = {
                    if (currentStep > 0) {
                        IconButton(onClick = {
                            currentStep = when {
                                currentStep == 5 -> {
                                    askSuyuLogin = true
                                    0
                                }
                                currentStep == 4 -> 5
                                currentStep == 3 -> 0
                                else -> (currentStep - 1).coerceAtLeast(0)
                            }
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_back),
                                contentDescription = stringResource(R.string.back_button_desc)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )

        val targetProgress = when (currentStep) {
            1 -> 0.25f
            2 -> 0.50f
            3 -> 0.50f
            4 -> 1.0f
            else -> 0f
        }
        val animatedProgress by animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "SetupWizardProgress"
        )
        val progressAlpha by animateFloatAsState(
            targetValue = if (currentStep > 0) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
            label = "SetupWizardProgressAlpha"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .alpha(progressAlpha)
        ) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }

        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { width -> width } + fadeIn(tween(250))) togetherWith
                        (slideOutHorizontally { width -> -width } + fadeOut(tween(200)))
                } else {
                    (slideInHorizontally { width -> -width } + fadeIn(tween(250))) togetherWith
                        (slideOutHorizontally { width -> width } + fadeOut(tween(200)))
                }.using(null)
            },
            label = "SetupWizardStepTransition",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) { step ->
            when (step) {
                0 -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF151112))
                    ) {
                        val screenHeight = maxHeight
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = screenHeight),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Spacer(Modifier.height(24.dp))

                                Text(
                                    text = "SUYU",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = GoogleSansFlex,
                                    color = Color(0xFFFF8590),
                                    letterSpacing = 2.sp
                                )

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = "Hey there,",
                                    fontSize = 48.sp,
                                    lineHeight = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = GoogleSansFlex,
                                    color = Color.White
                                )
                                Text(
                                    text = "ready to listen?",
                                    fontSize = 36.sp,
                                    lineHeight = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = GoogleSansFlex,
                                    color = Color(0xFFFF8590)
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = "Your music stays yours.",
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )

                                Spacer(Modifier.height(24.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            selectedLanguage = language
                                            showLanguage = true
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFF2A2224),
                                            contentColor = Color(0xFFFF8590)
                                        ),
                                        shapes = ButtonDefaults.shapes(
                                            shape = RoundedCornerShape(
                                                topStart = 20.dp,
                                                bottomStart = 20.dp,
                                                topEnd = 4.dp,
                                                bottomEnd = 4.dp
                                            ),
                                            pressedShape = RoundedCornerShape(
                                                topStart = 12.dp,
                                                bottomStart = 12.dp,
                                                topEnd = 4.dp,
                                                bottomEnd = 4.dp
                                            )
                                        ),
                                        modifier = Modifier.height(48.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.globe),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            selectedLanguage = language
                                            showLanguage = true
                                        },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFF2A2224),
                                            contentColor = Color.White
                                        ),
                                        shapes = ButtonDefaults.shapes(
                                            shape = RoundedCornerShape(
                                                topStart = 4.dp,
                                                bottomStart = 4.dp,
                                                topEnd = 20.dp,
                                                bottomEnd = 20.dp
                                            ),
                                            pressedShape = RoundedCornerShape(
                                                topStart = 4.dp,
                                                bottomStart = 4.dp,
                                                topEnd = 12.dp,
                                                bottomEnd = 12.dp
                                            )
                                        ),
                                        modifier = Modifier.height(48.dp),
                                        contentPadding = PaddingValues(horizontal = 18.dp)
                                    ) {
                                        Text(
                                            text = currentLanguageName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = GoogleSansFlex
                                        )
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 20.dp,
                                            bottomStart = 20.dp,
                                            topEnd = 4.dp,
                                            bottomEnd = 4.dp
                                        ),
                                        color = Color(0xFF2A2224)
                                    ) {
                                        Text(
                                            text = editionLabel,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = GoogleSansFlex,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 4.dp,
                                            bottomStart = 4.dp,
                                            topEnd = 20.dp,
                                            bottomEnd = 20.dp
                                        ),
                                        color = Color(0xFFFF8590)
                                    ) {
                                        Text(
                                            text = "By Yuvraj Urang",
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = GoogleSansFlex,
                                            color = Color(0xFF151112)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(24.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { showTerms = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFFFF8590),
                                            contentColor = Color(0xFF151112)
                                        ),
                                        shapes = ButtonDefaults.shapes(
                                            shape = RoundedCornerShape(28.dp),
                                            pressedShape = RoundedCornerShape(16.dp)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 24.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.setup_btn_get_started),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = GoogleSansFlex,
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        onClick = { showTerms = true },
                                        modifier = Modifier.size(56.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFF8590),
                                            contentColor = Color(0xFF151112)
                                        ),
                                        shapes = ButtonDefaults.shapes(
                                            shape = RoundedCornerShape(20.dp),
                                            pressedShape = RoundedCornerShape(14.dp)
                                        ),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.arrow_forward),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            3 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = stringResource(R.string.setup_community_title),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = GoogleSansFlex,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Text(
                                text = stringResource(R.string.setup_community_desc),
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(8.dp))

                            val cookieShape = MaterialShapes.Cookie7Sided.toShape()

                            ExpressiveSettingGroup(
                                items = listOf(
                                    Material3SettingsItem(
                                        title = {
                                            Text(
                                                text = stringResource(R.string.developer_name),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        description = {
                                            Surface(
                                                modifier = Modifier.padding(top = 4.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(cookieShape)
                                                            .background(MaterialTheme.colorScheme.secondary),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.check),
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSecondary,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.app_developer),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    )
                                                }
                                            }
                                        },
                                        leadingContent = {
                                            Image(
                                                painter = painterResource(R.drawable.dev),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(cookieShape),
                                                contentScale = ContentScale.Crop
                                            )
                                        },
                                        onClick = {
                                            uriHandler.safeOpenUri(context, "https://github.com/yuvi46-official")
                                        },
                                        isExternalLink = true
                                    )
                                )
                            )

                            Spacer(Modifier.height(24.dp))
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { currentStep = 4 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shapes = ButtonDefaults.shapes(
                                        shape = RoundedCornerShape(28.dp),
                                        pressedShape = RoundedCornerShape(16.dp)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 24.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.continue_action),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = GoogleSansFlex,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = { currentStep = 4 },
                                    modifier = Modifier.size(56.dp),
                                    shapes = ButtonDefaults.shapes(
                                        shape = RoundedCornerShape(20.dp),
                                        pressedShape = RoundedCornerShape(14.dp)
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.arrow_forward),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }

            5 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                ) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "Choose 3 or more artists you like",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = GoogleSansFlex,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "From YouTube Music",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = artistQuery,
                        onValueChange = { artistQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search any artist") },
                        shape = RoundedCornerShape(28.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    if (artistsLoading) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            LoadingIndicator()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            artistChoices.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    rowItems.forEach { artist ->
                                        val selected = pickedArtists.any { it.id == artist.id }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clickable {
                                                    pickedArtists = if (selected) {
                                                        pickedArtists.filter { it.id != artist.id }
                                                    } else {
                                                        pickedArtists + artist
                                                    }
                                                }
                                        ) {
                                            AsyncImage(
                                                model = artist.thumbnail,
                                                contentDescription = artist.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (selected) 3.dp else 0.dp,
                                                        color = if (selected) Color(0xFFFF8590) else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = artist.title,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                            if (artistContinuation != null) {
                                TextButton(
                                    onClick = {
                                        val token = artistContinuation ?: return@TextButton
                                        scope.launch {
                                            artistsLoadingMore = true
                                            val page = withContext(Dispatchers.IO) {
                                                YouTube.searchContinuation(token).getOrNull()
                                            }
                                            val more = page?.items.orEmpty().filterIsInstance<ArtistItem>()
                                            artistChoices = (artistChoices + more).distinctBy { it.id }
                                            artistContinuation = page?.continuation
                                            artistsLoadingMore = false
                                        }
                                    },
                                    enabled = !artistsLoadingMore,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (artistsLoadingMore) "Loading..." else "More artists")
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { if (pickedArtists.size >= 3) currentStep = 4 },
                        enabled = pickedArtists.size >= 3,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shapes = ButtonDefaults.shapes(
                            shape = RoundedCornerShape(28.dp),
                            pressedShape = RoundedCornerShape(16.dp)
                        ),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8590))
                    ) {
                        Text("Continue (${pickedArtists.size} selected)")
                    }
                    TextButton(
                        onClick = { currentStep = 4 },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip")
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            4 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Spacer(Modifier.height(24.dp))

                        Text(
                            text = run {
                                val n = com.music.vivi.account.SuyuAuth.name(context).trim()
                                if (n.isNotEmpty()) "Hello, $n" else "Enjoy your music"
                            },
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = GoogleSansFlex,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = if (pickedArtists.isEmpty()) "Enjoy your music." else "Your picks are ready.",
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (pickedArtists.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((-12).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pickedArtists.take(4).forEach { artist ->
                                    AsyncImage(
                                        model = artist.thumbnail,
                                        contentDescription = artist.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, Color(0xFFFF8590), CircleShape)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        ExpressiveSettingGroup(
                            items = listOf(
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.play),
                                    title = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_seamless_title),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = GoogleSansFlex
                                        )
                                    },
                                    description = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_seamless_desc),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                ),
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.block),
                                    title = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_adfree_title),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = GoogleSansFlex
                                        )
                                    },
                                    description = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_adfree_desc),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                ),
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.download),
                                    title = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_offline_title),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = GoogleSansFlex
                                        )
                                    },
                                    description = {
                                        Text(
                                            text = stringResource(R.string.setup_feature_offline_desc),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                            )
                        )

                        Spacer(Modifier.height(24.dp))
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onFinished() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shapes = ButtonDefaults.shapes(
                                    shape = RoundedCornerShape(28.dp),
                                    pressedShape = RoundedCornerShape(16.dp)
                                ),
                                contentPadding = PaddingValues(horizontal = 24.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setup_btn_start_listening),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = GoogleSansFlex,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = { onFinished() },
                                modifier = Modifier.size(56.dp),
                                shapes = ButtonDefaults.shapes(
                                    shape = RoundedCornerShape(20.dp),
                                    pressedShape = RoundedCornerShape(14.dp)
                                ),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_forward),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
            }
        }
        }
    }

    if (showLanguage) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val options: List<Pair<String, String>> =
            listOf(SYSTEM_DEFAULT to "System default") +
                LanguageCodeToName.map { (tag, name) -> tag to name }

        ModalBottomSheet(
            onDismissRequest = { showLanguage = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = stringResource(R.string.setup_choose_language),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.setup_choose_language_desc),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { (tag, name) ->
                        val isSelected = tag == selectedLanguage
                        val cornerRadius by animateDpAsState(
                            targetValue = if (isSelected) 32.dp else 12.dp,
                            label = "languageCornerRadius"
                        )
                        Surface(
                            onClick = { selectedLanguage = tag },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(cornerRadius),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        onLanguageChange(selectedLanguage)
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            val locale = if (selectedLanguage == SYSTEM_DEFAULT) Locale.getDefault()
                            else Locale.forLanguageTag(selectedLanguage)
                            setAppLocale(context, locale)
                        }
                        scope.launch {
                            sheetState.hide()
                        }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showLanguage = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    shapes = ButtonDefaults.shapes(
                        shape = RoundedCornerShape(36.dp),
                        pressedShape = RoundedCornerShape(24.dp)
                    )
                ) {
                    Text(
                        text = stringResource(R.string.setup_btn_apply),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = GoogleSansFlex
                    )
                }
            }
        }
    }
}
