package kr.planner2027.ondevice.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kr.planner2027.ondevice.domain.KoreanHolidays2027
import kr.planner2027.ondevice.model.BaseRoutine
import kr.planner2027.ondevice.model.ScheduleItem
import kr.planner2027.ondevice.ui.theme.FreeSliceBg
import kr.planner2027.ondevice.ui.theme.Ink
import kr.planner2027.ondevice.ui.theme.MoodLevel
import kr.planner2027.ondevice.ui.theme.MutedInk
import kr.planner2027.ondevice.ui.theme.PlannerCategory
import kr.planner2027.ondevice.ui.theme.SheetBg
import kr.planner2027.ondevice.ui.theme.SoftLine
import kr.planner2027.ondevice.ui.theme.StampRed
import kr.planner2027.ondevice.ui.theme.StrongLine
import kr.planner2027.ondevice.ui.theme.WaterBg
import kr.planner2027.ondevice.ui.theme.WaterBlue
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun EditorialSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SheetBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, StrongLine)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Ink
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = MutedInk,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (headerAction != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = headerAction
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.5.dp, color = StrongLine)
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun PlannerInkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Ink,
    contentColor: Color = SheetBg
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlannerOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.2.dp, SoftLine),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SheetBg,
            contentColor = Ink
        )
    ) {
        Text(text = text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlannerCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    accentColor: Color = Ink,
    size: Dp = 22.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(if (checked) accentColor else SheetBg)
            .border(1.5.dp, if (checked) accentColor else StrongLine, RoundedCornerShape(5.dp))
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Canvas(modifier = Modifier.size(size * 0.58f)) {
                val path = Path().apply {
                    moveTo(this@Canvas.size.width * 0.15f, this@Canvas.size.height * 0.52f)
                    lineTo(this@Canvas.size.width * 0.42f, this@Canvas.size.height * 0.80f)
                    lineTo(this@Canvas.size.width * 0.88f, this@Canvas.size.height * 0.20f)
                }
                drawPath(
                    path = path,
                    color = Color.White,
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
fun CategoryDot(catKey: String, size: Dp = 10.dp) {
    val cat = PlannerCategory.fromKey(catKey)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(cat.color)
    )
}

private data class PieSlice(
    val startMin: Int,
    val durMin: Int,
    val label: String,
    val fillColor: Color,
    val textColor: Color
)

/**
 * 24-Hour Circular Timetable ("생활계획표")
 * Automatically omits Work/School ("일·학교") on 2027 South Korean public holidays.
 */
@Composable
fun CircularTimetableCanvas(
    date: LocalDate,
    baseRoutine: BaseRoutine,
    dayItems: List<ScheduleItem>,
    modifier: Modifier = Modifier
) {
    val isHoliday = KoreanHolidays2027.isHoliday(date)
    val dow = KoreanHolidays2027.dayIndexMon0(date)

    val slices = buildList {
        // 1. Sleep block (handles overnight wrap such as 23:00 -> 07:00)
        val sStart = ((baseRoutine.sleep.start % 1440) + 1440) % 1440
        val sEnd = ((baseRoutine.sleep.end % 1440) + 1440) % 1440
        if (sStart != sEnd) {
            if (sStart < sEnd) {
                add(
                    PieSlice(
                        startMin = sStart,
                        durMin = sEnd - sStart,
                        label = "꿈나라",
                        fillColor = PlannerCategory.SLEEP.color,
                        textColor = PlannerCategory.SLEEP.textOnColor
                    )
                )
            } else {
                add(
                    PieSlice(
                        startMin = sStart,
                        durMin = 1440 - sStart,
                        label = "꿈나라",
                        fillColor = PlannerCategory.SLEEP.color,
                        textColor = PlannerCategory.SLEEP.textOnColor
                    )
                )
                if (sEnd > 0) {
                    add(
                        PieSlice(
                            startMin = 0,
                            durMin = sEnd,
                            label = "꿈나라",
                            fillColor = PlannerCategory.SLEEP.color,
                            textColor = PlannerCategory.SLEEP.textOnColor
                        )
                    )
                }
            }
        }

        // 2. Work/School block (omitted on Korean public holidays!)
        if (baseRoutine.work.enabled && !isHoliday && baseRoutine.work.days.contains(dow)) {
            val wStart = baseRoutine.work.start.coerceIn(0, 1439)
            val wEnd = baseRoutine.work.end.coerceIn(0, 1440)
            if (wEnd > wStart) {
                add(
                    PieSlice(
                        startMin = wStart,
                        durMin = wEnd - wStart,
                        label = baseRoutine.work.label.ifBlank { "일·학교" },
                        fillColor = PlannerCategory.WORK.color,
                        textColor = PlannerCategory.WORK.textOnColor
                    )
                )
            }
        }

        // 3. Scheduled timed tasks for this date
        for (item in dayItems.sortedBy { it.start ?: 0 }) {
            val st = item.start ?: continue
            val cat = PlannerCategory.fromKey(item.cat)
            add(
                PieSlice(
                    startMin = st.coerceIn(0, 1439),
                    durMin = item.dur.coerceIn(15, 720),
                    label = item.title,
                    fillColor = cat.color,
                    textColor = cat.textOnColor
                )
            )
        }
    }

    Canvas(modifier = modifier) {
        val outerPadding = 24.dp.toPx()
        val diameter = (min(size.width, size.height) - outerPadding * 2f).coerceAtLeast(40f)
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(diameter, diameter)

        // Base circle ("자유 시간")
        drawCircle(
            color = FreeSliceBg,
            radius = radius,
            center = center
        )

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 11.sp.toPx()
        }

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 10.sp.toPx()
            color = MutedInk.toArgb()
        }

        // Draw slices
        for (slice in slices) {
            val startAngle = -90f + (slice.startMin / 1440f) * 360f
            val sweepAngle = (slice.durMin / 1440f) * 360f
            drawArc(
                color = slice.fillColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize
            )
            // Slice border strokes
            drawArc(
                color = StrongLine,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Draw slice text if >= 75 minutes
            if (slice.durMin >= 75) {
                val midAngleRad = ((startAngle + sweepAngle / 2f) * PI / 180.0)
                val labelRadius = radius * 0.62f
                val lx = center.x + (cos(midAngleRad) * labelRadius).toFloat()
                val ly = center.y + (sin(midAngleRad) * labelRadius).toFloat() + 4.dp.toPx()
                labelPaint.color = slice.textColor.toArgb()
                val shortLabel = if (slice.label.length > 6) slice.label.take(5) + "…" else slice.label
                drawContext.canvas.nativeCanvas.drawText(shortLabel, lx, ly, labelPaint)
            }
        }

        // Outer ring border + 24-hour tick marks
        drawCircle(
            color = StrongLine,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = StrongLine,
            radius = 3.5.dp.toPx(),
            center = center
        )

        for (hour in 0 until 24) {
            val angleDeg = -90f + hour * 15f
            val rad = angleDeg * PI / 180.0
            val isMajor = hour % 3 == 0
            val innerTick = radius - if (isMajor) 7.dp.toPx() else 4.dp.toPx()
            val p1 = Offset(
                center.x + (cos(rad) * innerTick).toFloat(),
                center.y + (sin(rad) * innerTick).toFloat()
            )
            val p2 = Offset(
                center.x + (cos(rad) * radius).toFloat(),
                center.y + (sin(rad) * radius).toFloat()
            )
            drawLine(
                color = StrongLine,
                start = p1,
                end = p2,
                strokeWidth = if (isMajor) 1.6.dp.toPx() else 0.9.dp.toPx()
            )

            if (isMajor) {
                val numRadius = radius + 13.dp.toPx()
                val tx = center.x + (cos(rad) * numRadius).toFloat()
                val ty = center.y + (sin(rad) * numRadius).toFloat() + 3.5.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(hour.toString(), tx, ty, hourPaint)
            }
        }
    }
}

/**
 * Animated SVG-style Water Tank Wave ("물 0 / 8잔")
 */
@Composable
fun WaterWaveTankCanvas(
    cups: Int,
    targetCups: Int,
    modifier: Modifier = Modifier
) {
    val ratioTarget = (cups.toFloat() / targetCups.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = ratioTarget,
        animationSpec = tween(durationMillis = 450),
        label = "waterFill"
    )
    val infinite = rememberInfiniteTransition(label = "waveLoop")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(WaterBg)
            .border(1.5.dp, StrongLine, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (animatedFill > 0.005f) {
                val baseY = size.height * (1f - animatedFill)
                val amp = if (animatedFill >= 0.98f) 1.5.dp.toPx() else 5.dp.toPx()
                val path = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, baseY)
                    val steps = 32
                    for (i in 0..steps) {
                        val x = size.width * (i.toFloat() / steps)
                        val y = baseY + sin((i.toFloat() / steps) * 2f * PI.toFloat() + wavePhase) * amp
                        lineTo(x, y)
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(path = path, color = WaterBlue.copy(alpha = 0.78f))
            }
        }
        Text(
            text = "${cups} / ${targetCups}잔",
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = Ink
        )
    }
}

/**
 * 5 Editorial SVG-style Mood Faces ("최고 / 좋음 / 그냥 / 피곤 / 별로")
 */
@Composable
fun MoodFaceBadge(
    mood: MoodLevel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) mood.color.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) StrongLine else SoftLine,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val r = size.minDimension / 2f - 2.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = if (selected) mood.color else mood.color.copy(alpha = 0.45f),
                radius = r,
                center = c
            )
            drawCircle(
                color = StrongLine,
                radius = r,
                center = c,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Eyes
            val eyeY = c.y - r * 0.18f
            val eyeDx = r * 0.32f
            if (mood == MoodLevel.TIRED) {
                drawLine(
                    color = StrongLine,
                    start = Offset(c.x - eyeDx - 3.dp.toPx(), eyeY),
                    end = Offset(c.x - eyeDx + 3.dp.toPx(), eyeY + 1.5.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = StrongLine,
                    start = Offset(c.x + eyeDx - 3.dp.toPx(), eyeY + 1.5.dp.toPx()),
                    end = Offset(c.x + eyeDx + 3.dp.toPx(), eyeY),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(StrongLine, radius = 2.dp.toPx(), center = Offset(c.x - eyeDx, eyeY))
                drawCircle(StrongLine, radius = 2.dp.toPx(), center = Offset(c.x + eyeDx, eyeY))
            }

            // Mouth
            val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            when (mood) {
                MoodLevel.BEST -> {
                    drawArc(
                        color = StrongLine,
                        startAngle = 10f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.44f, c.y - r * 0.10f),
                        size = Size(r * 0.88f, r * 0.65f),
                        style = stroke
                    )
                }
                MoodLevel.GOOD -> {
                    drawArc(
                        color = StrongLine,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.36f, c.y - r * 0.02f),
                        size = Size(r * 0.72f, r * 0.48f),
                        style = stroke
                    )
                }
                MoodLevel.OKAY -> {
                    drawLine(
                        color = StrongLine,
                        start = Offset(c.x - r * 0.30f, c.y + r * 0.28f),
                        end = Offset(c.x + r * 0.30f, c.y + r * 0.28f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                MoodLevel.TIRED -> {
                    drawCircle(
                        color = StrongLine,
                        radius = 2.5.dp.toPx(),
                        center = Offset(c.x, c.y + r * 0.30f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                MoodLevel.BAD -> {
                    drawArc(
                        color = StrongLine,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.36f, c.y + r * 0.16f),
                        size = Size(r * 0.72f, r * 0.48f),
                        style = stroke
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mood.label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
            color = if (selected) Ink else MutedInk
        )
    }
}

/**
 * Hand-drawn red stamp circle around selected Monthly Report Card grade ("수/우/미/양/가")
 */
@Composable
fun ReportGradeStampCell(
    gradeLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = StampRed,
                    startAngle = -35f,
                    sweepAngle = 335f,
                    useCenter = false,
                    topLeft = Offset(3.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width - 6.dp.toPx(), size.height - 7.dp.toPx()),
                    style = stroke
                )
                drawArc(
                    color = StampRed.copy(alpha = 0.7f),
                    startAngle = 15f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(4.5.dp.toPx(), 2.5.dp.toPx()),
                    size = Size(size.width - 8.dp.toPx(), size.height - 6.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = gradeLabel,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
            color = if (selected) StampRed else MutedInk
        )
    }
}
