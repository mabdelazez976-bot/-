package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.data.local.CachedAyahEntity
import com.example.data.local.UserPreferences
import com.example.data.verified.QuranCatalog
import com.example.ui.QuranReaderUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceCitationPill
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalFontScale
import com.example.ui.theme.quranTextStyle

private enum class QuranTab(val labelAr: String) {
    INDEX("المصحف"),
    KHATMA("الختمة"),
    MEMORIZATION("الحفظ والمراجعة")
}

@Composable
fun QuranScreen(
    prefs: UserPreferences,
    readerState: QuranReaderUiState,
    cachedSurahNumbers: Set<Int>,
    memorizedCount: Int,
    reviewCount: Int,
    audioState: AudioPlaybackState,
    openReaderInitially: Boolean,
    onConsumeInitialReader: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onSaveLastRead: (Int, Int, Int) -> Unit,
    onToggleTafsir: () -> Unit,
    onToggleHideMemorization: () -> Unit,
    onToggleMemorized: (CachedAyahEntity) -> Unit,
    onToggleNeedsReview: (CachedAyahEntity) -> Unit,
    onPlayAyah: (CachedAyahEntity) -> Unit,
    onStopAudio: () -> Unit,
    onSelectReciter: (String) -> Unit,
    onSetKhatmaPagesDone: (Int) -> Unit,
    onSetKhatmaDailyTarget: (Int) -> Unit
) {
    var activeTab by remember { mutableStateOf(QuranTab.INDEX) }
    var isReadingSurah by remember(openReaderInitially) {
        mutableStateOf(openReaderInitially)
    }

    if (isReadingSurah) {
        BackHandler {
            isReadingSurah = false
            onConsumeInitialReader()
        }
        QuranReaderView(
            prefs = prefs,
            readerState = readerState,
            audioState = audioState,
            onBack = {
                isReadingSurah = false
                onConsumeInitialReader()
            },
            onRetry = { onOpenSurah(readerState.surahNumber) },
            onToggleTafsir = onToggleTafsir,
            onToggleHideMemorization = onToggleHideMemorization,
            onSaveLastRead = onSaveLastRead,
            onToggleMemorized = onToggleMemorized,
            onToggleNeedsReview = onToggleNeedsReview,
            onPlayAyah = onPlayAyah,
            onStopAudio = onStopAudio,
            onSelectReciter = onSelectReciter
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("القرآن الكريم", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                SourceCitationPill(source = QuranCatalog.VERIFIED_SOURCE_LABEL)
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QuranTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.labelAr) },
                        modifier = Modifier.testTag("quran_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                QuranTab.INDEX -> SurahIndexTab(
                    prefs = prefs,
                    cachedSurahNumbers = cachedSurahNumbers,
                    onOpenSurah = {
                        onOpenSurah(it)
                        isReadingSurah = true
                    }
                )
                QuranTab.KHATMA -> KhatmaPlannerTab(
                    pagesDone = prefs.khatmaPagesDone,
                    dailyTarget = prefs.khatmaDailyTarget,
                    lastSurah = prefs.lastReadSurah,
                    onSetPagesDone = onSetKhatmaPagesDone,
                    onSetDailyTarget = onSetKhatmaDailyTarget,
                    onResumeReading = {
                        onOpenSurah(prefs.lastReadSurah)
                        isReadingSurah = true
                    }
                )
                QuranTab.MEMORIZATION -> MemorizationOverviewTab(
                    memorizedCount = memorizedCount,
                    reviewCount = reviewCount,
                    onStartSurah = {
                        onOpenSurah(it)
                        isReadingSurah = true
                    }
                )
            }
        }
    }
}

