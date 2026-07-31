package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import java.util.Calendar
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShortFormPlatform
import com.example.ui.components.DayUsageData
import com.example.ui.components.UsageBarChart
import com.example.ui.components.UsageHeatmapCalendar
import com.example.ui.theme.FocusGreen
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.PrimaryIndigo
import com.example.ui.theme.SecondaryTeal
import com.example.ui.theme.SlateDarkBackground
import com.example.ui.theme.SlateDarkSurface
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.YouTubeRed
import com.example.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val sessions by viewModel.allSessions.collectAsState()
    val state by viewModel.trackingState.collectAsState()
    var selectedFilter by remember { mutableStateOf("Last 7 Days") }

    val filterOptions = listOf("Today", "Yesterday", "Last 7 Days", "Last 30 Days", "Custom Range")

    val filteredSessions = remember(sessions, selectedFilter) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis

        when (selectedFilter) {
            "Today" -> sessions.filter { it.startTimeTimestamp >= startOfToday }
            "Yesterday" -> {
                val startOfYesterday = startOfToday - (24 * 3600 * 1000L)
                sessions.filter { it.startTimeTimestamp >= startOfYesterday && it.startTimeTimestamp < startOfToday }
            }
            "Last 7 Days" -> {
                val sevenDaysAgo = now - (7 * 24 * 3600 * 1000L)
                sessions.filter { it.startTimeTimestamp >= sevenDaysAgo }
            }
            "Last 30 Days" -> {
                val thirtyDaysAgo = now - (30 * 24 * 3600 * 1000L)
                sessions.filter { it.startTimeTimestamp >= thirtyDaysAgo }
            }
            else -> sessions
        }
    }

    val barData = remember(filteredSessions) {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val igMap = mutableMapOf<String, Int>()
        val ytMap = mutableMapOf<String, Int>()
        days.forEach { igMap[it] = 0; ytMap[it] = 0 }

        val cal = Calendar.getInstance()
        filteredSessions.forEach { s ->
            cal.timeInMillis = s.startTimeTimestamp
            val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                else -> "Sun"
            }
            val mins = (s.durationSeconds / 60).toInt()
            if (s.platform == ShortFormPlatform.INSTAGRAM) {
                igMap[dayName] = (igMap[dayName] ?: 0) + mins
            } else {
                ytMap[dayName] = (ytMap[dayName] ?: 0) + mins
            }
        }

        days.map { day ->
            DayUsageData(day, igMap[day] ?: 0, ytMap[day] ?: 0)
        }
    }

    val totalMinutes = remember(filteredSessions) { filteredSessions.sumOf { it.durationSeconds / 60 } }
    val avgSessionMins = remember(filteredSessions) {
        if (filteredSessions.isEmpty()) 0L else (filteredSessions.sumOf { it.durationSeconds } / (filteredSessions.size * 60))
    }
    val totalScrollsCount = remember(filteredSessions) { filteredSessions.sumOf { it.scrollsCount } }
    val igScrollsCount = remember(filteredSessions) { filteredSessions.filter { it.platform == ShortFormPlatform.INSTAGRAM }.sumOf { it.scrollsCount } }
    val ytScrollsCount = remember(filteredSessions) { filteredSessions.filter { it.platform == ShortFormPlatform.YOUTUBE }.sumOf { it.scrollsCount } }

    val totalDurationSeconds = remember(filteredSessions) { filteredSessions.sumOf { it.durationSeconds } }
    val avgWatchSecondsPerReel = remember(totalScrollsCount, totalDurationSeconds) {
        if (totalScrollsCount <= 0) 0 else (totalDurationSeconds / totalScrollsCount).toInt()
    }
    val scrollVelocityPerMin = remember(totalScrollsCount, totalDurationSeconds) {
        val totalMins = totalDurationSeconds / 60.0
        if (totalMins <= 0) 0.0 else (totalScrollsCount / totalMins)
    }

    val brainHealthStatus = remember(totalScrollsCount) {
        when {
            totalScrollsCount < 15 -> "🧠✨ Healthy Brain"
            totalScrollsCount < 35 -> "🧠⚡ Mild Fatigue"
            totalScrollsCount < 70 -> "🧠💥 Cracked Brain"
            else -> "🧠💀 Zombie Brain"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Analytics, contentDescription = null, tint = PrimaryIndigo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analytics & Insights", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateDarkBackground)
            )
        },
        containerColor = SlateDarkBackground,
        modifier = modifier
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time Range Filter Bar
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterOptions) { option ->
                        FilterChip(
                            selected = (selectedFilter == option),
                            onClick = { selectedFilter = option },
                            label = { Text(option, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryIndigo,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }

            // Usage Bar Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Daily Consumption Breakdown ($selectedFilter)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        UsageBarChart(data = barData)
                    }
                }
            }

            // Heatmap Calendar
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        UsageHeatmapCalendar(sessions = sessions)
                    }
                }
            }

            // Comprehensive Statistics Grid
            item {
                Column {
                    Text(
                        text = "Detailed Scroll & Attention Metrics",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard("Total Scrolls", "$totalScrollsCount", "$igScrollsCount IG • $ytScrollsCount YT", FocusGreen, Modifier.weight(1f))
                        MetricCard("Screen Time", "${totalMinutes}m", "Recorded by DB", Icons.Default.Schedule, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard("Avg Reel Duration", "${avgWatchSecondsPerReel}s", "Watch time per reel", PrimaryIndigo, Modifier.weight(1f))
                        MetricCard("Scroll Velocity", String.format("%.1f/m", scrollVelocityPerMin), "Swipes per minute", WarningOrange, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard("Brain Health", brainHealthStatus, "Neuro-fatigue stage", SecondaryTeal, Modifier.weight(1f))
                        MetricCard("Focus Score", "${state.focusScoreToday}/100", "Attention resilience", PrimaryIndigo, Modifier.weight(1f))
                    }
                }
            }

            // Platform Scroll Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Platform Scroll Share",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(InstagramMagenta))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Instagram Reels: $igScrollsCount scrolls", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(YouTubeRed))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("YouTube Shorts: $ytScrollsCount scrolls", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            // Recent Session Logs
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Session History Log",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${filteredSessions.size} sessions",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (filteredSessions.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No sessions logged for $selectedFilter",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Start scrolling or tap simulate on Dashboard to track",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredSessions.take(15).forEach { session ->
                                val sessMins = session.durationSeconds / 60
                                val sessSecs = session.durationSeconds % 60
                                val velocity = if (session.durationSeconds > 0) String.format("%.1f", (session.scrollsCount * 60.0) / session.durationSeconds) else "0.0"

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(if (session.platform == ShortFormPlatform.INSTAGRAM) InstagramMagenta else YouTubeRed)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (session.platform == ShortFormPlatform.INSTAGRAM) "Instagram Reels" else "YouTube Shorts",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${session.scrollsCount} scrolls • ${sessMins}m ${sessSecs}s • Speed: $velocity/m",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Text(
                                            text = session.dateString,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    MetricCard(title, value, subtitle, PrimaryIndigo, modifier)
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.sp, color = accentColor)
        }
    }
}
