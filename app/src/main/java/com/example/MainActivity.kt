package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ThemeMode
import com.example.ui.SakinaViewModel
import com.example.ui.components.OfficialFatwaSheet
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrayerScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.SakinaTheme

enum class SakinaDestination(
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home),
    PRAYER("الصلاة", Icons.Rounded.Mosque, Icons.Outlined.Mosque),
    QURAN("القرآن", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    ADHKAR("الأذكار", Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SakinaRootApp()
        }
    }
}

@Composable
fun SakinaRootApp(vm: SakinaViewModel = viewModel()) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val nowCal by vm.nowTick.collectAsStateWithLifecycle()
    val todayLog by vm.todayPrayerLog.collectAsStateWithLifecycle()
    val recentLogs by vm.recentPrayerLogs.collectAsStateWithLifecycle()
    val qadaCounts by vm.qadaCounts.collectAsStateWithLifecycle()
    val dhikrProgress by vm.dhikrProgress.collectAsStateWithLifecycle()
    val cachedSurahs by vm.cachedSurahNumbers.collectAsStateWithLifecycle()
    val memorizedCount by vm.memorizedCount.collectAsStateWithLifecycle()
    val reviewCount by vm.reviewCount.collectAsStateWithLifecycle()
    val readerState by vm.quranReaderState.collectAsStateWithLifecycle()
    val audioState by vm.audioState.collectAsStateWithLifecycle()
    val compassReading by vm.compassReading.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val activeDhikrCategory by vm.activeDhikrCategory.collectAsStateWithLifecycle()
    val gpsMessage by vm.gpsMessage.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (prefs.themeMode) {
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.MAGHRIB_FAJR -> vm.isNightAccordingToMaghribFajr(prefs, nowCal)
    }

    val city = remember(prefs.cityId) { vm.currentCity(prefs) }
    val times = remember(prefs.cityId, prefs.customLat, prefs.customLng, prefs.calculationMethod, nowCal.get(java.util.Calendar.DAY_OF_YEAR)) {
        vm.currentPrayerTimes(prefs, nowCal)
    }
    val nextPrayer = remember(times, nowCal) { vm.currentNextPrayer(prefs, nowCal) }
    val hijri = remember(prefs.hijriOffsetDays, nowCal.get(java.util.Calendar.DAY_OF_YEAR)) {
        vm.currentHijri(prefs, nowCal)
    }
    val isRamadan = vm.isRamadanActive(prefs, nowCal)
    val qiblaAngle = remember(prefs.cityId, prefs.customLat, prefs.customLng) {
        vm.currentQiblaAngle(prefs)
    }

    var currentDest by remember { mutableStateOf(SakinaDestination.HOME) }
    var openQuranReaderOnNav by remember { mutableStateOf(false) }
    var openTasbihOnNav by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showFatwaSheet by remember { mutableStateOf(false) }

    SakinaTheme(
        darkTheme = darkTheme,
        fontScale = prefs.fontScale
    ) {
        if (currentDest != SakinaDestination.HOME) {
            BackHandler { currentDest = SakinaDestination.HOME }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            SakinaDestination.entries.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.labelAr
                                        )
                                    },
                                    label = { Text(dest.labelAr) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            SakinaDestination.entries.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.labelAr
                                        )
                                    },
                                    label = { Text(dest.labelAr) },
                                    modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentDest) {
                            SakinaDestination.HOME -> HomeScreen(
                                prefs = prefs,
                                cityName = prefs.customCityLabel ?: city.nameAr,
                                hijriDate = hijri,
                                times = times,
                                nextPrayer = nextPrayer,
                                isRamadan = isRamadan,
                                todayLog = todayLog,
                                ramadanQadaDays = qadaCounts["RAMADAN_FAST"] ?: 0,
                                nowCal = nowCal,
                                searchQuery = searchQuery,
                                searchResults = searchResults,
                                onSearchQueryChange = vm::updateSearchQuery,
                                onQuickThemeToggle = {
                                    vm.setThemeMode(if (darkTheme) ThemeMode.DAY else ThemeMode.NIGHT)
                                },
                                onOpenSettings = { showSettingsSheet = true },
                                onOpenFatwa = { showFatwaSheet = true },
                                onNavigatePrayer = { currentDest = SakinaDestination.PRAYER },
                                onNavigateQuran = { surahOpt ->
                                    if (surahOpt != null) {
                                        vm.openSurah(surahOpt)
                                        openQuranReaderOnNav = true
                                    } else {
                                        openQuranReaderOnNav = false
                                    }
                                    currentDest = SakinaDestination.QURAN
                                },
                                onNavigateAdhkar = { cat ->
                                    vm.selectDhikrCategory(cat)
                                    openTasbihOnNav = false
                                    currentDest = SakinaDestination.ADHKAR
                                },
                                onNavigateTasbih = {
                                    openTasbihOnNav = true
                                    currentDest = SakinaDestination.ADHKAR
                                },
                                onToggleTaraweeh = vm::toggleTaraweehDone,
                                onAdjustRamadanQada = { delta -> vm.adjustQada("RAMADAN_FAST", delta) }
                            )

                            SakinaDestination.PRAYER -> PrayerScreen(
                                prefs = prefs,
                                city = city,
                                times = times,
                                nextPrayer = nextPrayer,
                                qiblaAngle = qiblaAngle,
                                compassReading = compassReading,
                                todayLog = todayLog,
                                recentLogs = recentLogs,
                                qadaCounts = qadaCounts,
                                gpsMessage = gpsMessage,
                                onSelectCity = vm::selectCity,
                                onSelectMethod = vm::setCalculationMethod,
                                onSelectAdhanSound = vm::setAdhanSound,
                                onTogglePrayerAlert = vm::togglePrayerAlert,
                                onPreviewTone = vm::previewAlertTone,
                                onDetectGps = vm::detectLocationFromGps,
                                onClearGpsMessage = vm::clearGpsMessage,
                                onTogglePrayerDone = vm::togglePrayerDone,
                                onAdjustQada = vm::adjustQada
                            )

                            SakinaDestination.QURAN -> QuranScreen(
                                prefs = prefs,
                                readerState = readerState,
                                cachedSurahNumbers = cachedSurahs,
                                memorizedCount = memorizedCount,
                                reviewCount = reviewCount,
                                audioState = audioState,
                                openReaderInitially = openQuranReaderOnNav,
                                onConsumeInitialReader = { openQuranReaderOnNav = false },
                                onOpenSurah = { vm.openSurah(it) },
                                onSaveLastRead = vm::saveLastRead,
                                onToggleTafsir = vm::toggleShowTafsir,
                                onToggleHideMemorization = vm::toggleHideForMemorization,
                                onToggleMemorized = vm::toggleAyahMemorized,
                                onToggleNeedsReview = vm::toggleAyahNeedsReview,
                                onPlayAyah = vm::playAyahAudio,
                                onStopAudio = vm::stopAudio,
                                onSelectReciter = vm::selectReciter,
                                onSetKhatmaPagesDone = vm::setKhatmaPagesDone,
                                onSetKhatmaDailyTarget = vm::setKhatmaDailyTarget
                            )

                            SakinaDestination.ADHKAR -> AdhkarScreen(
                                selectedCategory = activeDhikrCategory,
                                showTasbihInitially = openTasbihOnNav,
                                dhikrProgress = dhikrProgress,
                                totalTasbihCount = prefs.totalTasbihCount,
                                onSelectCategory = vm::selectDhikrCategory,
                                onConsumeTasbihFlag = { openTasbihOnNav = false },
                                onIncrementDhikr = vm::incrementDhikr,
                                onResetDhikr = vm::resetDhikr,
                                onAddTasbihCount = vm::addTasbihCount
                            )
                        }
                    }
                }
            }

            if (showSettingsSheet) {
                SettingsBottomSheet(
                    prefs = prefs,
                    isRamadanNow = isRamadan,
                    hijriFormatted = hijri.formatted,
                    onDismiss = { showSettingsSheet = false },
                    onSelectTheme = vm::setThemeMode,
                    onFontScaleChange = vm::setFontScale,
                    onHijriOffsetChange = vm::setHijriOffset,
                    onToggleRamadanPreview = vm::setRamadanPreview,
                    onToggleReminders = vm::setReminders,
                    onOpenFatwaSheet = { showFatwaSheet = true }
                )
            }

            if (showFatwaSheet) {
                OfficialFatwaSheet(onDismiss = { showFatwaSheet = false })
            }
        }
    }
}
