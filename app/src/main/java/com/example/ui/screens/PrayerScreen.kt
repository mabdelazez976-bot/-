package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.PrayerLogEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AdhanSound
import com.example.data.model.CalculationMethod
import com.example.data.model.CityInfo
import com.example.data.model.DailyPrayerTimes
import com.example.data.model.NextPrayerInfo
import com.example.data.model.PrayerName
import com.example.data.verified.CitiesData
import com.example.data.verified.VerifiedGuidesData
import com.example.sensors.CompassReading
import com.example.ui.components.SectionHeader
import com.example.ui.components.SourceCitationPill
import kotlin.math.abs

private enum class PrayerSubTab(val labelAr: String) {
    TIMES("المواقيت والأذان"),
    QIBLA("القبلة"),
    TRACKER("المتابعة والقضاء"),
    GUIDE("الوضوء والصلاة")
}

@Composable
fun PrayerScreen(
    prefs: UserPreferences,
    city: CityInfo,
    times: DailyPrayerTimes,
    nextPrayer: NextPrayerInfo,
    qiblaAngle: Double,
    compassReading: CompassReading,
    todayLog: PrayerLogEntity?,
    recentLogs: List<PrayerLogEntity>,
    qadaCounts: Map<String, Int>,
    gpsMessage: String?,
    onSelectCity: (String) -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onSelectAdhanSound: (AdhanSound) -> Unit,
    onTogglePrayerAlert: (PrayerName, Boolean) -> Unit,
    onPreviewTone: () -> Unit,
    onDetectGps: () -> Unit,
    onClearGpsMessage: () -> Unit,
    onTogglePrayerDone: (PrayerName) -> Unit,
    onAdjustQada: (String, Int) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(PrayerSubTab.TIMES) }
    var showCitySheet by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) onDetectGps()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("الصلاة", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        prefs.customCityLabel ?: "${city.nameAr} • ${city.countryAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { showCitySheet = true },
                        modifier = Modifier.testTag("select_city_btn")
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = "اختيار المدينة", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                            )
                        },
                        modifier = Modifier.testTag("gps_location_btn")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "تحديد الموقع تلقائياً", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            if (gpsMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onClearGpsMessage),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        gpsMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            // Sub-tab Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PrayerSubTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.labelAr, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("prayer_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                PrayerSubTab.TIMES -> PrayerTimesTab(
                    prefs = prefs,
                    city = city,
                    times = times,
                    nextPrayer = nextPrayer,
                    onTogglePrayerAlert = { prayer, enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onTogglePrayerAlert(prayer, enabled)
                    },
                    onSelectMethod = onSelectMethod,
                    onSelectAdhanSound = onSelectAdhanSound,
                    onPreviewTone = onPreviewTone,
                    onFindNearestMosque = {
                        val lat = prefs.customLat ?: city.latitude
                        val lng = prefs.customLng ?: city.longitude
                        val uri = Uri.parse("geo:$lat,$lng?q=مسجد")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                val web = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.google.com/maps/search/مسجد/@$lat,$lng,14z")
                                )
                                runCatching { context.startActivity(web) }
                            }
                    }
                )
                PrayerSubTab.QIBLA -> QiblaTab(
                    cityName = prefs.customCityLabel ?: city.nameAr,
                    qiblaAngle = qiblaAngle,
                    compass = compassReading
                )
                PrayerSubTab.TRACKER -> TrackerAndQadaTab(
                    todayLog = todayLog,
                    recentLogs = recentLogs,
                    qadaCounts = qadaCounts,
                    onTogglePrayerDone = onTogglePrayerDone,
                    onAdjustQada = onAdjustQada
                )
                PrayerSubTab.GUIDE -> WuduAndPrayerGuideTab()
            }
        }
    }

    if (showCitySheet) {
        CityPickerSheet(
            selectedCityId = prefs.cityId,
            onDismiss = { showCitySheet = false },
            onSelect = {
                onSelectCity(it)
                showCitySheet = false
            }
        )
    }
}

