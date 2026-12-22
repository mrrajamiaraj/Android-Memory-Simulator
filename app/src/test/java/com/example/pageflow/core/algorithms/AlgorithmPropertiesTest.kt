package com.example.pageflow.core.algorithms

import com.example.pageflow.core.model.PageReplacementAlgorithm
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules that hold for every reference string, checked on 200 random ones with a fixed seed. */
class AlgorithmPropertiesTest {

    private val algorithms: List<PageReplacementAlgorithm> =
        listOf(FifoAlgorithm(), LruAlgorithm(), OptimalAlgorithm(), LfuAlgorithm())

    private val samples: List<List<Int>> = Random(323).let { random ->
        List(200) { List(random.nextInt(1, 40)) { random.nextInt(0, 8) } }
    }

    private fun PageReplacementAlgorithm.faults(pages: List<Int>, frames: Int) =
        run(pages, frames).totalFaults

    @Test
    fun `Optimal never has more faults than any other algorithm`() {
        for (pages in samples) for (frames in 1..5) {
            val best = OptimalAlgorithm().faults(pages, frames)
            for (algorithm in algorithms) {
                assertTrue(
                    "${algorithm.name} beat Optimal on $pages with $frames frames",
                    best <= algorithm.faults(pages, frames)
                )
            }
        }
    }

    @Test
    fun `more frames never add faults for LRU and Optimal`() {
        for (algorithm in listOf(LruAlgorithm(), OptimalAlgorithm())) {
            for (pages in samples) for (frames in 1..5) {
                assertTrue(
                    "${algorithm.name} on $pages from $frames frames",
                    algorithm.faults(pages, frames + 1) <= algorithm.faults(pages, frames)
                )
            }
        }
    }

    @Test
    fun `FIFO shows Belady's anomaly on the textbook string`() {
        val pages = listOf(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5)

        assertEquals(9, FifoAlgorithm().faults(pages, 3))
        assertEquals(10, FifoAlgorithm().faults(pages, 4))
    }

    @Test
    fun `every step leaves the requested page in memory once and evicts only when full`() {
        for (algorithm in algorithms) for (pages in samples) {
            val result = algorithm.run(pages, 3)
            var before = emptyList<Int>()
            for (step in result.steps) {
                val after = step.framesAfter.mapNotNull { it.pageId }
                assertEquals(1, after.count { it == step.requestedPage })
                assertEquals("no page is loaded twice", after.toSet().size, after.size)
                assertEquals(step.isFault, step.requestedPage !in before)
                assertEquals(step.isFault && before.size == 3, step.evictedPage != null)
                before = after
            }
            assertEquals(result.steps.count { it.isFault }, result.totalFaults)
        }
    }

    @Test
    fun `an empty string has no faults and zero frames are refused`() {
        for (algorithm in algorithms) {
            assertEquals(0, algorithm.run(emptyList(), 3).totalFaults)
            assertEquals(0.0, algorithm.run(emptyList(), 3).faultRatio, 0.0)
            assertThrows(IllegalArgumentException::class.java) { algorithm.run(listOf(1), 0) }
        }
    }
}
