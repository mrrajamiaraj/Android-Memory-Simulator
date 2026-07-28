package com.example.pageflow.core.algorithms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LruAlgorithmTest {

    private val referenceString = listOf(7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3)

    @Test
    fun `classic reference string with 3 frames produces the expected fault trace`() {
        val result = LruAlgorithm().run(referenceString, frameCount = 3)

        val expectedFaults = listOf(
            true, true, true, true, false, true, false, true, true, true, true, false, false, false
        )
        val expectedEvictions = listOf<Int?>(
            null, null, null, 7, null, 1, null, 2, 3, 0, 4, null, null, null
        )

        assertEquals(referenceString.size, result.steps.size)
        assertEquals(expectedFaults, result.steps.map { it.isFault })
        assertEquals(expectedEvictions, result.steps.map { it.evictedPage })

        assertEquals(9, result.totalFaults)
        assertEquals(14, result.totalRequests)
        assertEquals(9.0 / 14.0, result.faultRatio, 1e-9)
        assertEquals("LRU", result.algorithm)
    }

    @Test
    fun `final frame state reflects LRU recency order`() {
        val result = LruAlgorithm().run(referenceString, frameCount = 3)

        val finalFrames = result.steps.last().framesAfter.associateBy { it.frameIndex }

        assertEquals(0, finalFrames.getValue(0).pageId)
        assertEquals(10, finalFrames.getValue(0).loadedAtStep)
        assertEquals(10, finalFrames.getValue(0).lastUsedStep)

        assertEquals(3, finalFrames.getValue(1).pageId)
        assertEquals(9, finalFrames.getValue(1).loadedAtStep)
        assertEquals(13, finalFrames.getValue(1).lastUsedStep)

        assertEquals(2, finalFrames.getValue(2).pageId)
        assertEquals(8, finalFrames.getValue(2).loadedAtStep)
        assertEquals(12, finalFrames.getValue(2).lastUsedStep)
    }

    @Test
    fun `no evictions while empty frames remain`() {
        val result = LruAlgorithm().run(listOf(1, 2, 3), frameCount = 3)

        assertEquals(3, result.totalFaults)
        result.steps.forEach { assertNull(it.evictedPage) }
    }

    @Test
    fun `repeated single page is always a hit after the first fault`() {
        val result = LruAlgorithm().run(listOf(5, 5, 5, 5), frameCount = 2)

        assertEquals(1, result.totalFaults)
        assertEquals(listOf(true, false, false, false), result.steps.map { it.isFault })
    }

    @Test
    fun `evicts the least recently used page, not the oldest loaded page`() {
        // 1,2,3 fill the frames; 1 and 2 are re-touched (hits) before 4 arrives.
        // FIFO would evict 1 (oldest load); LRU must evict 3 (least recently touched).
        val result = LruAlgorithm().run(listOf(1, 2, 3, 1, 2, 4), frameCount = 3)

        assertEquals(4, result.totalFaults)
        assertEquals(
            listOf(true, true, true, false, false, true),
            result.steps.map { it.isFault }
        )
        assertEquals(3, result.steps.last().evictedPage)
    }
}
