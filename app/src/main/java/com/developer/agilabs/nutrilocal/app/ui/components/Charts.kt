package com.developer.agilabs.nutrilocal.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.developer.agilabs.nutrilocal.app.model.DailyCaloriePoint
import com.developer.agilabs.nutrilocal.app.model.DailyStepPoint
import com.developer.agilabs.nutrilocal.app.model.WeightLog
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiHealthy
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiObese
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiOverweight
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiUnderweight
import com.developer.agilabs.nutrilocal.app.ui.theme.CoralAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CalorieRing(
    consumedKcal: Double,
    targetKcal: Double,
    modifier: Modifier = Modifier,
    burnedKcal: Double = 0.0,
    includeBurnInBudget: Boolean = false,
    size: Dp = 164.dp,
    strokeWidth: Dp = 14.dp
) {
    val effectiveTarget = max(targetKcal + if (includeBurnInBudget) burnedKcal else 0.0, 1.0)
    val rawRatio = (consumedKcal / effectiveTarget).toFloat()
    val animatedRatio by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "calorieRing"
    )
    val isOver = consumedKcal > effectiveTarget
    val remaining = (effectiveTarget - consumedKcal).roundToInt()

    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = if (isOver) CoralAccent else primary

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animatedRatio > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = 135f,
                    sweepAngle = 270f * animatedRatio,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isOver) "${-remaining}" else "$remaining",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOver) CoralAccent else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isOver) "kcal over" else "kcal left",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    valueG: Double,
    goalG: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ratio by animateFloatAsState(
        targetValue = (valueG / max(goalG, 1)).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "macro_$label"
    )
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${valueG.roundToInt()}/${goalG}g",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun BmiGauge(
    bmi: Double,
    modifier: Modifier = Modifier
) {
    val minBmi = 14f
    val maxBmi = 38f
    val clamped = bmi.toFloat().coerceIn(minBmi, maxBmi)
    val animatedBmi by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(650),
        label = "bmiNeedle"
    )
    val needleColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(156.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .padding(horizontal = 18.dp)
        ) {
            val stroke = 20.dp.toPx()
            val arcWidth = min(size.width - stroke, (size.height - stroke) * 1.9f)
            val arcLeft = (size.width - arcWidth) / 2f
            val arcTop = size.height - arcWidth / 2f - 6.dp.toPx()
            val arcSize = Size(arcWidth, arcWidth)

            fun angleFor(b: Float): Float {
                val frac = (b - minBmi) / (maxBmi - minBmi)
                return 180f + frac * 180f
            }

            val segments = listOf(
                Triple(14f, 18.5f, BmiUnderweight),
                Triple(18.5f, 25f, BmiHealthy),
                Triple(25f, 30f, BmiOverweight),
                Triple(30f, 38f, BmiObese)
            )
            segments.forEach { (start, end, color) ->
                val aStart = angleFor(start)
                val aSweep = angleFor(end) - aStart - 1.5f
                drawArc(
                    color = color,
                    startAngle = aStart,
                    sweepAngle = aSweep,
                    useCenter = false,
                    topLeft = Offset(arcLeft, arcTop),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }

            // Needle
            val rad = angleFor(animatedBmi) * PI / 180.0
            val cx = arcLeft + arcWidth / 2f
            val cy = arcTop + arcWidth / 2f
            val r = arcWidth / 2f - stroke * 0.1f
            val tipX = cx + (r * cos(rad)).toFloat()
            val tipY = cy + (r * sin(rad)).toFloat()

            drawLine(
                color = needleColor,
                start = Offset(cx, cy),
                end = Offset(tipX, tipY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = needleColor, radius = 8.dp.toPx(), center = Offset(cx, cy))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 0.dp)
        ) {
            Text(
                text = "%.1f".format(bmi),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "BMI (kg/m²)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeightTrendChart(
    logs: List<WeightLog>,
    targetWeightKg: Double,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (logs.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log your weight to see your trend curve",
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    val allValues = logs.map { it.weightKg } + targetWeightKg
    val rawMin = allValues.minOrNull() ?: 60.0
    val rawMax = allValues.maxOrNull() ?: 80.0
    val pad = max(1.5, (rawMax - rawMin) * 0.18)
    val minY = rawMin - pad
    val maxY = rawMax + pad
    val spanY = max(maxY - minY, 1.0)
    val fmt = DateTimeFormatter.ofPattern("d MMM")

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 38.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
            ) {
                // Horizontal grid lines
                for (i in 0..2) {
                    val y = size.height * i / 2f
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }

                // Target weight dashed line
                val targetFrac = ((targetWeightKg - minY) / spanY).toFloat().coerceIn(0f, 1f)
                val targetY = size.height * (1f - targetFrac)
                drawLine(
                    color = BmiHealthy.copy(alpha = 0.7f),
                    start = Offset(0f, targetY),
                    end = Offset(size.width, targetY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                val points = logs.mapIndexed { idx, w ->
                    val x = if (logs.size == 1) size.width / 2f else size.width * idx / (logs.size - 1).toFloat()
                    val yFrac = ((w.weightKg - minY) / spanY).toFloat().coerceIn(0f, 1f)
                    Offset(x, size.height * (1f - yFrac))
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val cur = points[i]
                            val midX = (prev.x + cur.x) / 2f
                            cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, size.height)
                        lineTo(points.first().x, size.height)
                        close()
                    }
                    drawPath(
                        fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
                    drawPath(
                        linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                points.forEach { pt ->
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                }
            }

            // Y axis min/mid/max labels
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${"%.0f".format(maxY)}", style = MaterialTheme.typography.labelSmall, color = labelColor)
                Spacer(Modifier.height(50.dp))
                Text("${"%.0f".format((maxY + minY) / 2)}", style = MaterialTheme.typography.labelSmall, color = labelColor)
                Spacer(Modifier.height(50.dp))
                Text("${"%.0f".format(minY)}", style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp, end = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val firstLbl = runCatching { LocalDate.parse(logs.first().date).format(fmt) }.getOrDefault(logs.first().date)
            val lastLbl = runCatching { LocalDate.parse(logs.last().date).format(fmt) }.getOrDefault(logs.last().date)
            Text(firstLbl, style = MaterialTheme.typography.labelSmall, color = labelColor)
            Text("Goal: ${"%.1f".format(targetWeightKg)} kg", style = MaterialTheme.typography.labelSmall, color = BmiHealthy, fontWeight = FontWeight.SemiBold)
            if (logs.size > 1) {
                Text(lastLbl, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

@Composable
fun CalorieAdherenceChart(
    points: List<DailyCaloriePoint>,
    targetKcal: Double,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) return
    val maxVal = max(targetKcal * 1.25, (points.maxOfOrNull { it.kcal } ?: targetKcal) * 1.1)
    val dayFmt = DateTimeFormatter.ofPattern("E")
    val shortFmt = DateTimeFormatter.ofPattern("d")

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val count = points.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 24.dp.toPx())

            // Target line
            val targetY = size.height * (1f - (targetKcal / maxVal).toFloat().coerceIn(0f, 1f))
            drawLine(
                color = primary.copy(alpha = 0.55f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            points.forEachIndexed { i, p ->
                val x = i * slotW + (slotW - barW) / 2f
                val frac = (p.kcal / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = max(if (p.kcal > 0) 4.dp.toPx() else 2.dp.toPx(), size.height * frac)
                val color = when {
                    p.kcal <= 1.0 -> track
                    p.kcal > targetKcal * 1.05 -> CoralAccent
                    else -> primary
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.size <= 7) {
                points.forEach { pt ->
                    val lbl = runCatching { LocalDate.parse(pt.date).format(dayFmt).take(2) }.getOrDefault("")
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
            } else {
                val first = runCatching { LocalDate.parse(points.first().date).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrDefault("")
                val mid = runCatching { LocalDate.parse(points[points.size / 2].date).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrDefault("")
                val last = runCatching { LocalDate.parse(points.last().date).format(shortFmt) + " (Today)" }.getOrDefault("Today")
                Text(first, style = MaterialTheme.typography.labelSmall, color = labelColor)
                Text(mid, style = MaterialTheme.typography.labelSmall, color = labelColor)
                Text(last, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

@Composable
fun StepsBarChart(
    points: List<DailyStepPoint>,
    stepGoal: Int,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) return
    val maxVal = max(stepGoal.toDouble() * 1.15, (points.maxOfOrNull { it.steps } ?: stepGoal).toDouble() * 1.1)
    val dayFmt = DateTimeFormatter.ofPattern("E")
    val shortFmt = DateTimeFormatter.ofPattern("d")

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val count = points.size
            val slotW = size.width / count
            val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 24.dp.toPx())

            val goalY = size.height * (1f - (stepGoal / maxVal).toFloat().coerceIn(0f, 1f))
            drawLine(
                color = BmiHealthy.copy(alpha = 0.65f),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            points.forEachIndexed { i, p ->
                val x = i * slotW + (slotW - barW) / 2f
                val frac = (p.steps / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = max(if (p.steps > 0) 4.dp.toPx() else 2.dp.toPx(), size.height * frac)
                val color = when {
                    p.steps <= 0 -> track
                    p.steps >= stepGoal -> BmiHealthy
                    else -> primary.copy(alpha = 0.72f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.size <= 7) {
                points.forEach { pt ->
                    val lbl = runCatching { LocalDate.parse(pt.date).format(dayFmt).take(2) }.getOrDefault("")
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = labelColor)
                }
            } else {
                val first = runCatching { LocalDate.parse(points.first().date).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrDefault("")
                val mid = runCatching { LocalDate.parse(points[points.size / 2].date).format(DateTimeFormatter.ofPattern("d MMM")) }.getOrDefault("")
                val last = runCatching { LocalDate.parse(points.last().date).format(shortFmt) + " (Today)" }.getOrDefault("Today")
                Text(first, style = MaterialTheme.typography.labelSmall, color = labelColor)
                Text(mid, style = MaterialTheme.typography.labelSmall, color = labelColor)
                Text(last, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}
