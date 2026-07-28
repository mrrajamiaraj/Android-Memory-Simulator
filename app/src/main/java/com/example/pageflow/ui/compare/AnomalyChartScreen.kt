package com.example.pageflow.ui.compare

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pageflow.core.algorithms.FifoAlgorithm
import com.example.pageflow.core.algorithms.LruAlgorithm
import com.example.pageflow.core.algorithms.OptimalAlgorithm
import com.example.pageflow.ui.theme.PageFlowTheme

private const val MIN_FRAME_COUNT = 1
private const val MAX_FRAME_COUNT = 8
private const val CLASSIC_ANOMALY_EXAMPLE = "1,2,3,4,1,2,5,1,2,3,4,5"

private data class FrameCountFaultPoint(val frameCount: Int, val fifo: Int, val lru: Int, val optimal: Int)

private fun computeFaultSeries(referenceString: List<Int>): List<FrameCountFaultPoint> =
    (MIN_FRAME_COUNT..MAX_FRAME_COUNT).map { frameCount ->
        FrameCountFaultPoint(
            frameCount = frameCount,
            fifo = FifoAlgorithm().run(referenceString, frameCount).totalFaults,
            lru = LruAlgorithm().run(referenceString, frameCount).totalFaults,
            optimal = OptimalAlgorithm().run(referenceString, frameCount).totalFaults
        )
    }

/** Indices (into [series]) of adjacent frame counts where FIFO's fault count went up. */
private fun fifoAnomalyIndices(series: List<FrameCountFaultPoint>): List<Pair<Int, Int>> {
    val anomalies = mutableListOf<Pair<Int, Int>>()
    for (i in 1 until series.size) {
        if (series[i].fifo > series[i - 1].fifo) anomalies += (i - 1) to i
    }
    return anomalies
}

@Composable
fun AnomalyChartScreen(
    referenceString: List<Int>,
    modifier: Modifier = Modifier,
    onBackToInput: () -> Unit = {}
) {
    val series = remember(referenceString) { computeFaultSeries(referenceString) }
    val anomalyIndices = remember(series) { fifoAnomalyIndices(series) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Belady's Anomaly", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Fault count vs frame count (1–8) · ${referenceString.size} requests",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onBackToInput) { Text("Back") }
        }

        ChartLegend()

        FaultCountChart(series = series, anomalyIndices = anomalyIndices)

        AnomalyCallout(series = series, anomalyIndices = anomalyIndices)
    }
}

@Composable
private fun ChartLegend() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendItem(color = MaterialTheme.colorScheme.error, label = "FIFO")
        LegendItem(color = MaterialTheme.colorScheme.primary, label = "LRU")
        LegendItem(color = MaterialTheme.colorScheme.tertiary, label = "Optimal")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FaultCountChart(
    series: List<FrameCountFaultPoint>,
    anomalyIndices: List<Pair<Int, Int>>
) {
    val fifoColor = MaterialTheme.colorScheme.error
    val lruColor = MaterialTheme.colorScheme.primary
    val optimalColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxFaults = (series.maxOfOrNull { maxOf(it.fifo, it.lru, it.optimal) } ?: 0).coerceAtLeast(1)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.End
            ) {
                Text(maxFaults.toString(), style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.weight(1f))
                Text("0", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val lastIndex = (series.size - 1).coerceAtLeast(1)
                val stepX = size.width / lastIndex
                fun yFor(value: Int) = size.height - (value.toFloat() / maxFaults) * size.height
                fun xFor(index: Int) = index * stepX

                val gridDivisions = 4
                repeat(gridDivisions + 1) { i ->
                    val y = size.height * i / gridDivisions
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun drawSeries(color: Color, value: (FrameCountFaultPoint) -> Int) {
                    val points = series.mapIndexed { index, point ->
                        Offset(xFor(index), yFor(value(point)))
                    }
                    for (i in 0 until points.size - 1) {
                        drawLine(
                            color = color,
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    points.forEach { p -> drawCircle(color = color, radius = 4.dp.toPx(), center = p) }
                }

                drawSeries(lruColor) { it.lru }
                drawSeries(optimalColor) { it.optimal }
                drawSeries(fifoColor) { it.fifo }

                // Emphasize the anomalous FIFO segment(s) with a thicker line and a ring marker.
                anomalyIndices.forEach { (beforeIndex, afterIndex) ->
                    val p1 = Offset(xFor(beforeIndex), yFor(series[beforeIndex].fifo))
                    val p2 = Offset(xFor(afterIndex), yFor(series[afterIndex].fifo))
                    drawLine(color = fifoColor, start = p1, end = p2, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(color = fifoColor, radius = 8.dp.toPx(), center = p2, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            series.forEach { point ->
                Text(point.frameCount.toString(), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun AnomalyCallout(series: List<FrameCountFaultPoint>, anomalyIndices: List<Pair<Int, Int>>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (anomalyIndices.isEmpty()) {
                Text(
                    "No Belady's Anomaly detected for FIFO across 1–8 frames with this reference string.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Try the classic example: $CLASSIC_ANOMALY_EXAMPLE — FIFO faults rise from 9 to 10 " +
                        "when frames go from 3 to 4.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text("Belady's Anomaly detected for FIFO:", style = MaterialTheme.typography.titleSmall)
                anomalyIndices.forEach { (beforeIndex, afterIndex) ->
                    val before = series[beforeIndex]
                    val after = series[afterIndex]
                    Text(
                        "• ${before.frameCount} → ${after.frameCount} frames: faults rose from " +
                            "${before.fifo} to ${after.fifo}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(
                    "LRU and Optimal never do this — they're \"stack algorithms,\" provably immune to the anomaly.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AnomalyChartScreenPreview() {
    PageFlowTheme {
        AnomalyChartScreen(referenceString = listOf(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5))
    }
}
