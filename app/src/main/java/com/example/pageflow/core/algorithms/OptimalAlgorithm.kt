package com.example.pageflow.core.algorithms

import com.example.pageflow.core.model.FrameState
import com.example.pageflow.core.model.PageReplacementAlgorithm
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.core.model.SimulationStep

class OptimalAlgorithm : PageReplacementAlgorithm {

    override val name: String = "Optimal"

    override fun run(referenceString: List<Int>, frameCount: Int): SimulationResult {
        require(frameCount > 0) { "frameCount must be positive" }

        val frames = MutableList(frameCount) { index ->
            FrameState(frameIndex = index, pageId = null, loadedAtStep = -1, lastUsedStep = -1)
        }

        val steps = mutableListOf<SimulationStep>()
        var faults = 0

        referenceString.forEachIndexed { stepIndex, page ->
            val residentFrameIndex = frames.indexOfFirst { it.pageId == page }
            val isFault = residentFrameIndex == -1
            var evictedPage: Int? = null

            if (isFault) {
                faults++
                val emptyFrameIndex = frames.indexOfFirst { it.pageId == null }
                val targetFrameIndex = if (emptyFrameIndex != -1) {
                    emptyFrameIndex
                } else {
                    // Evict whichever resident page is used furthest in the future (or never
                    // again); ties broken by lowest frame index.
                    val victim = frames.maxByOrNull { frame ->
                        nextUseDistance(referenceString, stepIndex + 1, frame.pageId!!)
                    }!!.frameIndex
                    evictedPage = frames[victim].pageId
                    victim
                }
                frames[targetFrameIndex] = frames[targetFrameIndex].copy(
                    pageId = page,
                    loadedAtStep = stepIndex,
                    lastUsedStep = stepIndex
                )
            } else {
                frames[residentFrameIndex] = frames[residentFrameIndex].copy(lastUsedStep = stepIndex)
            }

            steps.add(
                SimulationStep(
                    stepIndex = stepIndex,
                    requestedPage = page,
                    isFault = isFault,
                    evictedPage = evictedPage,
                    framesAfter = frames.toList()
                )
            )
        }

        return SimulationResult(
            algorithm = name,
            steps = steps,
            totalFaults = faults,
            totalRequests = referenceString.size,
            faultRatio = if (referenceString.isEmpty()) 0.0 else faults.toDouble() / referenceString.size
        )
    }

    private fun nextUseDistance(referenceString: List<Int>, fromIndex: Int, pageId: Int): Int {
        for (i in fromIndex until referenceString.size) {
            if (referenceString[i] == pageId) return i
        }
        return Int.MAX_VALUE
    }
}
