package com.example.forgegen

import android.animation.ValueAnimator
import android.app.Activity
import androidx.compose.ui.platform.AndroidUiDispatcher
import kotlinx.coroutines.CancellationException
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import android.app.UiModeManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.animation.AccelerateInterpolator
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.painterResource
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.lifecycleScope
import kotlin.math.hypot
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.forgegen.ui.components.*
import com.example.forgegen.ui.screens.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// --- GLOBAL UTILITIES & SHARED COMPONENTS ---

tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
fun rememberDebounced(onClick: () -> Unit): () -> Unit {
    var lastClickTime by remember { mutableLongStateOf(0L) }
    return remember(onClick) {
        {
            val now = System.currentTimeMillis()
            if (now - lastClickTime >= 500L) {
                lastClickTime = now
                onClick()
            }
        }
    }
}

// How long the screen stays on after generating stopped, so it does not dim between two jobs.
private const val KEEP_SCREEN_ON_GRACE_MS = 3_000L

fun checkConnectivity(connectivityManager: ConnectivityManager): Boolean {
    return try {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: SecurityException) {
        true
    }
}

@Composable
fun currentConnectivityStatus(context: Context): State<Boolean> {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val isConnected = remember { mutableStateOf(checkConnectivity(connectivityManager)) }
    val wasOffline = remember { mutableStateOf(!isConnected.value) }

    val backOnlineMessage = "Back online!"

    DisposableEffect(connectivityManager) {
        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val caps = connectivityManager.getNetworkCapabilities(network)
                    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    if (hasInternet) {
                        if (wasOffline.value) {
                            Handler(Looper.getMainLooper()).post {
                                Toast.makeText(context, backOnlineMessage, Toast.LENGTH_SHORT).show()
                            }
                        }
                        isConnected.value = true
                        wasOffline.value = false
                    }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    if (hasInternet) {
                        if (wasOffline.value) {
                            Handler(Looper.getMainLooper()).post {
                                Toast.makeText(context, backOnlineMessage, Toast.LENGTH_SHORT).show()
                            }
                        }
                        isConnected.value = true
                        wasOffline.value = false
                    }
                }

                override fun onLost(network: Network) {
                    isConnected.value = false
                    wasOffline.value = true
                }
            }

        try {
            connectivityManager.registerDefaultNetworkCallback(callback)
        } catch (_: SecurityException) {
        }

        onDispose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
    return isConnected
}

@Composable
fun AppNavigation(
    viewModel: ForgeViewModel,
    navController: NavHostController,
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (context is MainActivity) {
            for (route in context.navEvents) {
                if (route == "gallery") viewModel.openGallery(GalleryMode.NORMAL)
                if (navController.currentDestination?.route != route) {
                    navController.navigate(route) { popUpTo(navController.graph.startDestinationId) }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = "main",
        enterTransition = { fadeIn(animationSpec = tween(200)) },
        exitTransition = { fadeOut(animationSpec = tween(200)) },
        popEnterTransition = { fadeIn(animationSpec = tween(200)) },
        popExitTransition = { fadeOut(animationSpec = tween(200)) },
    ) {
        composable(
            "setup",
            enterTransition = { androidx.compose.animation.slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(200)) },
            exitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) },
            popEnterTransition = { androidx.compose.animation.slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(200)) },
            popExitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) },
        ) {
            SetupScreen(viewModel, onDismiss = { navController.popBackStack() })
        }
        composable("main") { MainScreen(viewModel, navController) }
        composable(
            "gallery",
            enterTransition = { androidx.compose.animation.slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(200)) },
            exitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) },
            popEnterTransition = { androidx.compose.animation.slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(200)) },
            popExitTransition = { androidx.compose.animation.slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) }
        ) { GalleryScreen(viewModel, navController) }
        composable("gallery_stats") { GalleryStatsScreen(viewModel, navController) }
        composable("queue") { QueueScreen(viewModel, navController) }
        composable("wildcards") { WildcardsScreen(viewModel, navController) }
        composable("presets") { PresetsScreen(viewModel, navController) }
    }
}

@Composable
private fun AppLockScreen(onUnlock: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.White)
            Spacer(Modifier.height(16.dp))
            Text("App Locked", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(32.dp))
            Button(onClick = onUnlock) {
                Text("Tap to unlock")
            }
        }
    }
}

