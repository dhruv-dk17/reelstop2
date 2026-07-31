package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.ui.theme.FocusGreen
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.PrimaryIndigo
import com.example.ui.theme.SlateDarkBackground
import com.example.ui.theme.SlateDarkSurface
import com.example.ui.theme.YouTubeRed
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.GoalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goalViewModel: GoalViewModel,
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val goalConfig by goalViewModel.goalConfig.collectAsState()
    val trackingState by dashboardViewModel.trackingState.collectAsState()

    val currentConfig = goalConfig ?: com.example.data.model.GoalConfig()

    var reelsLimit by remember(currentConfig) { mutableFloatStateOf(currentConfig.maxReelsPerDay.toFloat()) }
    var shortsLimit by remember(currentConfig) { mutableFloatStateOf(currentConfig.maxShortsPerDay.toFloat()) }
    var minutesLimit by remember(currentConfig) { mutableFloatStateOf(currentConfig.maxMinutesPerDay.toFloat()) }
    var notificationsEnabled by remember(currentConfig) { mutableStateOf(currentConfig.isNotificationsEnabled) }

    val usedPercent = trackingState.todayGoalPercent
    val statusColor by animateColorAsState(
        targetValue = goalViewModel.getStatusColor(usedPercent),
        label = "GoalStatusColor"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Flag, contentDescription = null, tint = PrimaryIndigo)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daily Goals & Focus", fontWeight = FontWeight.Bold)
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
            // Overall Goal Progress Gauge Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TODAY'S SCROLLING BUDGET",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "$usedPercent% Used",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { (usedPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = statusColor,
                            trackColor = Color.White.copy(alpha = 0.1f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GoalMetricSummary(
                                label = "Reels Today",
                                current = "${trackingState.reelsWatchedToday}",
                                max = "${reelsLimit.toInt()}",
                                accentColor = InstagramMagenta
                            )
                            GoalMetricSummary(
                                label = "Shorts Today",
                                current = "${trackingState.shortsWatchedToday}",
                                max = "${shortsLimit.toInt()}",
                                accentColor = YouTubeRed
                            )
                            GoalMetricSummary(
                                label = "Time Spent",
                                current = "${trackingState.totalTimeTodaySeconds / 60}m",
                                max = "${minutesLimit.toInt()}m",
                                accentColor = PrimaryIndigo
                            )
                        }
                    }
                }
            }

            // Interactive Limit Sliders Configuration
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Customize Daily Limits",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Reels Limit
                        SliderItem(
                            title = "Max Instagram Reels / day",
                            valueText = "${reelsLimit.toInt()} Reels",
                            value = reelsLimit,
                            range = 10f..200f,
                            onValueChange = { reelsLimit = it },
                            accentColor = InstagramMagenta
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Shorts Limit
                        SliderItem(
                            title = "Max YouTube Shorts / day",
                            valueText = "${shortsLimit.toInt()} Shorts",
                            value = shortsLimit,
                            range = 10f..200f,
                            onValueChange = { shortsLimit = it },
                            accentColor = YouTubeRed
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Minutes Limit
                        SliderItem(
                            title = "Max Time Limit / day",
                            valueText = "${minutesLimit.toInt()} Minutes",
                            value = minutesLimit,
                            range = 10f..180f,
                            onValueChange = { minutesLimit = it },
                            accentColor = PrimaryIndigo
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Notifications Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, tint = PrimaryIndigo)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Goal Limit & Warning Alerts", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { notificationsEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = PrimaryIndigo)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                goalViewModel.updateGoalConfig(
                                    maxReels = reelsLimit.toInt(),
                                    maxShorts = shortsLimit.toInt(),
                                    maxMinutes = minutesLimit.toInt(),
                                    maxSessions = currentConfig.maxSessionsPerDay,
                                    notificationsEnabled = notificationsEnabled,
                                    breakReminderMinutes = currentConfig.breakReminderMinutes
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryIndigo),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Goal Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Attention Span Reflection Prompts & Digital Wellbeing Insights
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Lightbulb, contentDescription = null, tint = FocusGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Digital Wellbeing Reflection",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        ReflectionItem("You reduced scrolling by 24% this week!")
                        ReflectionItem("Your average session is now 8 minutes shorter.")
                        ReflectionItem("Best day this week: Tuesday (only 18 mins).")
                        ReflectionItem("Taking a 10-minute break after 15 mins restores focus by 35%.")
                    }
                }
            }

            // Achievements & Milestones
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateDarkSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD700))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Focus Milestones & Streaks",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AchievementBadge("Zen Master", "7 Days Streak", Color(0xFFFFD700), Modifier.weight(1f))
                            AchievementBadge("Scroll Slayer", "Saved >5 Hrs", PrimaryIndigo, Modifier.weight(1f))
                            AchievementBadge("Focus Champ", "Score >85", FocusGreen, Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun GoalMetricSummary(label: String, current: String, max: String, accentColor: Color) {
    Column {
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(current, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accentColor)
            Text(" / $max", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SliderItem(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
            )
        )
    }
}

@Composable
private fun ReflectionItem(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(FocusGreen)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AchievementBadge(title: String, subtitle: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
        }
    }
}
