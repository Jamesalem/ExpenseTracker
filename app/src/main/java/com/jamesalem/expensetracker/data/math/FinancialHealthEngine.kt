package com.jamesalem.expensetracker.data.math

import kotlin.math.roundToInt

/**
 * On-device financial health scoring.
 *
 * Three principles shape this engine, each correcting how the first version behaved:
 *
 * 1. **Never score what it cannot measure.** The previous version substituted a fixed
 *    number for every missing input, so an empty app produced a confident 43/100 and a
 *    red "Needs Work" badge. A pillar with no data is now [Pillar.Unavailable], its
 *    weight is redistributed across the pillars that do have data, and when too little
 *    is known the engine returns [HealthResult.NotReady] rather than a number.
 *
 * 2. **Measure the typical month, not the month in progress.** Reading the current month
 *    made the score swing from excellent on payday to poor by month end. Callers pass a
 *    median over completed months, so the score describes a habit rather than a date.
 *
 * 3. **Every number carries an action.** Each pillar exposes its own value, target and
 *    whether it is met, and [NextStep] names the single change worth the most points,
 *    with the size of that change and the points it would earn.
 *
 * The engine emits data, never sentences: reasons and actions are enum-tagged with raw
 * amounts attached, so the UI owns the wording, the localisation and the currency
 * formatting that this layer has no business knowing about.
 */
object FinancialHealthEngine {

    /** Below this, a score would be guesswork dressed up as measurement. */
    private const val MIN_TRANSACTIONS = 8
    private const val MIN_MEASURABLE_PILLARS = 2

    // Conventional personal-finance benchmarks, exposed on each pillar so the UI can
    // state them plainly rather than leaving them buried here.
    const val SAVINGS_RATE_TARGET = 0.20
    const val RUNWAY_MONTHS_TARGET = 3.0
    const val COMMITMENT_RATIO_TARGET = 0.30

    data class CategorySpend(val name: String, val monthlyAmount: Double)

    /**
     * Everything the score depends on. A null field means "not known", which is
     * deliberately distinct from zero: an unset budget is not a budget of nothing.
     */
    data class HealthInput(
        val completedMonths: Int,
        val transactionCount: Int,
        val typicalMonthlyIncome: Double,
        val typicalMonthlyExpense: Double,
        val monthlyBudget: Double? = null,
        val monthlyFixedCommitments: Double = 0.0,
        val declaredSavings: Double? = null,
        val largestCategory: CategorySpend? = null
    )

    enum class PillarId { SAVINGS_RATE, BUDGET_ADHERENCE, EMERGENCY_RUNWAY, COMMITMENT_LOAD }

    /** Why a pillar could not be scored. The UI maps these to a string resource. */
    enum class UnavailableReason { NO_INCOME, NO_BUDGET, NO_SAVINGS_DECLARED, NO_SPENDING }

    /** What still has to happen before a score can be shown. */
    enum class Requirement { MIN_TRANSACTIONS, ONE_FULL_MONTH, INCOME_LOGGED, ONE_MORE_PILLAR }

    /** The shape of the recommended action, so the UI can phrase it. */
    enum class StepKind { FREE_UP_CASH, TRIM_TO_BUDGET, GROW_BUFFER, REDUCE_COMMITMENTS }

    enum class HealthRating { EXCELLENT, GOOD, FAIR, NEEDS_ATTENTION }

    /**
     * How much history the score rests on, shown beside the number so a score built from
     * a single month is not mistaken for a settled trend.
     */
    enum class Confidence { LOW, MEDIUM, HIGH }

    /**
     * Share of the score each pillar carries when measurable. Savings rate leads because
     * it is the number that most determines whether the others can improve at all.
     */
    private val BASE_WEIGHTS = mapOf(
        PillarId.SAVINGS_RATE to 0.35,
        PillarId.BUDGET_ADHERENCE to 0.20,
        PillarId.EMERGENCY_RUNWAY to 0.25,
        PillarId.COMMITMENT_LOAD to 0.20
    )

