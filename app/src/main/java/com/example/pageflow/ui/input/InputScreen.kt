package com.example.pageflow.ui.input

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pageflow.ui.theme.PageFlowTheme
import kotlin.math.roundToInt
import kotlin.random.Random

private const val DEFAULT_REFERENCE_STRING = "7,0,1,2,0,3,0,4,2,3,0,3,2,3"
private val FRAME_COUNT_RANGE = 1f..8f
private val RANDOM_LENGTH_RANGE = 4f..30f
private const val RANDOM_PAGE_ID_MAX = 9

private enum class PickerMode(val label: String) {
    SINGLE("Single"),
    COMPARE("Compare")
}

private data class ReferenceStringPreset(
    val label: String,
    val referenceString: String,
    val frameCount: Int
)

// Fault counts below were computed with this project's own FIFO/LRU/Optimal implementations
// (3 frames), not eyeballed, so the labels are guaranteed accurate demo material:
//  - Belady's Anomaly case: FIFO faults rise from 9 (3 frames) to 10 (4 frames); LRU/Optimal don't.
//  - Worst case for FIFO: FIFO faults 19/39 vs LRU/Optimal 15/39 at 3 frames.
private val REFERENCE_STRING_PRESETS = listOf(
    ReferenceStringPreset(
        label = "Classic 14-step example",
        referenceString = DEFAULT_REFERENCE_STRING,
        frameCount = 3
    ),
    ReferenceStringPreset(
        label = "Belady's Anomaly case",
        referenceString = "1,2,3,4,1,2,5,1,2,3,4,5",
        frameCount = 3
    ),
    ReferenceStringPreset(
        label = "Worst case for FIFO",
        referenceString = "0,1,2,0,0,3,0,0,4,0,0,5,0,0,6,0,0,7,0,0,8,0,0,9,0,0,10,0,0,11,0,0,12,0,0,13,0,0,14",
        frameCount = 3
    )
)

