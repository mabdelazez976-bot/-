package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PrayerLogEntity
import com.example.data.local.UserPreferences
import com.example.data.model.DailyPrayerTimes
import com.example.data.model.DhikrCategory
import com.example.data.model.HijriDate
import com.example.data.model.NextPrayerInfo
import com.example.data.model.PrayerName
import com.example.data.model.SearchResultItem
import com.example.data.util.HijriCalendarUtil
import com.example.data.verified.AdhkarData
import com.example.data.verified.QuranCatalog
import com.example.data.verified.VerifiedGuidesData
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceCitationPill
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar

@Composable
fun HomeScreen(
    prefs: UserPreferences,
    cityName: String,
    hijriDate: HijriDate,
    times: DailyPrayerTimes,
    nextPrayer: NextPrayerInfo,
    isRamadan: Boolean,
    todayLog: PrayerLogEntity?,
    ramadanQadaDays: Int,
    nowCal: Calendar,
    searchQuery: String,
    searchResults: List<SearchResultItem>,
    onSearchQueryChange: (String) -> Unit,
    onQuickThemeToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFatwa: () -> Unit,
    onNavigatePrayer: () -> Unit,
    onNavigateQuran: (Int?) -> Unit,
    onNavigateAdhkar: (DhikrCategory) -> Unit,
    onNavigateTasbih: () -> Unit,
    onToggleTaraweeh: () -> Unit,
    onAdjustRamadanQada: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var showSearchSheet by remember { mutableStateOf(false) }
    var upcomingPhaseTitle by remember { mutableStateOf<Pair<String, String>?>(null) }

    val hour = nowCal.get(Calendar.HOUR_OF_DAY)
    val isMorningTime = hour in 4..14
    val suggestedAdhkar = if (isMorningTime) DhikrCategory.MORNING else DhikrCategory.EVENING
    val dailyHadith = remember(nowCal.get(Calendar.DAY_OF_YEAR)) {
        VerifiedGuidesData.hadithOfToday(nowCal)
    }
    val lastSurah = remember(prefs.lastReadSurah) {
        QuranCatalog.findSurah(prefs.lastReadSurah)
    }

    // Contextual Sunnah Reminders
    val activeReminder = remember(hijriDate, prefs.remindKahfFriday, prefs.remindMonThuFasting, prefs.remindWhiteDays) {
        when {
            prefs.remindKahfFriday && HijriCalendarUtil.isFriday(nowCal) ->
                "تذكير يوم الجمعة" to "لا تنسَ قراءة سورة الكهف والصلاة على النبي ﷺ."
            prefs.remindWhiteDays && hijriDate.isWhiteDay ->
                "الأيام البيض (${hijriDate.day} ${hijriDate.monthNameAr})" to "سنة صيام الأيام البيض: 13 و14 و15 من كل شهر هجري."
            prefs.remindMonThuFasting && HijriCalendarUtil.isMondayOrThursday(nowCal) ->
                "تذكير صيام السنة" to "اليوم من أيام عرض الأعمال — يُستحب صيام الاثنين والخميس."
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سكينة",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "$cityName • ${hijriDate.day} ${hijriDate.monthNameAr} ${hijriDate.year} هـ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Prominent Theme Toggle Button
                        Surface(
                            modifier = Modifier
                                .testTag("theme_toggle_btn")
                                .clip(CircleShape)
                                .clickable(onClick = onQuickThemeToggle),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDark) "تفعيل الوضع النهاري" else "تفعيل الوضع الليلي",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "الإعدادات وحجم الخط",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Global Search Bar Trigger
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_bar")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showSearchSheet = true },
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "بحث",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ابحث في القرآن والأذكار أو بموقفك (قلقان، مسافر...)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Hero Next Prayer Card with Generated Mosque Art
            item {
                val heroRes = if (isDark) R.drawable.img_hero_mosque_night_1798575239496 else R.drawable.img_hero_mosque_day_1798575239868
                val previewPainter = if (LocalInspectionMode.current) painterResource(heroRes) else null

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_next_prayer_card")
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onNavigatePrayer),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        AsyncImage(
                            model = heroRes,
                            contentDescription = "خلفية مسجد هادئة",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Rich readable gradient scrim biased to the right (RTL reading side)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isDark) {
                                            listOf(
                                                Color(0x660E1716),
                                                Color(0xCC0E1716),
                                                Color(0xEB0E1716)
                                            )
                                        } else {
                                            listOf(
                                                Color(0x330F5C4A),
                                                Color(0xB80F5C4A),
                                                Color(0xE60A3E32)
                                            )
                                        }
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color(0x33D9B765),
                                    shape = RoundedCornerShape(50.dp),
                                    border = BorderStroke(1.dp, Color(0x88D9B765))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = Color(0xFFF3DFA2)
                                        )
                                        Text(
                                            text = "الصلاة القادمة",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFF3DFA2)
                                        )
                                    }
                                }
                                Text(
                                    text = nextPrayer.timeFormatted,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color(0xFFFAF6EC),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = nextPrayer.name.labelAr,
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                                        color = Color(0xFFFAF6EC)
                                    )
                                    Text(
                                        text = "اضغط لعرض المواقيت والقبلة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD5E8E2)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "متبقي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF3DFA2)
                                    )
                                    Text(
                                        text = nextPrayer.countdownFormatted,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color(0xFFFAF6EC),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Contextual Reminder Banner (Friday Kahf / Mon-Thu / White Days)
            if (activeReminder != null) {
                item {
                    val (remTitle, remBody) = activeReminder
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (HijriCalendarUtil.isFriday(nowCal)) onNavigateQuran(18)
                            },
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    remTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    remBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }

            // Ramadan Mode Dashboard Card (Auto in Hijri Month 9 or manual preview)
            item {
                AnimatedVisibility(visible = isRamadan) {
                    RamadanHomeCard(
                        times = times,
                        nextPrayer = nextPrayer,
                        nowCal = nowCal,
                        taraweehDone = todayLog?.taraweehDone == true,
                        khatmaPagesDone = prefs.khatmaPagesDone,
                        ramadanQadaDays = ramadanQadaDays,
                        onToggleTaraweeh = onToggleTaraweeh,
                        onAdjustQada = onAdjustRamadanQada,
                        onOpenQuran = { onNavigateQuran(prefs.lastReadSurah) }
                    )
                }
            }

            // Continue Wird + Morning/Evening Adhkar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Continue Wird Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("continue_wird_card")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigateQuran(prefs.lastReadSurah) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "متابعة الورد",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                "تكملة الورد",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "سورة ${lastSurah.nameAr} • آية ${prefs.lastReadAyah}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { (prefs.khatmaPagesDone / QuranCatalog.TOTAL_MUSHAF_PAGES.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }

                    // Morning/Evening Adhkar Card based on time
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("suggested_adhkar_card")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigateAdhkar(suggestedAdhkar) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isMorningTime) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                                    contentDescription = suggestedAdhkar.titleAr,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                suggestedAdhkar.titleAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (isMorningTime) "ابدأ يومك بحفظ الله" else "حصّن مساءك بالذكر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "ابدأ القراءة ←",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Daily Verified Hadith Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "حديث اليوم • ${dailyHadith.category}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                dailyHadith.narrator,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = dailyHadith.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = AmiriFontFamily,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SourceCitationPill(source = dailyHadith.source)
                    }
                }
            }

            // Large Section Buttons
            item {
                SectionHeader(title = "الأقسام الرئيسية")
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LargeSectionTile(
                            title = "الصلاة",
                            subtitle = "مواقيت، قبلة، وضوء، قضاء",
                            icon = Icons.Rounded.Mosque,
                            badge = null,
                            modifier = Modifier.weight(1f).testTag("home_section_prayer"),
                            onClick = onNavigatePrayer
                        )
                        LargeSectionTile(
                            title = "القرآن الكريم",
                            subtitle = "قراءة، استماع، تفسير، حفظ",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            badge = null,
                            modifier = Modifier.weight(1f).testTag("home_section_quran"),
                            onClick = { onNavigateQuran(null) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LargeSectionTile(
                            title = "الأذكار والأدعية",
                            subtitle = "يومية، مواقف، رقية شرعية",
                            icon = Icons.Rounded.SelfImprovement,
                            badge = null,
                            modifier = Modifier.weight(1f).testTag("home_section_adhkar"),
                            onClick = { onNavigateAdhkar(suggestedAdhkar) }
                        )
                        LargeSectionTile(
                            title = "السبحة الرقمية",
                            subtitle = "إجمالي: ${prefs.totalTasbihCount} تسبيحة",
                            icon = Icons.Rounded.TouchApp,
                            badge = null,
                            modifier = Modifier.weight(1f).testTag("home_section_tasbih"),
                            onClick = onNavigateTasbih
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        "أقسام المرحلة التالية (تُستكمل بعد اعتمادك):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UpcomingSectionChip(
                            title = "العلم والقصص",
                            icon = Icons.Rounded.AutoStories,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                upcomingPhaseTitle = "العلم والقصص" to
                                    "سيتضمن: قصص الأنبياء، السيرة النبوية، قصص الصحابة، الأربعين النووية، أسماء الله الحسنى، وأركان الإسلام والإيمان من مصادر معتمدة."
                            }
                        )
                        UpcomingSectionChip(
                            title = "أدوات",
                            icon = Icons.Rounded.Calculate,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                upcomingPhaseTitle = "الأدوات الإسلامية" to
                                    "سيتضمن: تقويم هجري شهري كامل، حاسبة زكاة المال والذهب، ودليل خطوات الحج والعمرة الموثق."
                            }
                        )
                        UpcomingSectionChip(
                            title = "الأطفال",
                            icon = Icons.Rounded.ChildCare,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                upcomingPhaseTitle = "ركن الأطفال" to
                                    "سيتضمن: قصصاً تربوية صوتية مبسطة ومسابقات دينية تفاعلية مناسبة للصغار."
                            }
                        )
                    }
                }
            }

            // Official Fatwa Redirect Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fatwa_redirect_card")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenFatwa),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "لديك سؤال فقهي أو فتوى؟",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "التطبيق لا يُفتي — اضغط للتحويل إلى دور الإفتاء الرسمية المعتمدة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "عرض جهات الإفتاء",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            query = searchQuery,
            results = searchResults,
            onQueryChange = onSearchQueryChange,
            onDismiss = { showSearchSheet = false },
            onSelectSurah = {
                showSearchSheet = false
                onNavigateQuran(it)
            },
            onSelectDhikr = {
                showSearchSheet = false
                onNavigateAdhkar(it)
            },
            onSelectPrayerGuide = {
                showSearchSheet = false
                onNavigatePrayer()
            },
            onOpenFatwa = {
                showSearchSheet = false
                onOpenFatwa()
            }
        )
    }

    if (upcomingPhaseTitle != null) {
        val (title, desc) = upcomingPhaseTitle!!
        PhasePreviewSheet(
            title = title,
            description = desc,
            onDismiss = { upcomingPhaseTitle = null }
        )
    }
}