@Composable
private fun PrayerTimesTab(
    prefs: UserPreferences,
    city: CityInfo,
    times: DailyPrayerTimes,
    nextPrayer: NextPrayerInfo,
    onTogglePrayerAlert: (PrayerName, Boolean) -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onSelectAdhanSound: (AdhanSound) -> Unit,
    onPreviewTone: () -> Unit,
    onFindNearestMosque: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Countdown Summary Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("الصلاة القادمة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                        Text(nextPrayer.name.labelAr, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onPrimary)
                        Text(nextPrayer.timeFormatted, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            nextPrayer.countdownFormatted,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text("متبقي", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                    }
                }
            }
        }

        // Daily Prayer Times List
        items(PrayerName.entries) { prayer ->
            val isNext = nextPrayer.name == prayer
            val alertEnabled = prayer in prefs.enabledPrayerAlerts
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isNext) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = if (isNext) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        prayer.labelAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                        color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        times.formatTime(times.minutesFor(prayer)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (prayer.isObligatory) {
                        IconButton(
                            onClick = { onTogglePrayerAlert(prayer, !alertEnabled) },
                            modifier = Modifier.testTag("alert_toggle_${prayer.name.lowercase()}")
                        ) {
                            Icon(
                                if (alertEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = if (alertEnabled) "إيقاف تنبيه ${prayer.labelAr}" else "تفعيل تنبيه ${prayer.labelAr}",
                                tint = if (alertEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }
            }
        }

        // Nearest Mosque Intent Button
        item {
            OutlinedButton(
                onClick = onFindNearestMosque,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("nearest_mosque_btn"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Rounded.Mosque, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("البحث عن أقرب مسجد في الخرائط (${prefs.customCityLabel ?: city.nameAr})")
            }
        }

        // Adhan Sound Selector
        item {
            SectionHeader(title = "صوت الأذان والتنبيهات", actionLabel = "تجربة النغمة", onAction = onPreviewTone)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdhanSound.entries.forEach { sound ->
                    val selected = prefs.adhanSound == sound
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectAdhanSound(sound) },
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sound.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(sound.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "مُختار", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Calculation Authority Selector
        item {
            SectionHeader(title = "طريقة حساب المواقيت")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CalculationMethod.entries) { method ->
                    FilterChip(
                        selected = prefs.calculationMethod == method,
                        onClick = { onSelectMethod(method) },
                        label = { Text(method.labelAr, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun QiblaTab(
    cityName: String,
    qiblaAngle: Double,
    compass: CompassReading
) {
    val haptic = LocalHapticFeedback.current
    val diffFromQibla = remember(compass.azimuthDegrees, qiblaAngle) {
        val raw = abs((qiblaAngle - compass.azimuthDegrees + 540.0) % 360.0 - 180.0)
        raw
    }
    val isAligned = compass.hasSensor && diffFromQibla < 6.0
    val animatedDial by animateFloatAsState(
        targetValue = -compass.azimuthDegrees,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 120f),
        label = "qibla_dial"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isAligned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "اتجاه القبلة من $cityName",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${qiblaAngle.toInt()}° من الشمال",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        when {
                            !compass.hasSensor -> "هذا الجهاز لا يحتوي على حساس بوصلة — يمكنك استخدام الزاوية أعلاه مع أي بوصلة."
                            isAligned -> "أنت الآن متجه نحو الكعبة المشرفة"
                            else -> "أدر الهاتف حتى يتطابق سهم القبلة الذهبي مع المؤشر العلوي"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer bezel
                    drawCircle(color = surfaceColor, radius = radius, center = center)
                    drawCircle(
                        color = if (isAligned) primaryColor else outlineColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isAligned) 8f else 4f)
                    )

                    // Rotating dial
                    rotate(degrees = animatedDial, pivot = center) {
                        // Tick marks
                        for (i in 0 until 36) {
                            rotate(degrees = i * 10f, pivot = center) {
                                val tickLen = if (i % 9 == 0) 24f else 12f
                                drawLine(
                                    color = if (i == 0) goldColor else outlineColor,
                                    start = Offset(center.x, center.y - radius + 12f),
                                    end = Offset(center.x, center.y - radius + 12f + tickLen),
                                    strokeWidth = if (i % 9 == 0) 5f else 2f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        // Qibla golden pointer arrow
                        rotate(degrees = qiblaAngle.toFloat(), pivot = center) {
                            val arrowPath = Path().apply {
                                moveTo(center.x, center.y - radius + 28f)
                                lineTo(center.x - 18f, center.y - radius + 76f)
                                lineTo(center.x + 18f, center.y - radius + 76f)
                                close()
                            }
                            drawPath(arrowPath, color = goldColor)
                            drawLine(
                                color = goldColor,
                                start = center,
                                end = Offset(center.x, center.y - radius + 70f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Fixed center hub
                    drawCircle(color = primaryColor, radius = 16f, center = center)
                    drawCircle(color = goldColor, radius = 7f, center = center)
                }
            }
            if (isAligned) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "لمعايرة البوصلة بدقة، حرّك الهاتف على شكل رقم 8 بعيداً عن الأجهزة المغناطيسية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerAndQadaTab(
    todayLog: PrayerLogEntity?,
    recentLogs: List<PrayerLogEntity>,
    qadaCounts: Map<String, Int>,
    onTogglePrayerDone: (PrayerName) -> Unit,
    onAdjustQada: (String, Int) -> Unit
) {
    val obligatory = remember { PrayerName.entries.filter { it.isObligatory } }
    val completed = todayLog?.completedCount ?: 0

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("متابعة صلوات اليوم", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$completed / 5",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { completed / 5f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    obligatory.forEach { p ->
                        val done = when (p) {
                            PrayerName.FAJR -> todayLog?.fajrDone == true
                            PrayerName.DHUHR -> todayLog?.dhuhrDone == true
                            PrayerName.ASR -> todayLog?.asrDone == true
                            PrayerName.MAGHRIB -> todayLog?.maghribDone == true
                            PrayerName.ISHA -> todayLog?.ishaDone == true
                            PrayerName.SUNRISE -> false
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("track_prayer_${p.name.lowercase()}")
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTogglePrayerDone(p) },
                            color = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.labelAr, style = MaterialTheme.typography.titleMedium)
                                Icon(
                                    if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (done) "مكتملة" else "غير مكتملة",
                                    tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (recentLogs.isNotEmpty()) {
            item {
                val totalLogged = recentLogs.sumOf { it.completedCount }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "مجموع الصلوات المسجّلة مؤخراً: $totalLogged صلاة خلال ${recentLogs.size} يوم",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            SectionHeader(title = "قضاء الفوائت")
            Text(
                "سجّل الصلوات الفائتة وأنقصها كلما قضيتها — محفوظ على جهازك بدون إنترنت.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(obligatory) { p ->
            val count = qadaCounts[p.name] ?: 0
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("قضاء ${p.labelAr}", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAdjustQada(p.name, -1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "قضيت صلاة")
                        }
                        Text(
                            "$count",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onAdjustQada(p.name, 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "إضافة صلاة فائتة")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WuduAndPrayerGuideTab() {
    var guideMode by remember { mutableIntStateOf(0) } // 0 = Wudu, 1 = Prayer
    val steps = if (guideMode == 0) VerifiedGuidesData.wuduSteps else VerifiedGuidesData.prayerSteps

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { guideMode = 0 },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (guideMode == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (guideMode == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("صفة الوضوء")
                }
                Button(
                    onClick = { guideMode = 1 },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (guideMode == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (guideMode == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("صفة الصلاة")
                }
            }
        }

        items(steps) { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${step.stepNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Text(step.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(step.descriptionAr, style = MaterialTheme.typography.bodyMedium)
                        SourceCitationPill(source = step.source)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPickerSheet(
    selectedCityId: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("اختر مدينتك", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CitiesData.cities) { city ->
                    val selected = city.id == selectedCityId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(city.id) },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(city.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(city.countryAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
