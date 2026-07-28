package com.example.pageflow.ui.simulation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pageflow.core.algorithms.FifoAlgorithm
import com.example.pageflow.core.model.FrameState
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.core.model.SimulationStep
import com.example.pageflow.ui.theme.PageFlowTheme
import kotlinx.coroutines.delay

private const val PLAYBACK_BASE_INTERVAL_MS = 1000L
private val PLAYBACK_SPEED_RANGE = 0.5f..3f

@Composable
fun SimulationScreen(
    result: SimulationResult,
    frameCount: Int,
    modifier: Modifier = Modifier,
    onBackToInput: () -> Unit = {}
) {
    // -1 = before the first request has been processed.
    var currentStepIndex by rememberSaveable(result) { mutableIntStateOf(-1) }
    var isPlaying by rememberSaveable { mutableStateOf(false) }
    var speed by rememberSaveable { mutableFloatStateOf(1f) }

    LaunchedEffect(isPlaying, speed, result) {
        if (isPlaying) {
            while (currentStepIndex < result.steps.lastIndex) {
                delay((PLAYBACK_BASE_INTERVAL_MS / speed).toLong())
                currentStepIndex++
            }
            isPlaying = false
        }
    }

    val currentStep = result.steps.getOrNull(currentStepIndex)
    val displayedFrames = currentStep?.framesAfter ?: emptyFrames(frameCount)

    val requestsSoFar = currentStepIndex + 1
    val faultsSoFar = if (currentStepIndex >= 0) {
        result.steps.subList(0, requestsSoFar).count { it.isFault }
    } else {
        0
    }
    val hitsSoFar = requestsSoFar - faultsSoFar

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
                Text(result.algorithm, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "$frameCount frames · ${result.totalRequests} requests",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onBackToInput) { Text("New Simulation") }
        }

        StepStatusCard(
            stepNumber = requestsSoFar,
            totalSteps = result.totalRequests,
            step = currentStep
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Frames", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                displayedFrames.sortedBy { it.frameIndex }.forEach { frame ->
                    FrameBox(frame = frame, highlight = highlightFor(frame, currentStep))
                }
            }
        }

        CountersRow(requestsSoFar = requestsSoFar, faults = faultsSoFar, hits = hitsSoFar)

        PlaybackSpeedSection(speed = speed, onSpeedChange = { speed = it })

        StepControlsRow(
            isPlaying = isPlaying,
            canStepBack = !isPlaying && currentStepIndex > -1,
            canStepForward = !isPlaying && currentStepIndex < result.steps.lastIndex,
            canTogglePlay = isPlaying || currentStepIndex < result.steps.lastIndex,
            onStepBack = { currentStepIndex-- },
            onStepForward = { currentStepIndex++ },
            onTogglePlay = { isPlaying = !isPlaying }
        )
    }
}

@Composable
private fun PlaybackSpeedSection(speed: Float, onSpeedChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Speed: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = speed,
            onValueChange = onSpeedChange,
            valueRange = PLAYBACK_SPEED_RANGE
        )
    }
}

@Composable
private fun StepStatusCard(stepNumber: Int, totalSteps: Int, step: SimulationStep?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Step $stepNumber of $totalSteps", style = MaterialTheme.typography.titleMedium)
            if (step == null) {
                Text(
                    "Simulation not started — press Next to begin.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Requested page ${step.requestedPage}", style = MaterialTheme.typography.bodyMedium)
                    StatusBadge(isFault = step.isFault)
                }
                if (step.evictedPage != null) {
                    Text(
                        "Evicted page ${step.evictedPage}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(isFault: Boolean) {
    val label = if (isFault) "FAULT" else "HIT"
    val containerColor = if (isFault) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isFault) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Text(
        text = label,
        color = contentColor,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .background(containerColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

private enum class FrameHighlight { NONE, HIT, FAULT }

@Composable
private fun FrameBox(frame: FrameState, highlight: FrameHighlight) {
    val targetContainerColor = when (highlight) {
        FrameHighlight.FAULT -> MaterialTheme.colorScheme.errorContainer
        FrameHighlight.HIT -> MaterialTheme.colorScheme.primaryContainer
        FrameHighlight.NONE -> MaterialTheme.colorScheme.surfaceVariant
    }
    val targetContentColor = when (highlight) {
        FrameHighlight.FAULT -> MaterialTheme.colorScheme.onErrorContainer
        FrameHighlight.HIT -> MaterialTheme.colorScheme.onPrimaryContainer
        FrameHighlight.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val containerColor by animateColorAsState(targetContainerColor, label = "frameContainerColor")
    val contentColor by animateColorAsState(targetContentColor, label = "frameContentColor")

    Column(
        modifier = Modifier
            .size(72.dp)
            .background(containerColor, RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("F${frame.frameIndex}", style = MaterialTheme.typography.labelSmall, color = contentColor)
        AnimatedContent(
            targetState = frame.pageId,
            transitionSpec = {
                // New page slides up and fades in; the evicted/previous page slides up and out.
                (slideInVertically { height -> height } + fadeIn()) togetherWith
                    (slideOutVertically { height -> -height } + fadeOut())
            },
            label = "framePageId"
        ) { pageId ->
            Text(
                pageId?.toString() ?: "–",
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
        }
    }
}

@Composable
private fun CountersRow(requestsSoFar: Int, faults: Int, hits: Int) {
    val faultRatioPercent = if (requestsSoFar > 0) (faults * 100.0 / requestsSoFar) else 0.0
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        CounterStat("Faults", faults.toString())
        CounterStat("Hits", hits.toString())
        CounterStat("Fault ratio", "${faultRatioPercent.toInt()}%")
    }
}

@Composable
private fun CounterStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StepControlsRow(
    isPlaying: Boolean,
    canStepBack: Boolean,
    canStepForward: Boolean,
    canTogglePlay: Boolean,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onStepBack, enabled = canStepBack) { Text("◀ Back") }
        Button(onClick = onTogglePlay, enabled = canTogglePlay) {
            Text(if (isPlaying) "⏸ Pause" else "▶ Play")
        }
        Button(onClick = onStepForward, enabled = canStepForward) { Text("Next ▶") }
    }
}

private fun emptyFrames(frameCount: Int): List<FrameState> =
    List(frameCount) { index -> FrameState(frameIndex = index, pageId = null, loadedAtStep = -1, lastUsedStep = -1) }

private fun highlightFor(frame: FrameState, step: SimulationStep?): FrameHighlight {
    if (step == null) return FrameHighlight.NONE
    return when {
        step.isFault && frame.loadedAtStep == step.stepIndex -> FrameHighlight.FAULT
        !step.isFault && frame.pageId == step.requestedPage -> FrameHighlight.HIT
        else -> FrameHighlight.NONE
    }
}

@Preview(showBackground = true)
@Composable
private fun SimulationScreenPreview() {
    val referenceString = listOf(7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3)
    val result = FifoAlgorithm().run(referenceString, 3)
    PageFlowTheme {
        SimulationScreen(result = result, frameCount = 3)
    }
}
