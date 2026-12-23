package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChallengeType
import com.example.data.WakeLogEntity
import com.example.ui.components.challengeIconFor
import com.example.ui.theme.MonoClockFont
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    logs: List<WakeLogEntity>,
    onClearHistory: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val totalCount = logs.size
    val avgSeconds = remember(logs) {
        if (logs.isEmpty()) 0 else logs.map { it.durationSeconds }.average().toInt()
    }
    val streakDays = remember(logs) { calculateStreakDays(logs) }
    val chartData = remember(logs) { last7DaysCounts(logs) }
    val byChallenge = remember(logs) {
        logs.groupingBy { it.parsedChallengeType }.eachCount()
            .entries.sortedByDescending { it.value }
    }
    val dateFmt = remember { SimpleDateFormat("dd.MM · HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Natijalar", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Uyg'onish intizomi va shartlar tarixi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (logs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_stats_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Tarixni tozalash")
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatKpiCard(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Ketma-ket",
                    value = "$streakDays kun",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatKpiCard(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Jami",
                    value = "$totalCount",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                StatKpiCard(
                    icon = Icons.Rounded.Timer,
                    label = "O'rtacha",
                    value = "${avgSeconds}s",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day bar chart
        item {
            val primary = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceContainerHighest
            val maxVal = chartData.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("So'nggi 7 kun", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val slotW = size.width / chartData.size.coerceAtLeast(1)
                        val barW = slotW * 0.48f
                        chartData.forEachIndexed { idx, pair ->
                            val x = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = track,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                            val frac = pair.second.toFloat() / maxVal.toFloat()
                            if (frac > 0f) {
                                val h = (size.height * frac).coerceAtLeast(14.dp.toPx())
                                drawRoundRect(
                                    color = primary,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        chartData.forEach { (label, count) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Breakdown by challenge type
        if (byChallenge.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Shartlar bo'yicha", style = MaterialTheme.typography.titleLarge)
                        byChallenge.forEach { (type, count) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = challengeIconFor(type),
                                    contentDescription = type.shortTitleUz,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = type.titleUz,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$count marta",
                                    fontFamily = MonoClockFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // History list
        item {
            Text(
                text = "So'nggi uyg'onishlar",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Hali tarix mavjud emas", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Budilnik shartini bajarganingizda barcha natijalar shu yerda saqlanadi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(logs.take(30), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = challengeIconFor(log.parsedChallengeType),
                            contentDescription = log.parsedChallengeType.shortTitleUz,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.alarmLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${log.parsedChallengeType.shortTitleUz} · ${dateFmt.format(Date(log.dismissedAtMillis))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "${log.durationSeconds}s",
                                fontFamily = MonoClockFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                fontFamily = MonoClockFont,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun calculateStreakDays(logs: List<WakeLogEntity>): Int {
    if (logs.isEmpty()) return 0
    val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
    val daysWithLogs = logs.map { fmt.format(Date(it.dismissedAtMillis)) }.toSet()
    val cal = Calendar.getInstance()
    var streak = 0
    for (i in 0..365) {
        val key = fmt.format(cal.time)
        if (daysWithLogs.contains(key)) {
            streak++
        } else if (i > 0) {
            break
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

private fun last7DaysCounts(logs: List<WakeLogEntity>): List<Pair<String, Int>> {
    val keyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
    val dayNames = arrayOf("Ya", "Du", "Se", "Ch", "Pa", "Ju", "Sh")
    val counts = logs.groupingBy { keyFmt.format(Date(it.dismissedAtMillis)) }.eachCount()
    val result = mutableListOf<Pair<String, Int>>()
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    repeat(7) {
        val key = keyFmt.format(cal.time)
        val label = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
        result.add(label to (counts[key] ?: 0))
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}