// The splash plays its animation (the hammer's strike, whose sparks form "ForgeGen" by about 0.95 s) at least this
// long, and waits for the app's own data at most SPLASH_MAX_MS; after that StartupScreen shows what the start is doing.
private const val SPLASH_MIN_MS = 1_300L
private const val SPLASH_MAX_MS = 1_500L

// How long after that the covered screen waits for the splash's exit animation before it opens without one.
private const val NO_SPLASH_MS = 800L

// The splash with other spark routes (tools/splash/gen_splash.py); one is picked for each next start.
private val SPLASH_ROUTE_THEMES =
    intArrayOf(
        R.style.Theme_ForgeGen_Starting_Route1,
        R.style.Theme_ForgeGen_Starting_Route2,
        R.style.Theme_ForgeGen_Starting_Route3,
        R.style.Theme_ForgeGen_Starting_Route4,
        R.style.Theme_ForgeGen_Starting_Route5,
        R.style.Theme_ForgeGen_Starting_Route6,
    )

/** Shows the content only inside a circle growing from the middle of the screen ([progress] 0..1). */
private fun Modifier.circularReveal(progress: () -> Float): Modifier =
    drawWithContent {
        val p = progress()
        if (p >= 1f) {
            drawContent()
        } else {
            val radius = hypot(size.width, size.height) / 2f * p
            clipPath(Path().apply { addOval(Rect(center, radius)) }) { this@drawWithContent.drawContent() }
        }
    }

/** A start slower than the splash may stay: the anvil and what the app is loading. */
@Composable
private fun StartupScreen(status: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(painter = painterResource(R.drawable.splash_anvil), contentDescription = null, modifier = Modifier.size(160.dp))
        LinearProgressIndicator(modifier = Modifier.width(120.dp).padding(top = 8.dp))
        Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f), modifier = Modifier.padding(top = 12.dp))
    }
}

// --- MAIN ACTIVITY ENTRY POINT ---

class MainActivity : ComponentActivity() {
    // Kept until the screen takes them: sent from onCreate they used to be lost (a shared flow drops what arrives
    // before anyone listens), so a share or a shortcut at a cold start did nothing.
    val navEvents = Channel<String>(Channel.BUFFERED)
    val pendingIntents = Channel<Intent>(Channel.BUFFERED)

    companion object {
        // The launcher shortcuts (long press on the icon).
        const val ACTION_OPEN_QUEUE = "com.example.forgegen.OPEN_QUEUE"
        const val ACTION_OPEN_GALLERY = "com.example.forgegen.OPEN_GALLERY"
        const val ACTION_GENERATE_AGAIN = "com.example.forgegen.GENERATE_AGAIN"
    }

    private val viewModel: ForgeViewModel by viewModels()

    // The main screen has drawn its first frame: the splash leaves only then, so the reveal shows a finished screen.
    @Volatile private var mainShown = false

    // How far the screen is revealed from the middle when the splash leaves (1 = all of it).
    private val reveal = mutableFloatStateOf(1f)

    // A theme's own way onto the main screen (3.14.0): its curtain while it opens, 0 (closed) to 1, and which one.
    private val curtain = mutableFloatStateOf(1f)
    private var curtainOf by mutableStateOf<ThemeEntrance?>(null)

    // The main screen is covered from its first frame until it opens (3.14.0): Android takes the splash away a moment
    // before it hands it over for its exit, and the finished screen used to flash up in between.
    private var covered by mutableStateOf(false)

    private fun entranceNow() = viewModel.config.value.entrance(hasPicture = ThemePicture.version(this).value != 0L)

