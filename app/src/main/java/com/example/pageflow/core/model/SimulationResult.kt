package com.example.pageflow.core.model

data class SimulationResult(
    val algorithm: String,
    val steps: List<SimulationStep>,
    val totalFaults: Int,
    val totalRequests: Int,
    val faultRatio: Double
)