@Composable
private fun RamadanHomeCard(
    times: DailyPrayerTimes,
    nextPrayer: NextPrayerInfo,
    nowCal: Calendar,
    taraweehDone: Boolean,
    khatmaPagesDone: Int,
    ramadanQadaDays: Int,
    onToggleTaraweeh: () -> Unit,
    onAdjustQada: (Int) -> Unit,
    onOpenQuran: () -> Unit
) {
    val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    val isFastingHours = nowMin in times.fajrMinutes until times.maghribMinutes
    val targetLabel = if (isFastingHours) "موعد الإفطار (المغرب)" else "موعد الإمساك والسحور"
    val targetTime = if (isFastingHours) times.formatTime(times.maghribMinutes) else times.formatTime(times.imsakMinutes)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ramadan_mode_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "وضع رمضان المبارك",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    targetTime,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ImsakPill("الإمساك", times.formatTime(times.imsakMinutes))
                ImsakPill("الفجر", times.formatTime(times.fajrMinutes))
                ImsakPill("الإفطار", times.formatTime(times.maghribMinutes))
            }

            Text(
                "$targetLabel • عداد الصلاة القادمة: ${nextPrayer.countdownFormatted}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleTaraweeh),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (taraweehDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("التراويح", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenQuran),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ختمة رمضان", style = MaterialTheme.typography.labelLarge)
                        Text("$khatmaPagesDone/604", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("عداد أيام قضاء الصيام:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAdjustQada(-1) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "إنقاص يوم قضاء")
                    }
                    Text(
                        "$ramadanQadaDays يوم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    IconButton(onClick = { onAdjustQada(1) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة يوم قضاء")
                    }
                }
            }
        }
    }
}