@Composable
fun InputScreen(
    modifier: Modifier = Modifier,
    onStartSimulation: (referenceString: List<Int>, frameCount: Int, algorithms: Set<AlgorithmOption>) -> Unit = { _, _, _ -> },
    onViewAnomalyChart: (referenceString: List<Int>) -> Unit = {}
) {
    var referenceStringText by rememberSaveable { mutableStateOf(DEFAULT_REFERENCE_STRING) }
    var frameCount by rememberSaveable { mutableIntStateOf(3) }
    var randomLength by rememberSaveable { mutableFloatStateOf(12f) }
    var mode by rememberSaveable { mutableStateOf(PickerMode.SINGLE) }
    var selectedAlgorithms by rememberSaveable { mutableStateOf(setOf(AlgorithmOption.FIFO)) }

    val parsedReferenceString = remember(referenceStringText) { parseReferenceString(referenceStringText) }
    val showReferenceStringError = referenceStringText.isNotBlank() && parsedReferenceString == null

    val canStart = parsedReferenceString != null &&
        frameCount > 0 &&
        if (mode == PickerMode.COMPARE) selectedAlgorithms.size >= 2 else selectedAlgorithms.size == 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("PageFlow", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Configure a page-reference string, frame count, and algorithm to simulate.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        PresetDropdownSection(
            onPresetSelected = { preset ->
                referenceStringText = preset.referenceString
                frameCount = preset.frameCount
            }
        )

        ReferenceStringSection(
            text = referenceStringText,
            onTextChange = { referenceStringText = it },
            isError = showReferenceStringError,
            randomLength = randomLength,
            onRandomLengthChange = { randomLength = it },
            onGenerateRandom = {
                referenceStringText = generateRandomReferenceString(randomLength.roundToInt())
            }
        )

        FrameCountSection(
            frameCount = frameCount,
            onFrameCountChange = { frameCount = it }
        )

        AlgorithmPickerSection(
            mode = mode,
            onModeChange = { newMode ->
                mode = newMode
                selectedAlgorithms = if (newMode == PickerMode.SINGLE) {
                    setOf(selectedAlgorithms.firstOrNull() ?: AlgorithmOption.FIFO)
                } else {
                    selectedAlgorithms
                }
            },
            selected = selectedAlgorithms,
            onToggle = { option ->
                selectedAlgorithms = when (mode) {
                    PickerMode.SINGLE -> setOf(option)
                    PickerMode.COMPARE -> {
                        if (option in selectedAlgorithms) {
                            selectedAlgorithms - option
                        } else {
                            selectedAlgorithms + option
                        }
                    }
                }
            }
        )

        Button(
            onClick = { onStartSimulation(parsedReferenceString!!, frameCount, selectedAlgorithms) },
            enabled = canStart,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (mode == PickerMode.COMPARE) "Compare Algorithms" else "Run Simulation")
        }

        OutlinedButton(
            onClick = { onViewAnomalyChart(parsedReferenceString!!) },
            enabled = parsedReferenceString != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Belady's Anomaly Chart (FIFO vs LRU vs Optimal)")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetDropdownSection(onPresetSelected: (ReferenceStringPreset) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Presets", style = MaterialTheme.typography.titleMedium)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = "Load a preset for quick demo access…",
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    .fillMaxWidth(),
                label = { Text("Demo examples") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                REFERENCE_STRING_PRESETS.forEach { preset ->
                    DropdownMenuItem(
                        text = { Text(preset.label) },
                        onClick = {
                            onPresetSelected(preset)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceStringSection(
    text: String,
    onTextChange: (String) -> Unit,
    isError: Boolean,
    randomLength: Float,
    onRandomLengthChange: (Float) -> Unit,
    onGenerateRandom: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Reference string", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Comma-separated page numbers") },
            placeholder = { Text("7,0,1,2,0,3,0,4") },
            isError = isError,
            supportingText = {
                Text(
                    if (isError) {
                        "Enter non-negative integers separated by commas"
                    } else {
                        "e.g. $DEFAULT_REFERENCE_STRING"
                    }
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )

        Text(
            "Or generate a random string (length: ${randomLength.roundToInt()})",
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Slider(
                value = randomLength,
                onValueChange = onRandomLengthChange,
                valueRange = RANDOM_LENGTH_RANGE,
                steps = (RANDOM_LENGTH_RANGE.endInclusive - RANDOM_LENGTH_RANGE.start).roundToInt() - 1,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onGenerateRandom) { Text("Generate") }
        }
    }
}

@Composable
private fun FrameCountSection(
    frameCount: Int,
    onFrameCountChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Frames: $frameCount", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = frameCount.toFloat(),
            onValueChange = { onFrameCountChange(it.roundToInt()) },
            valueRange = FRAME_COUNT_RANGE,
            steps = (FRAME_COUNT_RANGE.endInclusive - FRAME_COUNT_RANGE.start).roundToInt() - 1
        )
    }
}

@Composable
private fun AlgorithmPickerSection(
    mode: PickerMode,
    onModeChange: (PickerMode) -> Unit,
    selected: Set<AlgorithmOption>,
    onToggle: (AlgorithmOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Algorithms", style = MaterialTheme.typography.titleMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerMode.entries.forEach { pickerMode ->
                FilterChip(
                    selected = mode == pickerMode,
                    onClick = { onModeChange(pickerMode) },
                    label = { Text(pickerMode.label) }
                )
            }
        }

        Text(
            if (mode == PickerMode.SINGLE) {
                "Pick one algorithm to run in detail."
            } else {
                "Pick 2 or more algorithms to compare."
            },
            style = MaterialTheme.typography.bodySmall
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlgorithmOption.entries.forEach { option ->
                FilterChip(
                    selected = option in selected,
                    onClick = { onToggle(option) },
                    label = { Text(option.displayName) }
                )
            }
        }
    }
}

private fun parseReferenceString(text: String): List<Int>? {
    val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.isEmpty()) return null

    val numbers = parts.map { it.toIntOrNull() ?: return null }
    if (numbers.any { it < 0 }) return null

    return numbers
}

private fun generateRandomReferenceString(length: Int): String =
    List(length) { Random.nextInt(0, RANDOM_PAGE_ID_MAX + 1) }.joinToString(",")

@Preview(showBackground = true)
@Composable
private fun InputScreenPreview() {
    PageFlowTheme {
        InputScreen()
    }
}
