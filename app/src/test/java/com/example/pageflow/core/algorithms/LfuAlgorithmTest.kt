package com.example.pageflow.core.algorithms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LfuAlgorithmTest {

    private val referenceString = listOf(7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3)

    @Test
    fun `classic reference string with 3 frames produces the expected fault trace`() {
        val result = LfuAlgorithm().run(referenceString, frameCount = 3)

        val expectedFaults = listOf(
            true, true, true, true, false, true, false, true, true, true, false, false, false, false
        )
        val expectedEvictions = listOf<Int?>(
            null, null, null, 7, null, 1, null, 2, 3, 4, null, null, null, null
        )

        assertEquals(referenceString.size, result.steps.size)
        assertEquals(expectedFaults, result.steps.map { it.isFault })
        assertEquals(expectedEvictions, result.steps.map { it.evictedPage })

        assertEquals(8, result.totalFaults)
        assertEquals(14, result.totalRequests)
        assertEquals(8.0 / 14.0, result.faultRatio, 1e-9)
        assertEquals("LFU", result.algorithm)
    }

    @Test
    fun `final frame state reflects LFU frequency tracking`() {
        val result = LfuAlgorithm().run(referenceString, frameCount = 3)

        val finalFrames = result.steps.last().framesAfter.associateBy { it.frameIndex }

        assertEquals(3, finalFrames.getValue(0).pageId)
        assertEquals(9, finalFrames.getValue(0).loadedAtStep)
        assertEquals(13, finalFrames.getValue(0).lastUsedStep)

        assertEquals(0, finalFrames.getValue(1).pageId)
        assertEquals(1, finalFrames.getValue(1).loadedAtStep)
        assertEquals(10, finalFrames.getValue(1).lastUsedStep)

        assertEquals(2, finalFrames.getValue(2).pageId)
        assertEquals(8, finalFrames.getValue(2).loadedAtStep)
        assertEquals(12, finalFrames.getValue(2).lastUsedStep)
    }

    @Test
    fun `no evictions while empty frames remain`() {
        val result = LfuAlgorithm().run(listOf(1, 2, 3), frameCount = 3)

        assertEquals(3, result.totalFaults)
        result.steps.forEach { assertNull(it.evictedPage) }
    }

    @Test
    fun `repeated single page is always a hit after the first fault`() {
        val result = LfuAlgorithm().run(listOf(5, 5, 5, 5), frameCount = 2)

        assertEquals(1, result.totalFaults)
        assertEquals(listOf(true, false, false, false), result.steps.map { it.isFault })
    }

    @Test
    fun `keeps a frequently-hit page over a merely recently-loaded one, unlike LRU`() {
        // Page 1 is hit twice right after loading, then never touched again; pages 2 and 3 are
        // each loaded once and never hit. When 4 arrives, LFU must evict 2 (tied at frequency 1
        // with 3, but loaded earlier) and keep 1 despite it being the least recently used frame -
        // LRU, tracking only recency, evicts 1 instead.
        val sequence = listOf(1, 1, 2, 3, 4)

        val lfuResult = LfuAlgorithm().run(sequence, frameCount = 3)
        val lruResult = LruAlgorithm().run(sequence, frameCount = 3)

        assertEquals(4, lfuResult.totalFaults)
        assertEquals(2, lfuResult.steps.last().evictedPage)
        assertEquals(1, lruResult.steps.last().evictedPage)
    }

    @Test
    fun `never produces fewer faults than Optimal on the same reference string`() {
        val frameCount = 3
        val optimalFaults = OptimalAlgorithm().run(referenceString, frameCount).totalFaults
        val lfuFaults = LfuAlgorithm().run(referenceString, frameCount).totalFaults

        assertTrue(optimalFaults <= lfuFaults)
    }
}
