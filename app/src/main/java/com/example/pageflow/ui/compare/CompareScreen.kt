package com.example.pageflow.ui.compare

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.pageflow.core.algorithms.FifoAlgorithm
import com.example.pageflow.core.algorithms.LruAlgorithm
import com.example.pageflow.core.algorithms.OptimalAlgorithm
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.ui.theme.PageFlowTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val BAR_MAX_HEIGHT = 140.dp
private val BAR_MIN_HEIGHT = 2.dp

@Composable
fun CompareScreen(
    results: List<SimulationResult>,
    frameCount: Int,
    modifier: Modifier = Modifier,
    onBackToInput: () -> Unit = {}
) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var justExported by remember(results) { mutableStateOf(false) }
    val totalRequests = results.firstOrNull()?.totalRequests ?: 0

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
                Text("Compare Algorithms", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "$frameCount frames · $totalRequests requests",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onBackToInput) { Text("Back") }
        }

        Text("Total faults", style = MaterialTheme.typography.titleMedium)
        FaultsBarChart(results = results)

        Text("Results", style = MaterialTheme.typography.titleMedium)
        ResultsTable(results = results)

        Button(
            onClick = {
                coroutineScope.launch {
                    val summary = formatResultsSummary(results, frameCount)
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("PageFlow Comparison", summary)))
                    justExported = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (justExported) "Copied to Clipboard ✓" else "Export Results")
        }
    }
}

@Composable
private fun FaultsBarChart(results: List<SimulationResult>) {
    val maxFaults = (results.maxOfOrNull { it.totalFaults } ?: 0).coerceAtLeast(1)
    val barColors = listOf(
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_MAX_HEIGHT + 56.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        results.forEachIndexed { index, result ->
            val fraction = result.totalFaults.toFloat() / maxFaults
            val barHeight: Dp = (BAR_MAX_HEIGHT * fraction).coerceAtLeast(BAR_MIN_HEIGHT)
            val color = barColors[index % barColors.size]

            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(result.totalFaults.toString(), style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(barHeight)
                        .background(color, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(result.algorithm, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ResultsTable(results: List<SimulationResult>) {
    Column(Modifier.fillMaxWidth()) {
        ResultsTableRow(label = "Algorithm", faults = "Faults", hits = "Hits", ratio = "Ratio", isHeader = true)
        HorizontalDivider()
        results.forEach { result ->
            val hits = result.totalRequests - result.totalFaults
            val ratioPercent = (result.faultRatio * 100).roundToInt()
            ResultsTableRow(
                label = result.algorithm,
                faults = result.totalFaults.toString(),
                hits = hits.toString(),
                ratio = "$ratioPercent%"
            )
        }
    }
}

@Composable
private fun ResultsTableRow(label: String, faults: String, hits: String, ratio: String, isHeader: Boolean = false) {
    val style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(label, style = style, modifier = Modifier.weight(1.4f))
        Text(faults, style = style, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(hits, style = style, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(ratio, style = style, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}

private fun formatResultsSummary(results: List<SimulationResult>, frameCount: Int): String {
    val totalRequests = results.firstOrNull()?.totalRequests ?: 0
    val header = "PageFlow Comparison — $frameCount frames, $totalRequests requests"
    val columnHeader = "Algorithm".padEnd(12) + "Faults".padEnd(8) + "Hits".padEnd(8) + "Fault Ratio"
    val rows = results.joinToString("\n") { result ->
        val hits = result.totalRequests - result.totalFaults
        val ratioPercent = (result.faultRatio * 100).roundToInt()
        result.algorithm.padEnd(12) + result.totalFaults.toString().padEnd(8) + hits.toString().padEnd(8) + "$ratioPercent%"
    }
    return listOf(header, columnHeader, rows).joinToString("\n")
}

@Preview(showBackground = true)
@Composable
private fun CompareScreenPreview() {
    val referenceString = listOf(7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3)
    val results = listOf(
        FifoAlgorithm().run(referenceString, 3),
        LruAlgorithm().run(referenceString, 3),
        OptimalAlgorithm().run(referenceString, 3)
    )
    PageFlowTheme {
        CompareScreen(results = results, frameCount = 3)
    }
}
