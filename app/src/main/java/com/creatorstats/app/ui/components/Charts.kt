package com.creatorstats.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.creatorstats.app.data.SubPoint
import com.creatorstats.app.data.Video
import com.creatorstats.app.ui.theme.CsColors
import kotlin.math.roundToInt

/** Smooth area/line chart of subscriber counts. Tap or drag to inspect a point. */
@Composable
fun SubscriberChart(points: List<SubPoint>, modifier: Modifier = Modifier) {
    if (points.isEmpty()) return
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val idx = (selected ?: points.lastIndex).coerceIn(0, points.lastIndex)
    val current = points[idx]
    val first = points.first()
    val delta = current.subscribers - first.subscribers
    val accent = CsColors.Teal

    Column(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.Bottom
        ) {
            Column {
                Text(
                    formatFull(current.subscribers),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = CsColors.TextPrimary,
                    maxLines = 1
                )
                Text(
                    formatDate(current.timestampMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = CsColors.TextMuted
                )
            }
            if (points.size > 1) {
                val up = delta >= 0
                Text(
                    "${formatDelta(delta)} since ${formatShortDate(first.timestampMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (up) CsColors.Green else CsColors.Red,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points) {
                    detectTapGestures(onPress = { o ->
                        selected = nearestIndex(o.x, size.width.toFloat(), points.size)
                    })
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> selected = nearestIndex(o.x, size.width.toFloat(), points.size) },
                        onHorizontalDrag = { change, _ ->
                            selected = nearestIndex(change.position.x, size.width.toFloat(), points.size)
                        }
                    )
                }
        ) {
            val padX = 8.dp.toPx()
            val padTop = 10.dp.toPx()
            val padBottom = 10.dp.toPx()
            val w = size.width - padX * 2
            val h = size.height - padTop - padBottom

            val minV = points.minOf { it.subscribers }.toDouble()
            val maxV = points.maxOf { it.subscribers }.toDouble()
            val range = maxV - minV
            val lo = if (range == 0.0) minV - 1 else minV - range * 0.12
            val hi = if (range == 0.0) maxV + 1 else maxV + range * 0.12

            fun xAt(i: Int) = if (points.size == 1) padX + w / 2 else padX + w * i / (points.size - 1)
            fun yAt(v: Long) = padTop + h * (1f - ((v - lo) / (hi - lo)).toFloat())

            // grid
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
            for (g in 0..2) {
                val y = padTop + h * g / 2f
                drawLine(
                    CsColors.Outline, Offset(padX, y), Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx(), pathEffect = dash
                )
            }

            if (points.size > 1) {
                val line = Path().apply {
                    moveTo(xAt(0), yAt(points[0].subscribers))
                    for (i in 1 until points.size) {
                        val x0 = xAt(i - 1)
                        val x1 = xAt(i)
                        val cx = (x0 + x1) / 2
                        cubicTo(cx, yAt(points[i - 1].subscribers), cx, yAt(points[i].subscribers), x1, yAt(points[i].subscribers))
                    }
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(xAt(points.lastIndex), size.height - padBottom)
                    lineTo(xAt(0), size.height - padBottom)
                    close()
                }
                drawPath(
                    fill,
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                        startY = padTop, endY = size.height - padBottom
                    )
                )
                drawPath(line, accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }

            // selection marker
            val sx = xAt(idx)
            val sy = yAt(current.subscribers)
            if (points.size > 1) {
                drawLine(
                    CsColors.TextMuted.copy(alpha = 0.5f), Offset(sx, padTop), Offset(sx, size.height - padBottom),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawCircle(CsColors.Background, radius = 7.dp.toPx(), center = Offset(sx, sy))
            drawCircle(accent, radius = 5.dp.toPx(), center = Offset(sx, sy))
        }

        if (points.size > 1) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatShortDate(first.timestampMs), style = MaterialTheme.typography.labelSmall, color = CsColors.TextMuted)
                Text(formatShortDate(points.last().timestampMs), style = MaterialTheme.typography.labelSmall, color = CsColors.TextMuted)
            }
        }
    }
}

/** Bar chart of views for a list of videos (oldest on the left). Tap or drag to inspect. */
@Composable
fun VideoViewsChart(videosNewestFirst: List<Video>, modifier: Modifier = Modifier) {
    val videos = remember(videosNewestFirst) { videosNewestFirst.reversed() }
    if (videos.isEmpty()) return
    var selected by remember(videos) { mutableStateOf<Int?>(null) }
    val idx = (selected ?: videos.lastIndex).coerceIn(0, videos.lastIndex)
    val v = videos[idx]

    Column(modifier) {
        Text(
            formatFull(v.views) + " views",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = CsColors.TextPrimary,
            maxLines = 1
        )
        Text(
            "${v.title}  ·  ${relativeTime(v.publishedAtMs)}",
            style = MaterialTheme.typography.bodySmall,
            color = CsColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(videos) {
                    detectTapGestures(onPress = { o ->
                        selected = barIndex(o.x, size.width.toFloat(), videos.size)
                    })
                }
                .pointerInput(videos) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> selected = barIndex(o.x, size.width.toFloat(), videos.size) },
                        onHorizontalDrag = { change, _ -> selected = barIndex(change.position.x, size.width.toFloat(), videos.size) }
                    )
                }
        ) {
            val gap = 6.dp.toPx()
            val n = videos.size
            val barW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(2f)
            val maxV = videos.maxOf { it.views }.coerceAtLeast(1L).toFloat()
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            videos.forEachIndexed { i, vid ->
                val bh = (size.height * (vid.views / maxV)).coerceAtLeast(4.dp.toPx())
                val x = i * (barW + gap)
                val color = if (i == idx) CsColors.Red else CsColors.Violet.copy(alpha = 0.55f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, size.height - bh),
                    size = Size(barW, bh),
                    cornerRadius = radius
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Older", style = MaterialTheme.typography.labelSmall, color = CsColors.TextMuted)
            Text("Newest", style = MaterialTheme.typography.labelSmall, color = CsColors.TextMuted)
        }
    }
}

/** Horizontal comparison bars, e.g. subscribers across favourite channels. */
@Composable
fun ComparisonBars(
    items: List<Pair<String, Long>>,
    modifier: Modifier = Modifier
) {
    val max = (items.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    val palette = listOf(CsColors.Red, CsColors.Teal, CsColors.Violet, CsColors.Amber, CsColors.Green)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEachIndexed { i, (name, value) ->
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        formatCount(value),
                        style = MaterialTheme.typography.labelLarge,
                        color = CsColors.TextMuted
                    )
                }
                Spacer(Modifier.height(5.dp))
                Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                    drawRoundRect(CsColors.CardHigh, size = size, cornerRadius = CornerRadius(4.dp.toPx()))
                    drawRoundRect(
                        palette[i % palette.size],
                        size = Size((size.width * value / max).coerceAtLeast(8.dp.toPx()), size.height),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
            }
        }
    }
}

private fun nearestIndex(x: Float, width: Float, n: Int): Int =
    if (n <= 1 || width <= 0f) 0 else ((x / width) * (n - 1)).roundToInt().coerceIn(0, n - 1)

private fun barIndex(x: Float, width: Float, n: Int): Int =
    if (n <= 1 || width <= 0f) 0 else ((x / width) * n).toInt().coerceIn(0, n - 1)