@Composable
private fun SurahIndexTab(
    prefs: UserPreferences,
    cachedSurahNumbers: Set<Int>,
    onOpenSurah: (Int) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val filtered = remember(filterQuery) {
        if (filterQuery.isBlank()) QuranCatalog.surahs
        else QuranCatalog.surahs.filter {
            it.nameAr.contains(filterQuery.trim(), ignoreCase = true) ||
                it.number.toString() == filterQuery.trim()
        }
    }
    val lastMeta = remember(prefs.lastReadSurah) { QuranCatalog.findSurah(prefs.lastReadSurah) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("ابحث باسم السورة أو رقمها...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("surah_search_input")
            )
        }

        if (filterQuery.isBlank()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenSurah(prefs.lastReadSurah) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("استكمال الورد", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("سورة ${lastMeta.nameAr} • آية ${prefs.lastReadAyah}", style = MaterialTheme.typography.titleLarge)
                            Text("صفحة ${prefs.lastReadPage} من ${QuranCatalog.TOTAL_MUSHAF_PAGES}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        items(filtered, key = { it.number }) { surah ->
            val isOfflineReady = surah.number in cachedSurahNumbers || surah.number in QuranCatalog.verifiedOfflineSurahs
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("surah_item_${surah.number}")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenSurah(surah.number) },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${surah.number}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "سورة ${surah.nameAr}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${surah.revelationType} • ${surah.ayahCount} آية • جزء ${surah.startJuz}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isOfflineReady) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = "متاحة بدون إنترنت",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuranReaderView(
    prefs: UserPreferences,
    readerState: QuranReaderUiState,
    audioState: AudioPlaybackState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleTafsir: () -> Unit,
    onToggleHideMemorization: () -> Unit,
    onSaveLastRead: (Int, Int, Int) -> Unit,
    onToggleMemorized: (CachedAyahEntity) -> Unit,
    onToggleNeedsReview: (CachedAyahEntity) -> Unit,
    onPlayAyah: (CachedAyahEntity) -> Unit,
    onStopAudio: () -> Unit,
    onSelectReciter: (String) -> Unit
) {
    val meta = remember(readerState.surahNumber) { QuranCatalog.findSurah(readerState.surahNumber) }
    val fontScale = LocalFontScale.current
    var revealedAyahs by remember(readerState.surahNumber, readerState.hideForMemorization) {
        mutableStateOf(emptySet<Int>())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top Reader Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("quran_reader_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "رجوع لقائمة السور")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "سورة ${meta.nameAr}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${meta.revelationType} • ${meta.ayahCount} آية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (audioState.isPlaying || audioState.isLoading) {
                            IconButton(onClick = onStopAudio) {
                                Icon(Icons.Rounded.Stop, contentDescription = "إيقاف التلاوة", tint = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = readerState.showTafsir,
                                onClick = onToggleTafsir,
                                label = { Text("التفسير الميسر") },
                                modifier = Modifier.testTag("toggle_tafsir_chip")
                            )
                        }
                        item {
                            FilterChip(
                                selected = readerState.hideForMemorization,
                                onClick = onToggleHideMemorization,
                                leadingIcon = {
                                    Icon(
                                        if (readerState.hideForMemorization) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("وضع الحفظ") },
                                modifier = Modifier.testTag("toggle_memorization_chip")
                            )
                        }
                        items(QuranCatalog.reciters) { reciter ->
                            FilterChip(
                                selected = prefs.selectedReciterId == reciter.id,
                                onClick = { onSelectReciter(reciter.id) },
                                label = { Text(reciter.nameAr) }
                            )
                        }
                    }
                }
            }

            if (audioState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        audioState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (readerState.isLoading && readerState.ayahs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text("جاري تحميل الآيات الموثقة وحفظها للقراءة دون إنترنت...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (readerState.errorMessage != null && readerState.ayahs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(readerState.errorMessage, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("إعادة المحاولة")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (meta.number != 1 && meta.number != 9) {
                        item {
                            Text(
                                "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = quranTextStyle(fontScale).copy(fontSize = (26f * fontScale).sp),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            )
                        }
                    }

                    items(readerState.ayahs, key = { "${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                        val isPlayingThis = audioState.currentSurah == ayah.surahNumber && audioState.currentAyah == ayah.ayahNumber && audioState.isPlaying
                        val isBookmarked = prefs.lastReadSurah == ayah.surahNumber && prefs.lastReadAyah == ayah.ayahNumber
                        val isHidden = readerState.hideForMemorization && ayah.ayahNumber !in revealedAyahs

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPlayingThis) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                if (isPlayingThis) 1.5.dp else 1.dp,
                                if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Ayah Text (clickable to peek in memorization mode)
                                if (isHidden) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { revealedAyahs = revealedAyahs + ayah.ayahNumber },
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            "آية ${ayah.ayahNumber} — اضغط لإظهار الآية واختبار حفظك",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 20.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${ayah.textUthmani}  ﴿${ayah.ayahNumber}﴾",
                                        style = quranTextStyle(fontScale),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (readerState.hideForMemorization) {
                                                    revealedAyahs = revealedAyahs - ayah.ayahNumber
                                                }
                                            }
                                    )
                                }

                                AnimatedVisibility(visible = readerState.showTafsir) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                QuranCatalog.TAFSIR_SOURCE_LABEL,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                ayah.tafsirMuyassar.ifBlank { "يتوفر التفسير الميسر فور الاتصال بالإنترنت عند تحديث السورة." },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Per-ayah Controls
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onPlayAyah(ayah) }) {
                                            Icon(
                                                if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlayingThis) "إيقاف" else "استماع للآية",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { onSaveLastRead(ayah.surahNumber, ayah.ayahNumber, ayah.page) }) {
                                            Icon(
                                                if (isBookmarked) Icons.Rounded.BookmarkAdded else Icons.Rounded.Bookmark,
                                                contentDescription = "حفظ كآخر موضع للورد",
                                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = ayah.isMemorized,
                                            onClick = { onToggleMemorized(ayah) },
                                            label = { Text(if (ayah.isMemorized) "محفوظة" else "حفظ", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        FilterChip(
                                            selected = ayah.needsReview,
                                            onClick = { onToggleNeedsReview(ayah) },
                                            label = { Text("مراجعة", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SourceCitationPill(
                            source = "المصدر: ${QuranCatalog.VERIFIED_SOURCE_LABEL}",
                            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatmaPlannerTab(
    pagesDone: Int,
    dailyTarget: Int,
    lastSurah: Int,
    onSetPagesDone: (Int) -> Unit,
    onSetDailyTarget: (Int) -> Unit,
    onResumeReading: () -> Unit
) {
    val total = QuranCatalog.TOTAL_MUSHAF_PAGES
    val remaining = (total - pagesDone).coerceAtLeast(0)
    val daysRemaining = if (dailyTarget > 0) (remaining + dailyTarget - 1) / dailyTarget else 0
    val progress = (pagesDone / total.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("خطة الختمة القرآنية", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "$pagesDone من $total صفحة (${(progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    Text(
                        "المتبقي: $remaining صفحة • تُنجز الختمة بإذن الله خلال $daysRemaining يوماً بمعدل $dailyTarget صفحة يومياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onSetPagesDone(pagesDone + dailyTarget) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("أتممت ورد اليوم (+$dailyTarget صفحة)")
                    }
                    OutlinedButton(
                        onClick = onResumeReading,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("متابعة القراءة (سورة ${QuranCatalog.findSurah(lastSurah).nameAr})")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الورد اليومي المستهدف", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSetDailyTarget(dailyTarget - 2) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الصفحات")
                        }
                        Text("$dailyTarget صفحة / يوم", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { onSetDailyTarget(dailyTarget + 2) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "زيادة الصفحات")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4 to "ختمة 5 شهور", 20 to "ختمة شهر", 40 to "ختمة أسبوعين").forEach { (pages, label) ->
                            FilterChip(
                                selected = dailyTarget == pages,
                                onClick = { onSetDailyTarget(pages) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemorizationOverviewTab(
    memorizedCount: Int,
    reviewCount: Int,
    onStartSurah: (Int) -> Unit
) {
    val recommended = remember { listOf(1, 67, 18, 36, 112, 113, 114).map { QuranCatalog.findSurah(it) } }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("آيات محفوظة", style = MaterialTheme.typography.labelLarge)
                        Text("$memorizedCount", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("تحتاج مراجعة", style = MaterialTheme.typography.labelLarge)
                        Text("$reviewCount", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "سور مختارة للحفظ والمراجعة")
            Text(
                "افتح أي سورة وفعّل «وضع الحفظ» لإخفاء النص واختبار حفظك بالضغط على الآية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(recommended) { surah ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onStartSurah(surah.number) },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("سورة ${surah.nameAr}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily))
                    Text("${surah.ayahCount} آية • ابدأ ←", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