    /** The main screen opens: in a circle from the middle, or in the chosen theme's own way (EntranceCurtain). */
    private fun openMainScreen(entrance: ThemeEntrance) {
        // AndroidUiDispatcher.Main brings Compose's frame clock, which withFrameMillis needs: on the plain main dispatcher
        // it threw and closed the app as soon as the splash left (2.0.0). Whatever happens, the screen ends up fully shown.
        lifecycleScope.launch(AndroidUiDispatcher.Main) {
            try {
                if (!ValueAnimator.areAnimatorsEnabled()) return@launch // Android's animations are switched off
                val clock = OpeningClock(entrance.openMs)
                if (entrance == ThemeEntrance.FORGE) reveal.floatValue = 0f else curtain.floatValue = 0f
                curtainOf = entrance.takeIf { it != ThemeEntrance.FORGE }
                covered = false
                do {
                    val passed = withFrameMillis { clock.at(it) }
                    if (entrance == ThemeEntrance.FORGE) {
                        reveal.floatValue = FastOutSlowInEasing.transform(passed)
                    } else {
                        curtain.floatValue = passed // each curtain has its own timing
                    }
                } while (passed < 1f)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("MainActivity", "The reveal animation failed", e)
            } finally {
                covered = false
                curtainOf = null
                reveal.floatValue = 1f
                curtain.floatValue = 1f
            }
        }
    }

    /** The splash leaves: its drawing grows and fades while the main screen opens under it. */
    private fun playSplashExit(provider: SplashScreenViewProvider) {
        val entrance = entranceNow()
        openMainScreen(entrance)
        // The themes' drawings fade almost where they are: there the curtain moves.
        val grown = if (entrance == ThemeEntrance.FORGE) 1.8f else 1.25f
        try {
            provider.iconView
                .animate()
                .scaleX(grown)
                .scaleY(grown)
                .alpha(0f)
                .setDuration(320)
                .setInterpolator(AccelerateInterpolator())
                .start()
        } catch (_: Exception) {
            // no icon on this splash (e.g. a start from a notification)
        }
        provider.view
            .animate()
            .alpha(0f)
            .setStartDelay(60)
            .setDuration(360)
            .withEndAction { provider.remove() }
            .start()
    }

    /**
     * The system plays the splash before the app runs, from the animated drawable its theme names, so the next start's
     * one is named now: the chosen theme's (3.14.0), or for the app's own look the anvil, whose sparks take another
     * route each time, never the same twice in a row (2.3.0-3).
     */
    private fun nameNextSplash(entrance: ThemeEntrance) {
        try {
            splashTheme(entrance)?.let {
                splashScreen.setSplashScreenTheme(it)
                return
            }
            val prefs = getSharedPreferences("ui", MODE_PRIVATE)
            val last = prefs.getInt("splash_route", -1)
            val next = SPLASH_ROUTE_THEMES.indices.filter { it != last }.random()
            splashScreen.setSplashScreenTheme(SPLASH_ROUTE_THEMES[next])
            prefs.edit().putInt("splash_route", next).apply()
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Could not name the next splash", e)
        }
    }

    /**
     * The system draws the splash before the app runs, in the phone's light or dark mode; telling it the app's own
     * choice (Light, Dark or System in the settings) makes the next splash match the app.
     */
    private fun syncSplashNightMode(themeMode: String) {
        val mode =
            when (themeMode) {
                THEME_DARK -> UiModeManager.MODE_NIGHT_YES
                THEME_LIGHT -> UiModeManager.MODE_NIGHT_NO
                else -> UiModeManager.MODE_NIGHT_AUTO
            }
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        if (prefs.getInt("splash_night_mode", UiModeManager.MODE_NIGHT_AUTO) == mode) return
        try {
            getSystemService(UiModeManager::class.java)?.setApplicationNightMode(mode)
            prefs.edit().putInt("splash_night_mode", mode).apply()
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Could not set the splash's night mode", e)
        }
    }

    private fun vibrateBriefly() {
        try {
            getSystemService(VibratorManager::class.java)
                ?.defaultVibrator
                ?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Could not vibrate", e)
        }
    }

