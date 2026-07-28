package com.example.pageflow.core.algorithms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimalAlgorithmTest {

    private val referenceString = listOf(7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3)

    @Test
    fun `classic reference string with 3 frames produces the expected fault trace`() {
        val result = OptimalAlgorithm().run(referenceString, frameCount = 3)

        val expectedFaults = listOf(
            true, true, true, true, false, true, false, true, false, false, true, false, false, false
        )
        val expectedEvictions = listOf<Int?>(
            null, null, null, 7, null, 1, null, 0, null, null, 4, null, null, null
        )

        assertEquals(referenceString.size, result.steps.size)
        assertEquals(expectedFaults, result.steps.map { it.isFault })
        assertEquals(expectedEvictions, result.steps.map { it.evictedPage })

        assertEquals(7, result.totalFaults)
        assertEquals(14, result.totalRequests)
        assertEquals(7.0 / 14.0, result.faultRatio, 1e-9)
        assertEquals("Optimal", result.algorithm)
    }

    @Test
    fun `final frame state reflects furthest-next-use eviction`() {
        val result = OptimalAlgorithm().run(referenceString, frameCount = 3)

        val finalFrames = result.steps.last().framesAfter.associateBy { it.frameIndex }

        assertEquals(2, finalFrames.getValue(0).pageId)
        assertEquals(3, finalFrames.getValue(0).loadedAtStep)
        assertEquals(12, finalFrames.getValue(0).lastUsedStep)

        assertEquals(0, finalFrames.getValue(1).pageId)
        assertEquals(10, finalFrames.getValue(1).loadedAtStep)
        assertEquals(10, finalFrames.getValue(1).lastUsedStep)

        assertEquals(3, finalFrames.getValue(2).pageId)
        assertEquals(5, finalFrames.getValue(2).loadedAtStep)
        assertEquals(13, finalFrames.getValue(2).lastUsedStep)
    }

    @Test
    fun `no evictions while empty frames remain`() {
        val result = OptimalAlgorithm().run(listOf(1, 2, 3), frameCount = 3)

        assertEquals(3, result.totalFaults)
        result.steps.forEach { assertNull(it.evictedPage) }
    }

    @Test
    fun `repeated single page is always a hit after the first fault`() {
        val result = OptimalAlgorithm().run(listOf(5, 5, 5, 5), frameCount = 2)

        assertEquals(1, result.totalFaults)
        assertEquals(listOf(true, false, false, false), result.steps.map { it.isFault })
    }

    @Test
    fun `evicts the page never used again over one that will be reused soon`() {
        // 1,2,3 fill the frames; 4 arrives while 1 has no future use and 2's next use (index 4) is
        // closer than nothing at all, so Optimal must evict 1 (or 3, whichever is never used again)
        // rather than 2, which FIFO/LRU would happily keep or discard based on order/recency alone.
        val result = OptimalAlgorithm().run(listOf(1, 2, 3, 4, 2), frameCount = 3)

        assertEquals(4, result.totalFaults)
        assertEquals(1, result.steps[3].evictedPage)
        assertEquals(false, result.steps[4].isFault)
    }

    @Test
    fun `never produces more faults than FIFO or LRU on the same reference string`() {
        val frameCount = 3
        val optimalFaults = OptimalAlgorithm().run(referenceString, frameCount).totalFaults
        val fifoFaults = FifoAlgorithm().run(referenceString, frameCount).totalFaults
        val lruFaults = LruAlgorithm().run(referenceString, frameCount).totalFaults

        assertTrue(optimalFaults <= fifoFaults)
        assertTrue(optimalFaults <= lruFaults)
    }
}
