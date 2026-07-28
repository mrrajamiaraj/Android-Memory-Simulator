package com.example.pageflow.ui.input

import com.example.pageflow.core.algorithms.FifoAlgorithm
import com.example.pageflow.core.algorithms.LfuAlgorithm
import com.example.pageflow.core.algorithms.LruAlgorithm
import com.example.pageflow.core.algorithms.OptimalAlgorithm
import com.example.pageflow.core.model.PageReplacementAlgorithm

/**
 * Algorithms exposed in the UI. Kept separate from `core.algorithms` so the picker only ever
 * lists algorithms that actually have an implementation to run.
 */
enum class AlgorithmOption(val displayName: String) {
    FIFO("FIFO"),
    LRU("LRU"),
    OPTIMAL("Optimal"),
    LFU("LFU")
}

fun AlgorithmOption.createAlgorithm(): PageReplacementAlgorithm = when (this) {
    AlgorithmOption.FIFO -> FifoAlgorithm()
    AlgorithmOption.LRU -> LruAlgorithm()
    AlgorithmOption.OPTIMAL -> OptimalAlgorithm()
    AlgorithmOption.LFU -> LfuAlgorithm()
}
