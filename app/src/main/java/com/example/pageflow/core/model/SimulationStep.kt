package com.example.pageflow.core.model

data class SimulationStep(
    val stepIndex: Int,
    val requestedPage: Int,
    val isFault: Boolean,
    val evictedPage: Int?,
    val framesAfter: List<FrameState>
)
