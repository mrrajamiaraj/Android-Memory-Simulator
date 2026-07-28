package com.example.pageflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.ui.compare.AnomalyChartScreen
import com.example.pageflow.ui.compare.CompareScreen
import com.example.pageflow.ui.input.InputScreen
import com.example.pageflow.ui.input.createAlgorithm
import com.example.pageflow.ui.simulation.SimulationScreen
import com.example.pageflow.ui.theme.PageFlowTheme

private sealed interface AppScreen {
    data object Input : AppScreen
    data class Simulation(val result: SimulationResult, val frameCount: Int) : AppScreen
    data class Compare(val results: List<SimulationResult>, val frameCount: Int) : AppScreen
    data class Anomaly(val referenceString: List<Int>) : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PageFlowTheme {
                PageFlowApp()
            }
        }
    }
}

@Composable
private fun PageFlowApp() {
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Input) }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        when (val current = screen) {
            is AppScreen.Input -> InputScreen(
                modifier = Modifier.padding(innerPadding),
                onStartSimulation = { referenceString, frameCount, algorithms ->
                    when {
                        algorithms.size == 1 -> {
                            val result = algorithms.first().createAlgorithm().run(referenceString, frameCount)
                            screen = AppScreen.Simulation(result, frameCount)
                        }
                        algorithms.size >= 2 -> {
                            val results = algorithms.sortedBy { it.ordinal }
                                .map { it.createAlgorithm().run(referenceString, frameCount) }
                            screen = AppScreen.Compare(results, frameCount)
                        }
                    }
                },
                onViewAnomalyChart = { referenceString ->
                    screen = AppScreen.Anomaly(referenceString)
                }
            )

            is AppScreen.Simulation -> SimulationScreen(
                result = current.result,
                frameCount = current.frameCount,
                modifier = Modifier.padding(innerPadding),
                onBackToInput = { screen = AppScreen.Input }
            )

            is AppScreen.Compare -> CompareScreen(
                results = current.results,
                frameCount = current.frameCount,
                modifier = Modifier.padding(innerPadding),
                onBackToInput = { screen = AppScreen.Input }
            )

            is AppScreen.Anomaly -> AnomalyChartScreen(
                referenceString = current.referenceString,
                modifier = Modifier.padding(innerPadding),
                onBackToInput = { screen = AppScreen.Input }
            )
        }
    }
}