    sealed interface Pillar {
        val id: PillarId

        /**
         * A pillar with enough data to score. [value] and [target] are in the pillar's
         * own units — a rate, a ratio, a number of months — so the UI can phrase them.
         */
        data class Measured(
            override val id: PillarId,
            val score: Int,
            val value: Double,
            val target: Double,
            val weight: Double,
            val meetsTarget: Boolean
        ) : Pillar

        /**
         * A pillar the app cannot honestly score. Carrying the reason lets the UI show a
         * gap as an invitation to add data rather than as a penalty.
         */
        data class Unavailable(
            override val id: PillarId,
            val reason: UnavailableReason
        ) : Pillar
    }

    /**
     * The change worth the most points, quantified. [projectedGain] is what the total
     * would rise by if this pillar reached its target, so the effort can be judged
     * before it is made.
     */
    data class NextStep(
        val pillar: PillarId,
        val kind: StepKind,
        val projectedGain: Int,
        val amount: Double? = null,
        val months: Double? = null,
        val categoryName: String? = null
    )

    data class HealthScore(
        val total: Int,
        val rating: HealthRating,
        val confidence: Confidence,
        val pillars: List<Pillar>,
        val nextStep: NextStep?
    ) {
        fun measured(id: PillarId): Pillar.Measured? =
            pillars.filterIsInstance<Pillar.Measured>().firstOrNull { it.id == id }
    }

    data class ReadinessStep(val requirement: Requirement, val done: Boolean)

    sealed interface HealthResult {
        /**
         * Not enough data yet. [steps] is a checklist rather than an error, so the empty
         * state teaches the app instead of reporting a failure.
         */
        data class NotReady(val steps: List<ReadinessStep>, val progress: Float) : HealthResult

        data class Ready(val score: HealthScore) : HealthResult
    }

    fun evaluate(input: HealthInput): HealthResult {
        val income = input.typicalMonthlyIncome.coerceAtLeast(0.0)
        val expense = input.typicalMonthlyExpense.coerceAtLeast(0.0)

        val pillars = listOf(
            savingsRatePillar(income, expense),
            budgetAdherencePillar(expense, input.monthlyBudget),
            runwayPillar(expense, input.declaredSavings),
            commitmentPillar(income, input.monthlyFixedCommitments)
        )
        val measurableCount = pillars.count { it is Pillar.Measured }

        val readiness = readiness(input, measurableCount)
        if (readiness.any { !it.done }) {
            return HealthResult.NotReady(
                steps = readiness,
                progress = readiness.count { it.done }.toFloat() / readiness.size
            )
        }

        // Redistribute the weight of every unmeasurable pillar across the rest, so a
        // missing input narrows what the score covers instead of scoring zero for it.
        val weighted = renormalise(pillars.filterIsInstance<Pillar.Measured>())
        val total = weighted.sumOf { it.score * it.weight }.roundToInt().coerceIn(0, 100)

        return HealthResult.Ready(
            HealthScore(
                total = total,
                rating = ratingFor(total),
                confidence = confidenceFor(input.completedMonths),
                // Swap in the weighted copies so the UI can show each pillar's real share.
                pillars = pillars.map { p -> weighted.firstOrNull { it.id == p.id } ?: p },
                nextStep = nextStep(weighted, total, input, income, expense)
            )
        )
    }

    private fun readiness(input: HealthInput, measurablePillars: Int): List<ReadinessStep> = listOf(
        ReadinessStep(Requirement.MIN_TRANSACTIONS, input.transactionCount >= MIN_TRANSACTIONS),
        ReadinessStep(Requirement.ONE_FULL_MONTH, input.completedMonths >= 1),
        // Without income nothing can be expressed as a share of what comes in, so this
        // is the one input the score genuinely cannot proceed without.
        ReadinessStep(Requirement.INCOME_LOGGED, input.typicalMonthlyIncome > 0.0),
        ReadinessStep(Requirement.ONE_MORE_PILLAR, measurablePillars >= MIN_MEASURABLE_PILLARS)
    )

