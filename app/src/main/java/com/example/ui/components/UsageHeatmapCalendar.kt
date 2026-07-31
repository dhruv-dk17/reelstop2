package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UsageSession
import com.example.ui.theme.FocusGreen
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningRed
import com.example.ui.theme.WarningYellow
import java.util.Calendar

@Composable
fun UsageHeatmapCalendar(
    sessions: List<UsageSession>,
    modifier: Modifier = Modifier
) {
    // Dynamically calculate 30-day usage levels from actual Room DB session records
    val daysData = remember(sessions) {
        val now = System.currentTimeMillis()
        val dailyTotals = LongArray(30) { 0L }

        sessions.forEach { session ->
            val diffMs = now - session.startTimeTimestamp
            val dayOffset = (diffMs / (1000 * 60 * 60 * 24)).toInt()
            if (dayOffset in 0..29) {
                dailyTotals[29 - dayOffset] += session.durationSeconds
            }
        }

        dailyTotals.map { seconds ->
            val minutes = (seconds / 60).toInt()
            when {
                minutes == 0 -> 0
                minutes < 15 -> 1
                minutes < 30 -> 2
                minutes < 60 -> 3
                else -> 4
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "30-Day Activity Heatmap (Real Database History)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Grid of 7 columns for days of week
        val rows = (daysData.size + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (c in 0 until 7) {
                        val index = r * 7 + c
                        if (index < daysData.size) {
                            val level = daysData[index]
                            val tileColor = when (level) {
                                0 -> Color.White.copy(alpha = 0.05f)
                                1 -> FocusGreen.copy(alpha = 0.8f)
                                2 -> WarningYellow
                                3 -> WarningOrange
                                else -> WarningRed
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tileColor)
                                    .border(
                                        width = 0.5.dp,
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (level == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color.Black.copy(alpha = 0.7f)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("0m", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.05f)))
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(FocusGreen))
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(WarningYellow))
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(WarningOrange))
            Spacer(modifier = Modifier.width(4.dp))
            Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(WarningRed))
            Spacer(modifier = Modifier.width(6.dp))
            Text(">60m", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
