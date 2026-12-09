package com.aryannayak.globalradio

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.aryannayak.globalradio.data.Country
import com.aryannayak.globalradio.data.Library
import com.aryannayak.globalradio.data.countryFlag as flagOf
import com.aryannayak.globalradio.player.PlayerController
import com.aryannayak.globalradio.ui.BottomNav
import com.aryannayak.globalradio.ui.BrowseKind
import com.aryannayak.globalradio.ui.BrowseScreen
import com.aryannayak.globalradio.ui.ExploreScreen
import com.aryannayak.globalradio.ui.HomeScreen
import com.aryannayak.globalradio.ui.LibraryScreen
import com.aryannayak.globalradio.ui.LocalPalette
import com.aryannayak.globalradio.ui.MeridianTheme
import com.aryannayak.globalradio.ui.MiniPlayer
import com.aryannayak.globalradio.ui.PlayerScreen
import com.aryannayak.globalradio.ui.SearchScreen
import com.aryannayak.globalradio.ui.TuneScreen
import com.aryannayak.globalradio.ui.formatCount

class GlobalRadioApp : Application() {
    lateinit var library: Library
    lateinit var player: PlayerController

    override fun onCreate() {
        super.onCreate()
        library = Library(this)
        player = PlayerController(this, library.volume)
        player.connect()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val app = context.applicationContext as GlobalRadioApp
            MeridianTheme(dark = app.library.isDark) {
                Root(library = app.library, player = app.player)
            }
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data object Tune : Screen
    data object Explore : Screen
    data object Search : Screen
    data object Library : Screen
    data class CountryScreen(val country: Country) : Screen
    data class TagScreen(val tag: String) : Screen
    data class LanguageScreen(val language: String) : Screen
}

@Composable
private fun Root(library: Library, player: PlayerController) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    val backStack = remember { mutableStateListOf<Screen>() }
    var showPlayer by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(player.isPlaying) {
        if (player.isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(player.volume) {
        kotlinx.coroutines.delay(600)
        library.applyVolume(player.volume)
    }

    SideEffect {
        val window = activity?.window ?: return@SideEffect
        val insets = WindowCompat.getInsetsController(window, view)
        insets.isAppearanceLightStatusBars = !library.isDark
        insets.isAppearanceLightNavigationBars = !library.isDark
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = Color.Transparent.toArgb()
    }

    fun push(next: Screen) {
        if (next != screen) {
            backStack.add(screen)
            screen = next
        }
    }

    fun goBack() {
        if (backStack.isNotEmpty()) {
            screen = backStack.removeAt(backStack.lastIndex)
        } else {
            screen = Screen.Home
        }
    }

    fun selectTab(next: Screen) {
        backStack.clear()
        screen = next
    }

    BackHandler(enabled = showPlayer || screen != Screen.Home) {
        if (showPlayer) showPlayer = false else goBack()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                when (val current = screen) {
                    Screen.Home -> HomeScreen(
                        player = player,
                        library = library,
                        onOpenSearch = { selectTab(Screen.Search) },
                        onOpenExplore = { selectTab(Screen.Explore) },
                        onOpenTune = { selectTab(Screen.Tune) },
                        onOpenCountry = { push(Screen.CountryScreen(it)) },
                        onOpenTag = { push(Screen.TagScreen(it)) },
                        onOpenPlayer = { showPlayer = true }
                    )

                    Screen.Tune -> TuneScreen(player = player, library = library)

                    Screen.Explore -> ExploreScreen(
                        player = player,
                        library = library,
                        onOpenCountry = { push(Screen.CountryScreen(it)) },
                        onOpenTag = { push(Screen.TagScreen(it)) },
                        onOpenLanguage = { push(Screen.LanguageScreen(it)) },
                        onOpenPlayer = { showPlayer = true }
                    )

                    Screen.Search -> SearchScreen(
                        player = player,
                        library = library,
                        onOpenPlayer = { showPlayer = true }
                    )

                    Screen.Library -> LibraryScreen(
                        library = library,
                        player = player,
                        onOpenPlayer = { showPlayer = true }
                    )

                    is Screen.CountryScreen -> BrowseScreen(
                        title = current.country.name,
                        subtitle = "${formatCount(current.country.count)} STATIONS ON AIR",
                        flag = flagOf(current.country.code),
                        kind = BrowseKind.COUNTRY,
                        value = current.country.code,
                        player = player,
                        library = library,
                        onBack = { goBack() },
                        onOpenPlayer = { showPlayer = true }
                    )

                    is Screen.TagScreen -> BrowseScreen(
                        title = current.tag,
                        subtitle = "GENRE · MOOD",
                        flag = null,
                        kind = BrowseKind.TAG,
                        value = current.tag,
                        player = player,
                        library = library,
                        onBack = { goBack() },
                        onOpenPlayer = { showPlayer = true }
                    )

                    is Screen.LanguageScreen -> BrowseScreen(
                        title = current.language,
                        subtitle = "LANGUAGE",
                        flag = null,
                        kind = BrowseKind.LANGUAGE,
                        value = current.language,
                        player = player,
                        library = library,
                        onBack = { goBack() },
                        onOpenPlayer = { showPlayer = true }
                    )
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(palette.bg)
                    .navigationBarsPadding()
            ) {
                player.current?.let { station ->
                    MiniPlayer(
                        station = station,
                        playing = player.isPlaying,
                        buffering = player.isBuffering,
                        onToggle = { player.toggleCurrent() },
                        onNext = { player.next() },
                        onOpen = { showPlayer = true }
                    )
                }
                BottomNav(
                    selected = when (screen) {
                        Screen.Home -> "home"
                        Screen.Tune -> "tune"
                        Screen.Explore -> "explore"
                        Screen.Search -> "search"
                        Screen.Library -> "library"
                        else -> ""
                    },
                    onSelect = { key ->
                        when (key) {
                            "home" -> selectTab(Screen.Home)
                            "tune" -> selectTab(Screen.Tune)
                            "explore" -> selectTab(Screen.Explore)
                            "search" -> selectTab(Screen.Search)
                            "library" -> selectTab(Screen.Library)
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            PlayerScreen(
                player = player,
                library = library,
                onClose = { showPlayer = false }
            )
        }
    }
}
