package com.ltandev.chiakhoan.core

import org.junit.Assert.*
import org.junit.Test
import java.util.Random

class AllocationTest {
    private fun request(total: Long, method: SplitMethod = SplitMethod.EQUAL, vararg values: Long) =
        AllocationRequest("Thử", AllocationTarget.PEOPLE, method, total,
            values.mapIndexed { i, value -> AllocationEntry("Người ${i + 1}", value) })

    @Test fun equalMillionBetweenThreePeople() {
        val result = AllocationEngine.calculate(request(1_000_000, SplitMethod.EQUAL, 0, 0, 0))
        assertEquals(listOf(333_334L, 333_333L, 333_333L), result.shares.map { it.dong })
        assertEquals(listOf(true, false, false), result.shares.map { it.roundedUp })
        assertEquals(0L, result.unallocatedDong)
    }
    @Test fun morePeopleThanDongDoesNotCreateMoney() {
        assertEquals(listOf(1L, 1L, 0L), AllocationEngine.calculate(request(2, SplitMethod.EQUAL, 0, 0, 0)).shares.map { it.dong })
    }
    @Test fun fiftyThirtyTwenty() {
        val result = AllocationEngine.calculate(request(10_000_000, SplitMethod.PERCENT, 5000, 3000, 2000))
        assertEquals(listOf(5_000_000L, 3_000_000L, 2_000_000L), result.shares.map { it.dong })
    }
    @Test fun fractionalPercentUsesLargestRemainder() {
        val result = AllocationEngine.calculate(request(1_000_000, SplitMethod.PERCENT, 3333, 3333, 3334))
        assertEquals(listOf(333_300L, 333_300L, 333_400L), result.shares.map { it.dong })
        assertEquals(listOf(0L, 1L), AllocationEngine.calculate(request(1, SplitMethod.PERCENT, 1000, 9000)).shares.map { it.dong })
    }
    @Test fun partialPercentKeepsExplicitRemainder() {
        val result = AllocationEngine.calculate(request(101, SplitMethod.PERCENT, 5000))
        assertEquals(51L, result.shares.single().dong)
        assertEquals(50L, result.unallocatedDong)
    }
    @Test fun zeroPercentLeavesEverythingUnallocated() {
        val result = AllocationEngine.calculate(request(200, SplitMethod.PERCENT, 0, 0))
        assertEquals(0L, result.allocatedDong)
        assertEquals(200L, result.unallocatedDong)
    }
    @Test fun fixedAmountsKeepRemainder() {
        val result = AllocationEngine.calculate(request(10_000_000, SplitMethod.FIXED, 3_000_000, 2_000_000))
        assertEquals(5_000_000L, result.unallocatedDong)
    }
    @Test fun rejectsOverAllocationAndInvalidRows() {
        listOf(
            request(1, SplitMethod.FIXED, 2), request(1, SplitMethod.PERCENT, 5001, 5000),
            request(0, SplitMethod.EQUAL, 0), request(-1, SplitMethod.EQUAL, 0),
            request(Money.MAX_DONG + 1, SplitMethod.EQUAL, 0), request(1, SplitMethod.EQUAL),
            request(1, SplitMethod.FIXED, -1), request(1, SplitMethod.PERCENT, -1),
        ).forEach { assertThrows(AllocationException::class.java) { AllocationEngine.calculate(it) } }
        val base = request(10, SplitMethod.EQUAL, 0, 0)
        assertThrows(AllocationException::class.java) {
            AllocationEngine.calculate(base.copy(entries = listOf(AllocationEntry("An"), AllocationEntry(" an "))))
        }
        assertThrows(AllocationException::class.java) {
            AllocationEngine.calculate(base.copy(entries = listOf(AllocationEntry(" "))))
        }
        assertThrows(AllocationException::class.java) {
            AllocationEngine.calculate(base.copy(entries = (0..50).map { AllocationEntry("$it") }))
        }
    }
    @Test fun parsesVietnameseMoneyAndPercentExactly() {
        assertEquals(1_000_000L, Money.parseDong("1.000.000"))
        assertEquals(1_000_000L, Money.parseDong(" 1000000 "))
        assertEquals(3333L, Money.parsePercent("33,33"))
        assertEquals(125L, Money.parsePercent("1.25"))
        assertEquals("33,33", Money.percentInput(3333))
        listOf("1,5", "1.5", "1e6", "-1", "", "1.000.00", "NaN", "1000000000000").forEach {
            assertThrows(AllocationException::class.java) { Money.parseDong(it) }
        }
        listOf("33,333", "100,01", "-1", "1e2", "NaN", "").forEach {
            assertThrows(AllocationException::class.java) { Money.parsePercent(it) }
        }
    }
    @Test fun maxValueNeverOverflows() {
        val result = AllocationEngine.calculate(request(Money.MAX_DONG, SplitMethod.PERCENT, 9999, 1))
        assertEquals(Money.MAX_DONG, result.allocatedDong)
    }
    @Test fun generatedAllocationsConserveEveryDong() {
        val random = Random(20261221)
        repeat(10_000) {
            val total = 1 + (random.nextDouble() * Money.MAX_DONG).toLong()
            val count = 1 + random.nextInt(50)
            val equal = AllocationEngine.calculate(request(total, SplitMethod.EQUAL, *LongArray(count)))
            assertEquals(total, equal.allocatedDong)
            assertTrue(equal.shares.maxOf { it.dong } - equal.shares.minOf { it.dong } <= 1)
            var remaining = 10_000
            val weights = LongArray(count) { random.nextInt(remaining + 1).also { remaining -= it }.toLong() }
            val percent = AllocationEngine.calculate(request(total, SplitMethod.PERCENT, *weights))
            assertEquals(total, percent.allocatedDong + percent.unallocatedDong)
            assertTrue(percent.unallocatedDong >= 0)
            percent.shares.forEachIndexed { i, share ->
                val floor = total * weights[i] / 10_000
                assertTrue(share.dong == floor || share.dong == floor + 1)
                if (weights[i] == 0L) assertEquals(0L, share.dong)
            }
        }
    }
}
