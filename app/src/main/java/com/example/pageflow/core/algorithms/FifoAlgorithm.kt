package com.example.pageflow.core.algorithms

import com.example.pageflow.core.model.FrameState
import com.example.pageflow.core.model.PageReplacementAlgorithm
import com.example.pageflow.core.model.SimulationResult
import com.example.pageflow.core.model.SimulationStep

class FifoAlgorithm : PageReplacementAlgorithm {

    override val name: String = "FIFO"

    override fun run(referenceString: List<Int>, frameCount: Int): SimulationResult {
        require(frameCount > 0) { "frameCount must be positive" }

        val frames = MutableList(frameCount) { index ->
            FrameState(frameIndex = index, pageId = null, loadedAtStep = -1, lastUsedStep = -1)
        }
        // Holds frame indices in load order; front = frame that has been resident longest.
        val loadOrder = ArrayDeque<Int>()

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
                    val victim = loadOrder.removeFirst()
                    evictedPage = frames[victim].pageId
                    victim
                }
                frames[targetFrameIndex] = frames[targetFrameIndex].copy(
                    pageId = page,
                    loadedAtStep = stepIndex,
                    lastUsedStep = stepIndex
                )
                loadOrder.addLast(targetFrameIndex)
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
}
