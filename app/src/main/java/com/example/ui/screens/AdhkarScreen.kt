package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.verified.AdhkarData
import com.example.ui.components.SourceCitationPill
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalFontScale

@Composable
fun AdhkarScreen(
    selectedCategory: DhikrCategory,
    showTasbihInitially: Boolean,
    dhikrProgress: Map<String, Int>,
    totalTasbihCount: Int,
    onSelectCategory: (DhikrCategory) -> Unit,
    onConsumeTasbihFlag: () -> Unit,
    onIncrementDhikr: (String, Int) -> Unit,
    onResetDhikr: (String) -> Unit,
    onAddTasbihCount: (Int) -> Unit
) {
    var showTasbih by remember(showTasbihInitially) { mutableStateOf(showTasbihInitially) }
    var situationFilter by remember { mutableStateOf<String?>(null) }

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
                Text(
                    "الأذكار والأدعية والسبحة",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "من حصن المسلم والصحيحين — مع ذكر المصدر لكل ذكر",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Category Pills + Tasbih
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DhikrCategory.entries) { cat ->
                    FilterChip(
                        selected = !showTasbih && selectedCategory == cat,
                        onClick = {
                            showTasbih = false
                            situationFilter = null
                            onConsumeTasbihFlag()
                            onSelectCategory(cat)
                        },
                        label = { Text(cat.shortAr) },
                        modifier = Modifier.testTag("adhkar_cat_${cat.name.lowercase()}")
                    )
                }
                item {
                    FilterChip(
                        selected = showTasbih,
                        onClick = { showTasbih = true },
                        leadingIcon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("السبحة") },
                        modifier = Modifier.testTag("adhkar_cat_tasbih")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (showTasbih) {
                DigitalTasbihView(
                    totalLifetimeCount = totalTasbihCount,
                    onIncrementGlobal = { onAddTasbihCount(1) }
                )
            } else {
                val baseList = remember(selectedCategory) { AdhkarData.byCategory(selectedCategory) }
                val filteredList = remember(baseList, situationFilter) {
                    if (situationFilter == null) baseList
                    else baseList.filter { item ->
                        item.situationTags.any { it.contains(situationFilter!!, ignoreCase = true) }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedCategory == DhikrCategory.SITUATIONS) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = situationFilter == null,
                                        onClick = { situationFilter = null },
                                        label = { Text("الكل") }
                                    )
                                }
                                items(listOf("قلقان", "مسافر", "امتحان", "مريض", "رزق", "ديون", "كرب", "استخارة", "مطر")) { tag ->
                                    FilterChip(
                                        selected = situationFilter == tag,
                                        onClick = { situationFilter = tag },
                                        label = { Text(tag) }
                                    )
                                }
                            }
                        }
                    }

                    // Progress Banner
                    item {
                        val doneCount = filteredList.count { (dhikrProgress[it.id] ?: 0) >= it.repeatCount }
                        val ratio = if (filteredList.isEmpty()) 0f else doneCount / filteredList.size.toFloat()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(selectedCategory.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("$doneCount / ${filteredList.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                    }

                    items(filteredList, key = { it.id }) { item ->
                        DhikrCard(
                            item = item,
                            currentCount = dhikrProgress[item.id] ?: 0,
                            onIncrement = { onIncrementDhikr(item.id, item.repeatCount) },
                            onReset = { onResetDhikr(item.id) }
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DhikrCard(
    item: DhikrItem,
    currentCount: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val fontScale = LocalFontScale.current
    val isDone = currentCount >= item.repeatCount

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            if (isDone) 1.5.dp else 1.dp,
            if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isDone) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "مكتمل", tint = MaterialTheme.colorScheme.primary)
                }
            }

            Text(
                text = item.text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = AmiriFontFamily,
                    fontSize = (22f * fontScale).sp,
                    lineHeight = (38f * fontScale).sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.virtue.isNotBlank()) {
                Text(
                    "الفضل: ${item.virtue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            SourceCitationPill(source = item.source)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrement()
                    },
                    enabled = !isDone,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("dhikr_count_${item.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        if (isDone) "تم بحمد الله (${item.repeatCount}/${item.repeatCount})"
                        else "تسجيل القراءة ($currentCount / ${item.repeatCount})"
                    )
                }

                if (currentCount > 0) {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة العداد")
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalTasbihView(
    totalLifetimeCount: Int,
    onIncrementGlobal: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedPhraseIndex by remember { mutableIntStateOf(0) }
    var sessionCount by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) }
    var pressed by remember { mutableStateOf(false) }

    val phrase = AdhkarData.tasbihPhrases[selectedPhraseIndex]
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "tasbih_scale"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdhkarData.tasbihPhrases.size) { idx ->
                    val p = AdhkarData.tasbihPhrases[idx]
                    FilterChip(
                        selected = selectedPhraseIndex == idx,
                        onClick = {
                            selectedPhraseIndex = idx
                            target = p.defaultTarget
                            sessionCount = 0
                        },
                        label = { Text(p.text, maxLines = 1) }
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        phrase.text,
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = AmiriFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        phrase.virtue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    SourceCitationPill(source = phrase.source)
                }
            }
        }

        // Large Serene Tap Circle
        item {
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .size(220.dp)
                    .scale(scale)
                    .testTag("tasbih_tap_circle")
                    .clip(CircleShape)
                    .clickable {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        sessionCount += 1
                        onIncrementGlobal()
                        pressed = false
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(4.dp, MaterialTheme.colorScheme.secondary),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$sessionCount",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = if (target > 0) "الهدف: $target" else "مفتوح",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "اضغط للتسبيح",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(33 to "33", 99 to "99", 100 to "100", 0 to "مفتوح").forEach { (valTarget, label) ->
                    FilterChip(
                        selected = target == valTarget,
                        onClick = { target = valTarget },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "إجمالي تسبيحاتك المحفوظة: $totalLifetimeCount",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = { sessionCount = 0 }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "تصفير الجلسة")
                }
            }
        }
    }
}