    override fun onStop() {
        super.onStop()
        syncSplashNightMode(viewModel.config.value.themeMode)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            "ACTION_OPEN_SETTINGS" -> navEvents.trySend("setup")
            ACTION_OPEN_QUEUE -> navEvents.trySend("queue")
            ACTION_OPEN_GALLERY -> navEvents.trySend("gallery")
            ACTION_GENERATE_AGAIN ->
                lifecycleScope.launch {
                    viewModel.isStarted.first { it } // the last settings must be loaded
                    viewModel.queueGeneration()
                    viewModel.showToast("Queued with the last settings")
                }
            else -> pendingIntents.trySend(intent)
        }
    }

    /** "Queue", "Gallery" and "Generate Again" under a long press on the app's icon. */
    private fun publishShortcuts() {
        fun shortcut(
            id: String,
            label: String,
            longLabel: String,
            icon: Int,
            action: String,
        ) = ShortcutInfoCompat
            .Builder(this, id)
            .setShortLabel(label)
            .setLongLabel(longLabel)
            .setIcon(IconCompat.createWithResource(this, icon))
            .setIntent(Intent(this, MainActivity::class.java).setAction(action))
            .build()
        try {
            ShortcutManagerCompat.setDynamicShortcuts(
                this,
                listOf(
                    shortcut("generate", "Generate Again", "Generate with the last settings", R.drawable.ic_shortcut_generate, ACTION_GENERATE_AGAIN),
                    shortcut("queue", "Queue", "Generation queue", R.drawable.ic_shortcut_queue, ACTION_OPEN_QUEUE),
                    shortcut("gallery", "Gallery", "Server gallery", R.drawable.ic_shortcut_gallery, ACTION_OPEN_GALLERY),
                ),
            )
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Could not publish the shortcuts", e)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system splash (the animated anvil) stays until the app's own data is loaded and the main screen is drawn,
        // at most SPLASH_MAX_MS; a slower start then shows its status (StartupScreen). The server is not waited for.
        val splash = installSplashScreen()
        val splashShownAt = SystemClock.uptimeMillis()
        covered = savedInstanceState == null // a recreated screen (e.g. rotation) has no splash and does not open again
        var released = false
        splash.setKeepOnScreenCondition {
            val shownFor = SystemClock.uptimeMillis() - splashShownAt
            val keep = shownFor < SPLASH_MIN_MS || (!(viewModel.isStarted.value && mainShown) && shownFor < SPLASH_MAX_MS)
            if (!keep && !released) {
                released = true
                // Without a splash (some starts have none) nobody calls playSplashExit: the screen opens by itself.
                lifecycleScope.launch {
                    delay(NO_SPLASH_MS)
                    if (covered) openMainScreen(entranceNow())
                }
            }
            keep
        }
        splash.setOnExitAnimationListener { provider -> playSplashExit(provider) }

        super.onCreate(savedInstanceState)
        ForgeSettingsManager.applyCachedThemeMode(this)
        lifecycleScope.launch { viewModel.initializeApp() }

        // A recreated screen (e.g. rotation) gets the same intent again: it was handled already.
        if (savedInstanceState == null) intent?.let { handleIntent(it) }
        publishShortcuts()

        setContent {
            val context = LocalContext.current
            val viewModel: ForgeViewModel = viewModel()
            val isStarted by viewModel.isStarted.collectAsStateWithLifecycle()
            val config by viewModel.config.collectAsStateWithLifecycle()
            val activity = context.findActivity() ?: return@setContent

            // Capture incoming Android Share Intents containing images and extract generation parameters.
            LaunchedEffect(Unit) {
                for (receivedIntent in pendingIntents) {
                    // Shared text becomes the prompt (after the start, so the saved state does not overwrite it).
                    if (receivedIntent.action == Intent.ACTION_SEND && receivedIntent.type?.startsWith("text/") == true) {
                        val text = receivedIntent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            viewModel.isStarted.first { it }
                            viewModel.updateState { it.copy(positivePrompt = text) }
                            viewModel.showToast("Prompt taken from the shared text")
                        }
                        continue
                    }
                    if (receivedIntent.action == Intent.ACTION_SEND && receivedIntent.type?.startsWith("image/") == true) {
                        val uri = receivedIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                        if (uri != null) {
                            launch(Dispatchers.IO) {
                                val metadata = viewModel.extractMetadataFromUri(uri)
                                withContext(Dispatchers.Main) {
                                    if (metadata != null) {
                                        viewModel.setImportedImageMetadata(metadata)
                                    } else {
                                        viewModel.showToast("No generation data found in this image.")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            DisposableEffect(context) {
                val receiver =
                    object : BroadcastReceiver() {
                        override fun onReceive(
                            context: Context?,
                            intent: Intent?,
                        ) {
                            // GenerationService handles "Exit App" (notifications, service, process); the activity
                            // only has to leave Recents before the process ends.
                            if (intent?.action == GenerationService.ACTION_EXIT_APP) {
                                activity.finishAndRemoveTask()
                            }
                        }
                    }
                val filter = IntentFilter(GenerationService.ACTION_EXIT_APP)
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                onDispose { context.unregisterReceiver(receiver) }
            }

            // Locked whenever "App Lock" is on and the app has not been unlocked since it was last left.
            val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_START) {
                            viewModel.setAppForegroundState(true)
                        } else if (event == Lifecycle.Event.ON_STOP) {
                            viewModel.setAppForegroundState(false)
                            // Rotating also stops the activity; that must not lock the app.
                            if (!activity.isChangingConfigurations) viewModel.lockApp()
                        }
                    }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val requestUnlock: () -> Unit = {
                if (AppLock.isAvailable(activity)) {
                    AppLock.authenticate(activity, allowBiometrics = config.useBiometricLock, title = "Unlock ForgeGen") {
                        viewModel.markUnlocked()
                    }
                } else {
                    // The phone lock was removed, so there is nothing to check against; don't lock the user out for good.
                    viewModel.markUnlocked()
                }
            }
            // Ask right away instead of waiting for a tap: once per lock, and only while the app is on screen.
            LaunchedEffect(isLocked) {
                if (isLocked) lifecycleOwner.lifecycle.withResumed { requestUnlock() }
            }
            // With the lock on, or "Hide App in Recents", keep the app's content out of the Recents preview (Android 13+).
            LaunchedEffect(config.useNativeSecurity, config.hideInRecents) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    activity.setRecentsScreenshotEnabled(!(config.useNativeSecurity || config.hideInRecents))
                }
            }
            // "Block Screenshots": no screenshots or screen recordings of the app (and a blank Recents preview).
            LaunchedEffect(config.blockScreenshots) {
                if (config.blockScreenshots) {
                    activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val isOnline by currentConnectivityStatus(this)
            val isServerBusy by viewModel.isServerBusy.collectAsStateWithLifecycle()
            val isQueueActive by viewModel.isQueueActive.collectAsStateWithLifecycle()
            val isWaitingForSchedule by viewModel.isWaitingForSchedule.collectAsStateWithLifecycle()

            // "Keep Screen On" only while images are being generated (it used to keep the screen on whenever the app
            // was open); the grace period keeps the screen from dimming in the moment between two jobs.
            // Not while the queue only waits for its scheduled start ("Start at"), maybe for hours.
            val keepScreenOn = config.keepScreenOn && ((isQueueActive && !isWaitingForSchedule) || isServerBusy)
            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    delay(KEEP_SCREEN_ON_GRACE_MS)
                    activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val systemDark = isSystemInDarkTheme()
            val darkTheme =
                when (config.themeMode) {
                    THEME_DARK -> true
                    THEME_LIGHT -> false
                    else -> systemDark
                }
            // The theme (3.13.0): its colours, and the art behind the screens (ForgeStyle, ThemeBackdrop).
            val pictureVersion = if (config.wantsOwnPicture) ThemePicture.version(this).collectAsStateWithLifecycle().value else 0L
            val style =
                remember(
                    darkTheme,
                    config.themeStyle,
                    config.themeElement,
                    config.themeHero,
                    config.themePictureDim,
                    config.themePictureColor,
                    config.themeColorsFromPicture,
                    pictureVersion != 0L,
                ) { forgeStyle(config, darkTheme, hasPicture = pictureVersion != 0L) }
            // The next start opens in the theme chosen now, also when it is changed in the settings.
            val entrance = config.entrance(hasPicture = pictureVersion != 0L)
            LaunchedEffect(isStarted, entrance) { if (isStarted) nameNextSplash(entrance) }
            val defaultTypography = remember { forgeTypography() }
            val defaultShapes = remember { forgeShapes() }

            // One launcher queues the system dialogs, after startup and the app lock, without overlapping prompts.
            val permissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
                    if (grants[LocalNetworkPermission.PERMISSION] == true) viewModel.reconnect()
                }
            var startupPermissionsChecked by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(isStarted, isLocked) {
                if (!isStarted || isLocked || startupPermissionsChecked) return@LaunchedEffect
                lifecycleOwner.lifecycle.withResumed {
                    startupPermissionsChecked = true
                    val permissions =
                        buildList {
                            if (Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(this@MainActivity, "android.permission.POST_NOTIFICATIONS") !=
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                add("android.permission.POST_NOTIFICATIONS")
                            }
                            if (LocalNetworkPermission.shouldRequestAtStartup(this@MainActivity)) {
                                LocalNetworkPermission.markRequested(this@MainActivity)
                                add(LocalNetworkPermission.PERMISSION)
                            }
                        }
                    if (permissions.isNotEmpty()) permissionLauncher.launch(permissions.toTypedArray())
                }
            }

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            // The phone's network came back: the server may be reachable again (a new minute of tries).
            LaunchedEffect(isOnline) { if (isOnline) viewModel.reconnect() }

            // "Vibrate on Batch Finish": a short vibration when a batch is done while the app is on screen.
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            LaunchedEffect(Unit) {
                viewModel.batchFinished.collect {
                    if (viewModel.config.value.vibrateOnFinish && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        vibrateBriefly()
                    }
                }
            }

            // Global Toast event bus
            LaunchedEffect(Unit) {
                viewModel.toastMessage.collect { message ->
                    android.widget.Toast
                        .makeText(context, message, android.widget.Toast.LENGTH_LONG)
                        .show()
                }
            }

            ForgeTheme(style, defaultTypography, defaultShapes) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxSize().circularReveal { reveal.floatValue },
                        color = style.solid,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        if (style.hasBackdrop) {
                            // Still while the queue works: hours of generating should not also draw a moving background.
                            val moving = config.themeMotion && !isQueueActive && !isServerBusy
                            ThemeBackdrop(style, moving, veil = veilOf(currentRoute))
                        }
                        if (isStarted) {
                            // Settings > Features > Model and LoRA Pictures (3.4.0), for every list with such pictures.
                            CompositionLocalProvider(LocalResourcePictures provides config.resourcePictures) {
                                AppNavigation(viewModel = viewModel, navController = navController)
                            }
                            LaunchedEffect(Unit) {
                                withFrameNanos { } // drawn once: the splash may leave
                                mainShown = true
                            }
                        } else {
                            // The start took longer than the splash may stay: say what it is doing.
                            val initStatus by ForgeSettingsManager.initStatus.collectAsStateWithLifecycle()
                            StartupScreen(initStatus)
                        }
                    }

                    // The app stopped looking for the server (a minute without an answer), or the connection status was
                    // tapped: its address, the saved profiles, a test and another try. Closing it keeps the app usable.
                    val connection by viewModel.connection.collectAsStateWithLifecycle()
                    val serverDialogRequested by viewModel.serverDialogRequested.collectAsStateWithLifecycle()
                    var offlineDialogClosed by rememberSaveable { mutableStateOf(false) }
                    LaunchedEffect(connection) { if (connection != ServerConnection.OFFLINE) offlineDialogClosed = false }
                    val offline = connection == ServerConnection.OFFLINE
                    if (isStarted && !isLocked && (serverDialogRequested || (offline && !offlineDialogClosed))) {
                        ServerConnectionDialog(
                            viewModel = viewModel,
                            offline = offline,
                            phoneOnline = isOnline,
                            onDismiss = {
                                viewModel.closeServerDialog()
                                if (offline) offlineDialogClosed = true
                            },
                            onOpenSettings = {
                                viewModel.closeServerDialog()
                                if (offline) offlineDialogClosed = true
                                navController.navigate("setup")
                            },
                        )
                    }

                    val isRestoringPrompt by viewModel.isRestoringPrompt.collectAsStateWithLifecycle()
                    var showPromptCancel by remember { mutableStateOf(false) }

                    LaunchedEffect(isRestoringPrompt) {
                        if (isRestoringPrompt == IndicatorState.LOADING) {
                            showPromptCancel = false
                            kotlinx.coroutines.delay(3000)
                            showPromptCancel = true
                        } else {
                            showPromptCancel = false
                        }
                    }

                    val shownRestoreState = rememberLastActive(isRestoringPrompt, IndicatorState.IDLE)
                    AnimatedVisibility(
                        visible = isRestoringPrompt != IndicatorState.IDLE,
                        modifier = Modifier.zIndex(100f),
                        enter = fadeIn(tween(OVERLAY_FADE_MS)),
                        exit = fadeOut(tween(OVERLAY_FADE_MS)),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .clickable(enabled = false) {},
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedStatusIndicator(state = shownRestoreState)
                                Spacer(modifier = Modifier.height(16.dp))

                                val statusText =
                                    when (shownRestoreState) {
                                        IndicatorState.SUCCESS -> "Successfully recovered!"
                                        IndicatorState.ERROR -> "Failed to recover."
                                        else -> "Recovering prompt..."
                                    }

                                Text(statusText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)

                                if (showPromptCancel) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    OutlinedButton(onClick = { viewModel.cancelPromptRestore() }) {
                                        Text("Cancel", color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // An update downloads in the background (UpdateDownloadService): its progress is a notification and
                    // a card in Settings > Updates, not a dialog blocking the app (2.3.0-1).

                    // GLOBAL ALERTIMPORT DIALOG FOR INCOMING SHARED IMAGES
                    val importedImageMetadata by viewModel.importedImageMetadata.collectAsStateWithLifecycle()
                    if (importedImageMetadata != null && !isLocked) {
                        AppMetadataAlertDialog(
                            metadata = importedImageMetadata,
                            onDismiss = { viewModel.setImportedImageMetadata(null) },
                            onApplyPrompt = { pos, neg ->
                                viewModel.updateState { it.copy(positivePrompt = pos, negativePrompt = neg) }
                                viewModel.setImportedImageMetadata(null)
                                viewModel.showToast("Applied Prompts")
                            },
                            onApplyModel = { modelName ->
                                viewModel.changeCheckpoint(modelName)
                                viewModel.setImportedImageMetadata(null)
                                viewModel.showToast("Applied Model: $modelName")
                            },
                            onApplyLoras = { loras ->
                                loras.forEach { loraTag ->
                                    val loraName = loraTag.substringAfter("<lora:").substringBefore(":")
                                    if (loraName.isNotEmpty()) viewModel.appendLora(loraName)
                                }
                                viewModel.setImportedImageMetadata(null)
                                viewModel.showToast("Applied LoRAs")
                            },
                        )
                    }

                    // WHAT'S NEW after an update, once the app is unlocked and past the start animation: a floating bar
                    // at the top (3.0.0), and the notes when "Show" is tapped.
                    val whatsNew by viewModel.whatsNew.collectAsStateWithLifecycle()
                    val whatsNewBar by viewModel.whatsNewBar.collectAsStateWithLifecycle()
                    val whatsNewOpen by viewModel.whatsNewOpen.collectAsStateWithLifecycle()
                    val canShowWhatsNew = !isLocked && isStarted && currentRoute != null
                    WhatsNewBar(
                        visible = canShowWhatsNew && whatsNewBar && whatsNew != null,
                        version = viewModel.whatsNewVersion,
                        onShown = { viewModel.markWhatsNewSeen() },
                        onShow = { viewModel.openWhatsNew() },
                        onClose = { viewModel.hideWhatsNewBar() },
                        modifier = Modifier.align(Alignment.TopCenter).zIndex(90f),
                    )
                    whatsNew?.let { notes ->
                        if (canShowWhatsNew && whatsNewOpen) {
                            WhatsNewDialog(markdown = notes, onDismiss = { viewModel.dismissWhatsNew() })
                        }
                    }

                    // APP LOCK: laid over the app instead of replacing it. The old lock removed the whole UI, so
                    // every unlock rebuilt the app from the start screen and lost the current screen and state.
                    // Its own window also keeps it above dialogs that were open when the app was left.
                    if (isLocked) {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                        Dialog(
                            onDismissRequest = { activity.moveTaskToBack(true) }, // Back leaves the app, still locked
                            properties =
                                DialogProperties(
                                    dismissOnClickOutside = false,
                                    usePlatformDefaultWidth = false,
                                ),
                        ) {
                            AppLockScreen(onUnlock = requestUnlock)
                        }
                    }

                    if (covered) Spacer(Modifier.fillMaxSize().zIndex(200f).background(entranceGround(entrance, darkTheme)))
                    // The chosen theme's curtain, opening onto all of this right after the splash (3.14.0).
                    curtainOf?.let { opening ->
                        EntranceCurtain(
                            opening,
                            darkTheme,
                            style.colors.primary to style.colors.secondary,
                            Modifier.zIndex(200f),
                        ) { curtain.floatValue }
                    }
                }
            }
        }
    }
}
