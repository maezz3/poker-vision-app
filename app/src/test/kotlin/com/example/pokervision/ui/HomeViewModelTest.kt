package com.example.pokervision.ui

import com.example.pokervision.model.PokerFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** JUnit4-тесты выбора случайного факта на Home. */
class HomeViewModelTest {

    @Test
    fun firstVisible_keepsFirstFact() {
        val vm = HomeViewModel(Random(1))

        vm.onHomeVisible()

        assertEquals(0, vm.factIndex.value)
    }

    @Test
    fun returningToHome_picksRandomDifferentFactEveryTime() {
        val vm = HomeViewModel(Random(42))
        vm.onHomeVisible()
        var previous = vm.factIndex.value

        repeat(200) {
            vm.onHomeVisible()
            val next = vm.factIndex.value
            assertTrue(next in PokerFacts.indices)
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun nextFact_advancesSequentiallyAndWrapsAround() {
        val vm = HomeViewModel(Random(7))
        assertEquals(0, vm.factIndex.value)

        for (expected in 1 until PokerFacts.size) {
            vm.nextFact()
            assertEquals(expected, vm.factIndex.value)
        }
        // После последнего факта снова идёт первый.
        vm.nextFact()
        assertEquals(0, vm.factIndex.value)
    }
}
