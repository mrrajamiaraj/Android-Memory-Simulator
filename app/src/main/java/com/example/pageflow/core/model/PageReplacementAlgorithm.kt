package com.example.pageflow.core.model

interface PageReplacementAlgorithm {
    val name: String
    fun run(referenceString: List<Int>, frameCount: Int): SimulationResult
}
