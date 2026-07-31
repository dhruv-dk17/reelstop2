package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.YouTubeRed

data class DayUsageData(
    val dayLabel: String,
    val reelsMinutes: Int,
    val shortsMinutes: Int
)

@Composable
fun UsageBarChart(
    data: List<DayUsageData>,
    modifier: Modifier = Modifier,
    height: Int = 180
) {
    val maxVal = (data.maxOfOrNull { it.reelsMinutes + it.shortsMinutes } ?: 60).coerceAtLeast(30)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.width(12.dp).height(12.dp)) {
                drawCircle(color = InstagramMagenta)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reels", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.width(16.dp))

            Canvas(modifier = Modifier.width(12.dp).height(12.dp)) {
                drawCircle(color = YouTubeRed)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("Shorts", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(height.dp)) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val barWidth = (canvasWidth / data.size) * 0.45f
            val stepX = canvasWidth / data.size

            data.forEachIndexed { index, day ->
                val x = index * stepX + (stepX - barWidth) / 2f
                val reelsH = (day.reelsMinutes.toFloat() / maxVal) * (canvasHeight - 40f)
                val shortsH = (day.shortsMinutes.toFloat() / maxVal) * (canvasHeight - 40f)

                // Background track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.05f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, canvasHeight - 30f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // Shorts Bar (Bottom segment)
                if (shortsH > 0) {
                    drawRoundRect(
                        color = YouTubeRed,
                        topLeft = Offset(x, canvasHeight - 30f - shortsH),
                        size = Size(barWidth, shortsH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }

                // Reels Bar (Top segment stacked)
                if (reelsH > 0) {
                    drawRoundRect(
                        color = InstagramMagenta,
                        topLeft = Offset(x, canvasHeight - 30f - shortsH - reelsH),
                        size = Size(barWidth, reelsH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { day ->
                Text(
                    text = day.dayLabel,
                    modifier = Modifier.weight(1f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