@Composable
private fun ImsakPill(label: String, time: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(time, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LargeSectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
                }
                if (badge != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun UpcomingSectionChip(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "قريباً",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalSearchSheet(
    query: String,
    results: List<SearchResultItem>,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectDhikr: (DhikrCategory) -> Unit,
    onSelectPrayerGuide: () -> Unit,
    onOpenFatwa: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "بحث شامل وبالموقف",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
                placeholder = { Text("اكتب سورة، ذكراً، أو شعورك (قلقان، امتحان، مسافر...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                )
            )

            Text(
                "مواقف شائعة:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdhkarData.quickSituations) { tag ->
                    FilterChip(
                        selected = query == tag,
                        onClick = { onQueryChange(tag) },
                        label = { Text(tag) }
                    )
                }
            }

            if (query.isNotBlank() && results.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("لم نجد نتيجة مطابقة لـ «$query».", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "إذا كان سؤالك عن حكم شرعي أو فتوى، يُرجى التوجه لإحدى جهات الإفتاء الرسمية المعتمدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenFatwa),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "فتح جهات الإفتاء الرسمية",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results) { item ->
                        when (item) {
                            is SearchResultItem.SurahResult -> {
                                SearchResultCard(
                                    badge = "قرآن",
                                    title = "سورة ${item.surah.nameAr}",
                                    subtitle = "${item.surah.revelationType} • ${item.surah.ayahCount} آية",
                                    onClick = { onSelectSurah(item.surah.number) }
                                )
                            }
                            is SearchResultItem.DhikrResult -> {
                                SearchResultCard(
                                    badge = item.dhikr.category.shortAr,
                                    title = item.dhikr.titleAr,
                                    subtitle = item.dhikr.text,
                                    onClick = { onSelectDhikr(item.dhikr.category) }
                                )
                            }
                            is SearchResultItem.HadithResult -> {
                                SearchResultCard(
                                    badge = "حديث",
                                    title = item.hadith.category,
                                    subtitle = item.hadith.text,
                                    onClick = onDismiss
                                )
                            }
                            is SearchResultItem.GuideResult -> {
                                SearchResultCard(
                                    badge = item.guideTitle,
                                    title = item.step.titleAr,
                                    subtitle = item.step.descriptionAr,
                                    onClick = onSelectPrayerGuide
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    badge: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhasePreviewSheet(
    title: String,
    description: String,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "$title • المرحلة التالية",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "بدأت هذه النسخة بالرئيسية والصلاة والقرآن والأذكار كما طلبت، وبمجرد مراجعتك وموافقتك نُكمل باقي الأقسام بنفس الجودة والهدوء.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