    private fun savingsRatePillar(income: Double, expense: Double): Pillar {
        if (income <= 0.0) {
            return Pillar.Unavailable(PillarId.SAVINGS_RATE, UnavailableReason.NO_INCOME)
        }
        val rate = (income - expense) / income
        // Piecewise rather than linear: moving from spending everything to saving a fifth
        // matters far more than moving from a third to a half.
        val score = when {
            rate <= -0.25 -> 0.0
            rate < 0.0 -> 40 * (1 + rate / 0.25)
            rate < SAVINGS_RATE_TARGET -> 40 + 35 * (rate / SAVINGS_RATE_TARGET)
            rate < 0.40 -> 75 + 20 * ((rate - SAVINGS_RATE_TARGET) / 0.20)
            else -> 100.0
        }
        return Pillar.Measured(
            id = PillarId.SAVINGS_RATE,
            score = score.roundToInt().coerceIn(0, 100),
            value = rate,
            target = SAVINGS_RATE_TARGET,
            weight = 0.0,
            meetsTarget = rate >= SAVINGS_RATE_TARGET
        )
    }

    private fun budgetAdherencePillar(expense: Double, budget: Double?): Pillar {
        if (budget == null || budget <= 0.0) {
            return Pillar.Unavailable(PillarId.BUDGET_ADHERENCE, UnavailableReason.NO_BUDGET)
        }
        val ratio = expense / budget
        // Comfortably under budget earns full marks. Past it the penalty is steep,
        // because overspending compounds, but it never collapses to zero immediately.
        val score = when {
            ratio <= 0.85 -> 100.0
            ratio <= 1.0 -> 100 - 15 * ((ratio - 0.85) / 0.15)
            ratio >= 1.60 -> 0.0
            else -> 85 * (1 - (ratio - 1.0) / 0.60)
        }
        return Pillar.Measured(
            id = PillarId.BUDGET_ADHERENCE,
            score = score.roundToInt().coerceIn(0, 100),
            value = ratio,
            target = 1.0,
            weight = 0.0,
            meetsTarget = ratio <= 1.0
        )
    }

    private fun runwayPillar(expense: Double, declaredSavings: Double?): Pillar {
        if (declaredSavings == null) {
            return Pillar.Unavailable(
                PillarId.EMERGENCY_RUNWAY,
                UnavailableReason.NO_SAVINGS_DECLARED
            )
        }
        if (expense <= 0.0) {
            return Pillar.Unavailable(PillarId.EMERGENCY_RUNWAY, UnavailableReason.NO_SPENDING)
        }
        val months = declaredSavings.coerceAtLeast(0.0) / expense
        val score = when {
            months <= 0.0 -> 0.0
            months < 1.0 -> 30 * months
            months < RUNWAY_MONTHS_TARGET -> 30 + 45 * ((months - 1.0) / 2.0)
            months < 6.0 -> 75 + 25 * ((months - RUNWAY_MONTHS_TARGET) / 3.0)
            else -> 100.0
        }
        return Pillar.Measured(
            id = PillarId.EMERGENCY_RUNWAY,
            score = score.roundToInt().coerceIn(0, 100),
            value = months,
            target = RUNWAY_MONTHS_TARGET,
            weight = 0.0,
            meetsTarget = months >= RUNWAY_MONTHS_TARGET
        )
    }

