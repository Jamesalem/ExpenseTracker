package com.jamesalem.expensetracker.data.math

import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.Confidence
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.HealthInput
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.HealthRating
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.HealthResult
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.Pillar
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.PillarId
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.Requirement
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.StepKind
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine.UnavailableReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialHealthEngineTest {

    /** A well-evidenced, comfortably healthy month. */
    private fun healthy() = HealthInput(
        completedMonths = 6,
        transactionCount = 120,
        typicalMonthlyIncome = 3000.0,
        typicalMonthlyExpense = 2100.0,
        monthlyBudget = 2400.0,
        monthlyFixedCommitments = 500.0,
        declaredSavings = 9000.0
    )

    private fun ready(input: HealthInput) =
        (FinancialHealthEngine.evaluate(input) as HealthResult.Ready).score

    // --- readiness gating ---------------------------------------------------

    @Test
    fun `a brand new app is not scored at all`() {
        val result = FinancialHealthEngine.evaluate(
            HealthInput(
                completedMonths = 0,
                transactionCount = 2,
                typicalMonthlyIncome = 0.0,
                typicalMonthlyExpense = 40.0
            )
        )
        // The old engine returned a confident 43/100 here, labelled "Needs Work".
        assertTrue(result is HealthResult.NotReady)
        val steps = (result as HealthResult.NotReady).steps
        assertTrue(steps.any { it.requirement == Requirement.MIN_TRANSACTIONS && !it.done })
        assertTrue(steps.any { it.requirement == Requirement.INCOME_LOGGED && !it.done })
        assertEquals(0f, result.progress, 0.0001f)
    }

    @Test
    fun `readiness reports partial progress rather than a bare failure`() {
        val result = FinancialHealthEngine.evaluate(
            HealthInput(
                completedMonths = 2,
                transactionCount = 40,
                typicalMonthlyIncome = 0.0,
                typicalMonthlyExpense = 800.0
            )
        )
        val notReady = result as HealthResult.NotReady
        assertTrue(notReady.progress > 0f && notReady.progress < 1f)
        assertTrue(notReady.steps.any { it.requirement == Requirement.MIN_TRANSACTIONS && it.done })
    }

    @Test
    fun `a fully evidenced month produces a score`() {
        assertTrue(FinancialHealthEngine.evaluate(healthy()) is HealthResult.Ready)
    }

    // --- missing inputs are not penalties -----------------------------------

    @Test
    fun `undeclared savings makes runway unavailable instead of scoring zero`() {
        val score = ready(healthy().copy(declaredSavings = null))
        val runway = score.pillars.first { it.id == PillarId.EMERGENCY_RUNWAY }
        assertTrue(runway is Pillar.Unavailable)
        assertEquals(
            UnavailableReason.NO_SAVINGS_DECLARED,
            (runway as Pillar.Unavailable).reason
        )
    }

    @Test
    fun `an unmeasurable pillar does not drag the score down`() {
        val withSavings = ready(healthy())
        val withoutSavings = ready(healthy().copy(declaredSavings = null))
        // The old engine scored a missing buffer 10/100 and charged 25% of the total for
        // it, so simply not telling the app about savings cost roughly 22 points.
        assertTrue(
            "not declaring savings should not be punished, was " +
                "${withSavings.total} then ${withoutSavings.total}",
            withoutSavings.total >= withSavings.total - 2
        )
    }

    @Test
    fun `weights of measurable pillars always sum to one`() {
        for (input in listOf(
            healthy(),
            healthy().copy(declaredSavings = null),
            healthy().copy(monthlyBudget = null),
            healthy().copy(declaredSavings = null, monthlyBudget = null)
        )) {
            val measured = ready(input).pillars.filterIsInstance<Pillar.Measured>()
            assertEquals(1.0, measured.sumOf { it.weight }, 0.0001)
        }
    }

    @Test
    fun `no budget makes adherence unavailable rather than a free pass`() {
        val score = ready(healthy().copy(monthlyBudget = null))
        val adherence = score.pillars.first { it.id == PillarId.BUDGET_ADHERENCE }
        assertTrue(adherence is Pillar.Unavailable)
        assertEquals(UnavailableReason.NO_BUDGET, (adherence as Pillar.Unavailable).reason)
    }

    // --- scoring behaviour --------------------------------------------------

    @Test
    fun `saving nothing scores far below saving a fifth`() {
        val breakingEven = ready(healthy().copy(typicalMonthlyExpense = 3000.0))
        val saving = ready(healthy())
        assertTrue(breakingEven.total < saving.total)
    }

    @Test
    fun `spending more than income is rated as needing attention`() {
        val score = ready(
            healthy().copy(
                typicalMonthlyExpense = 3800.0,
                declaredSavings = 0.0,
                monthlyFixedCommitments = 1500.0
            )
        )
        assertEquals(HealthRating.NEEDS_ATTENTION, score.rating)
    }

    @Test
    fun `a strong position is rated excellent`() {
        val score = ready(
            healthy().copy(
                typicalMonthlyExpense = 1600.0,
                declaredSavings = 20000.0,
                monthlyFixedCommitments = 300.0,
                monthlyBudget = 2000.0
            )
        )
        assertEquals(HealthRating.EXCELLENT, score.rating)
    }

    @Test
    fun `the score is bounded and deterministic`() {
        val extreme = healthy().copy(
            typicalMonthlyIncome = 1.0,
            typicalMonthlyExpense = 1_000_000.0,
            monthlyFixedCommitments = 900_000.0,
            declaredSavings = 0.0,
            monthlyBudget = 1.0
        )
        val a = ready(extreme)
        val b = ready(extreme)
        assertTrue(a.total in 0..100)
        assertEquals(a.total, b.total)
    }

    // --- confidence ---------------------------------------------------------

    @Test
    fun `confidence tracks how much history the score rests on`() {
        assertEquals(Confidence.LOW, ready(healthy().copy(completedMonths = 1)).confidence)
        assertEquals(Confidence.MEDIUM, ready(healthy().copy(completedMonths = 2)).confidence)
        assertEquals(Confidence.HIGH, ready(healthy().copy(completedMonths = 9)).confidence)
    }

    // --- the recommended next step ------------------------------------------

    @Test
    fun `the next step targets the pillar worth the most points`() {
        // Savings rate is fine and the buffer is thin, so the buffer should be named.
        val score = ready(
            healthy().copy(
                declaredSavings = 500.0,
                typicalMonthlyExpense = 2000.0,
                monthlyFixedCommitments = 300.0
            )
        )
        val step = score.nextStep
        assertNotNull(step)
        assertEquals(PillarId.EMERGENCY_RUNWAY, step!!.pillar)
        assertEquals(StepKind.GROW_BUFFER, step.kind)
        // Three months of a 2000 spend is 6000, of which 500 is already saved.
        assertEquals(5500.0, step.amount!!, 0.01)
    }

    @Test
    fun `the projected gain is the real arithmetic of reaching the target`() {
        val score = ready(healthy().copy(declaredSavings = 500.0))
        val step = score.nextStep!!
        assertTrue("gain should be positive", step.projectedGain > 0)
        assertTrue(
            "gain must not exceed what is left of the score",
            step.projectedGain <= 100 - score.total
        )
    }

    @Test
    fun `a saving shortfall names the biggest category to look at`() {
        val score = ready(
            healthy().copy(
                typicalMonthlyExpense = 2900.0,
                declaredSavings = 30000.0,
                monthlyFixedCommitments = 200.0,
                largestCategory = FinancialHealthEngine.CategorySpend("Food & Dining", 700.0)
            )
        )
        val step = score.nextStep!!
        assertEquals(PillarId.SAVINGS_RATE, step.pillar)
        assertEquals(StepKind.FREE_UP_CASH, step.kind)
        assertEquals("Food & Dining", step.categoryName)
        // Saving 20% of 3000 means keeping 600; only 100 is currently kept.
        assertEquals(500.0, step.amount!!, 0.01)
    }

    @Test
    fun `nothing is recommended when every target is already met`() {
        val score = ready(
            healthy().copy(
                typicalMonthlyExpense = 1500.0,
                declaredSavings = 30000.0,
                monthlyFixedCommitments = 200.0,
                monthlyBudget = 2000.0
            )
        )
        assertNull(score.nextStep)
    }
}
