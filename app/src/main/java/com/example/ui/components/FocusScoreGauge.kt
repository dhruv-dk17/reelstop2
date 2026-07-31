package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FocusGreen
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningRed
import com.example.ui.theme.WarningYellow

@Composable
fun FocusScoreGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    strokeWidth: Dp = 14.dp
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0, 100).toFloat(),
        animationSpec = tween(durationMillis = 1000),
        label = "GaugeScore"
    )

    val gaugeColor = when {
        score >= 80 -> FocusGreen
        score >= 60 -> WarningYellow
        score >= 40 -> WarningOrange
        else -> WarningRed
    }

    val (brainEmoji, brainLabel) = when {
        score >= 80 -> "🧠✨" to "Healthy Brain"
        score >= 60 -> "🧠⚡" to "Mild Fatigue"
        score >= 40 -> "🧠💥" to "Cracked Brain"
        else -> "🧠💀" to "Zombie Brain"
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sweepAngle = 240f
            val startAngle = 150f

            // Background Track Arc
            drawArc(
                color = Color.White.copy(alpha = 0.1f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )

            // Value Progress Arc
            val progressSweep = (animatedScore / 100f) * sweepAngle
            drawArc(
                color = gaugeColor,
                startAngle = startAngle,
                sweepAngle = progressSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = brainEmoji,
                fontSize = 22.sp
            )
            Text(
                text = "${score.coerceIn(0, 100)}",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = brainLabel.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = gaugeColor,
                letterSpacing = 1.sp
            )
        }
    }
}