    private fun commitmentPillar(income: Double, commitments: Double): Pillar {
        if (income <= 0.0) {
            return Pillar.Unavailable(PillarId.COMMITMENT_LOAD, UnavailableReason.NO_INCOME)
        }
        val ratio = commitments.coerceAtLeast(0.0) / income
        val score = when {
            ratio <= 0.20 -> 100.0
            ratio <= COMMITMENT_RATIO_TARGET -> 100 - 25 * ((ratio - 0.20) / 0.10)
            ratio >= 0.60 -> 0.0
            else -> 75 * (1 - (ratio - COMMITMENT_RATIO_TARGET) / 0.30)
        }
        return Pillar.Measured(
            id = PillarId.COMMITMENT_LOAD,
            score = score.roundToInt().coerceIn(0, 100),
            value = ratio,
            target = COMMITMENT_RATIO_TARGET,
            weight = 0.0,
            meetsTarget = ratio <= COMMITMENT_RATIO_TARGET
        )
    }

    private fun renormalise(measured: List<Pillar.Measured>): List<Pillar.Measured> {
        val totalWeight = measured.sumOf { BASE_WEIGHTS.getValue(it.id) }
        if (totalWeight <= 0.0) return measured
        return measured.map { it.copy(weight = BASE_WEIGHTS.getValue(it.id) / totalWeight) }
    }

    private fun ratingFor(score: Int): HealthRating = when {
        score >= 80 -> HealthRating.EXCELLENT
        score >= 65 -> HealthRating.GOOD
        score >= 45 -> HealthRating.FAIR
        else -> HealthRating.NEEDS_ATTENTION
    }

    private fun confidenceFor(completedMonths: Int): Confidence = when {
        completedMonths >= 4 -> Confidence.HIGH
        completedMonths >= 2 -> Confidence.MEDIUM
        else -> Confidence.LOW
    }

    /**
     * Picks the change worth the most points, which is not simply the weakest pillar: a
     * poor pillar carrying little weight moves the total less than a middling one
     * carrying a lot. The gain is obtained by rescoring with that pillar at its target,
     * so the figure shown is real arithmetic rather than an estimate.
     */
    private fun nextStep(
        weighted: List<Pillar.Measured>,
        currentTotal: Int,
        input: HealthInput,
        income: Double,
        expense: Double
    ): NextStep? {
        val candidate = weighted
            .filter { !it.meetsTarget }
            .maxByOrNull { (100 - it.score) * it.weight }
            ?: return null

        val projected = weighted
            .sumOf { p -> (if (p.id == candidate.id) 100.0 else p.score.toDouble()) * p.weight }
            .roundToInt().coerceIn(0, 100)
        val gain = (projected - currentTotal).coerceAtLeast(0)

        return when (candidate.id) {
            PillarId.SAVINGS_RATE -> NextStep(
                pillar = candidate.id,
                kind = StepKind.FREE_UP_CASH,
                projectedGain = gain,
                // What monthly reduction would lift saving to the target rate.
                amount = (income * SAVINGS_RATE_TARGET - (income - expense)).coerceAtLeast(0.0),
                categoryName = input.largestCategory?.name
            )

            PillarId.BUDGET_ADHERENCE -> NextStep(
                pillar = candidate.id,
                kind = StepKind.TRIM_TO_BUDGET,
                projectedGain = gain,
                amount = (expense - (input.monthlyBudget ?: 0.0)).coerceAtLeast(0.0),
                categoryName = input.largestCategory?.name
            )

            PillarId.EMERGENCY_RUNWAY -> NextStep(
                pillar = candidate.id,
                kind = StepKind.GROW_BUFFER,
                projectedGain = gain,
                amount = (expense * RUNWAY_MONTHS_TARGET - (input.declaredSavings ?: 0.0))
                    .coerceAtLeast(0.0),
                months = RUNWAY_MONTHS_TARGET
            )

            PillarId.COMMITMENT_LOAD -> NextStep(
                pillar = candidate.id,
                kind = StepKind.REDUCE_COMMITMENTS,
                projectedGain = gain,
                amount = (input.monthlyFixedCommitments - income * COMMITMENT_RATIO_TARGET)
                    .coerceAtLeast(0.0)
            )
        }
    }
}
