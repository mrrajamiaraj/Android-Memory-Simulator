package com.example.pageflow.core.algorithms

import com.example.pageflow.core.model.FrameState
import com.example.pageflow.core.model.PageReplacementAlgorithm
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.core.model.SimulationStep

class LfuAlgorithm : PageReplacementAlgorithm {

    override val name: String = "LFU"

    override fun run(referenceString: List<Int>, frameCount: Int): SimulationResult {
        require(frameCount > 0) { "frameCount must be positive" }

        val frames = MutableList(frameCount) { index ->
            FrameState(frameIndex = index, pageId = null, loadedAtStep = -1, lastUsedStep = -1)
        }
        // Access count since the page currently in each frame was loaded; resets on reload.
        val frequency = IntArray(frameCount)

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
                    // Least frequently used; ties broken by oldest load time, then lowest frame index.
                    val victim = frames.indices.minWithOrNull(
                        compareBy({ frequency[it] }, { frames[it].loadedAtStep }, { it })
                    )!!
                    evictedPage = frames[victim].pageId
                    victim
                }
                frames[targetFrameIndex] = frames[targetFrameIndex].copy(
                    pageId = page,
                    loadedAtStep = stepIndex,
                    lastUsedStep = stepIndex
                )
                frequency[targetFrameIndex] = 1
            } else {
                frames[residentFrameIndex] = frames[residentFrameIndex].copy(lastUsedStep = stepIndex)
                frequency[residentFrameIndex]++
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
}
