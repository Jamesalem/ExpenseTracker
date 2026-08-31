// ui/components/cards/HealthWording.kt
package com.jamesalem.expensetracker.ui.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jamesalem.expensetracker.R
import com.jamesalem.expensetracker.data.math.FinancialHealthEngine
import com.jamesalem.expensetracker.data.util.CurrencyFormatter
import java.util.Locale

/**
 * The words for every enum the health engine emits.
 *
 * The engine deliberately returns nothing a person could read — a pillar is an id, a
 * shortfall is a [FinancialHealthEngine.StepKind] with a raw amount attached. That split
 * only pays off if the wording lives in exactly one place: the home card and the health
 * screen show the same pillars, and when they each carried their own phrasing the same
 * number was described two different ways on two screens.
 *
 * Percentages and month counts are built here rather than embedded in the resource, so a
 * literal `%` never reaches `String.format` through a positional argument.
 */

@Composable
internal fun healthRatingLabel(rating: FinancialHealthEngine.HealthRating): String =
    stringResource(
        when (rating) {
            FinancialHealthEngine.HealthRating.EXCELLENT -> R.string.health_rating_excellent
            FinancialHealthEngine.HealthRating.GOOD -> R.string.health_rating_good
            FinancialHealthEngine.HealthRating.FAIR -> R.string.health_rating_fair
            FinancialHealthEngine.HealthRating.NEEDS_ATTENTION -> R.string.health_rating_needs_attention
        }
    )

@Composable
internal fun healthConfidenceLabel(confidence: FinancialHealthEngine.Confidence): String =
    stringResource(
        when (confidence) {
            FinancialHealthEngine.Confidence.LOW -> R.string.health_confidence_low
            FinancialHealthEngine.Confidence.MEDIUM -> R.string.health_confidence_medium
            FinancialHealthEngine.Confidence.HIGH -> R.string.health_confidence_high
        }
    )

/** How much history the score rests on, said plainly rather than as a badge alone. */
@Composable
internal fun healthConfidenceBody(confidence: FinancialHealthEngine.Confidence): String =
    stringResource(
        when (confidence) {
            FinancialHealthEngine.Confidence.LOW -> R.string.health_confidence_low_body
            FinancialHealthEngine.Confidence.MEDIUM -> R.string.health_confidence_medium_body
            FinancialHealthEngine.Confidence.HIGH -> R.string.health_confidence_high_body
        }
    )

@Composable
internal fun healthPillarTitle(id: FinancialHealthEngine.PillarId): String =
    stringResource(
        when (id) {
            FinancialHealthEngine.PillarId.SAVINGS_RATE -> R.string.health_pillar_savings_title
            FinancialHealthEngine.PillarId.BUDGET_ADHERENCE -> R.string.health_pillar_budget_title
            FinancialHealthEngine.PillarId.EMERGENCY_RUNWAY -> R.string.health_pillar_runway_title
            FinancialHealthEngine.PillarId.COMMITMENT_LOAD -> R.string.health_pillar_commitments_title
        }
    )

/** One-word form, for the four pills that have to fit across a card. */
@Composable
internal fun healthPillarShortLabel(id: FinancialHealthEngine.PillarId): String =
    stringResource(
        when (id) {
            FinancialHealthEngine.PillarId.SAVINGS_RATE -> R.string.health_pillar_savings_short
            FinancialHealthEngine.PillarId.BUDGET_ADHERENCE -> R.string.health_pillar_budget_short
            FinancialHealthEngine.PillarId.EMERGENCY_RUNWAY -> R.string.health_pillar_runway_short
            FinancialHealthEngine.PillarId.COMMITMENT_LOAD -> R.string.health_pillar_commitments_short
        }
    )

/**
 * The pillar's value stated against its target in that pillar's own units — a rate, a
 * share of a budget, a number of months. A single "62/100" says nothing a person can act
 * on; "2.1 months of cover, aim for 3.0 months" says what the number is measuring.
 */
@Composable
internal fun healthPillarValueSummary(pillar: FinancialHealthEngine.Pillar.Measured): String =
    when (pillar.id) {
        FinancialHealthEngine.PillarId.SAVINGS_RATE -> stringResource(
            R.string.health_pillar_savings_value,
            formatHealthPercent(pillar.value),
            formatHealthPercent(pillar.target)
        )

        FinancialHealthEngine.PillarId.BUDGET_ADHERENCE -> stringResource(
            R.string.health_pillar_budget_value,
            formatHealthPercent(pillar.value)
        )

        FinancialHealthEngine.PillarId.EMERGENCY_RUNWAY -> stringResource(
            R.string.health_pillar_runway_value,
            healthMonthsText(pillar.value),
            healthMonthsText(pillar.target)
        )

        FinancialHealthEngine.PillarId.COMMITMENT_LOAD -> stringResource(
            R.string.health_pillar_commitments_value,
            formatHealthPercent(pillar.value),
            formatHealthPercent(pillar.target)
        )
    }

/** What is missing, phrased as the thing to supply rather than as the thing that failed. */
@Composable
internal fun healthUnavailableBody(reason: FinancialHealthEngine.UnavailableReason): String =
    stringResource(
        when (reason) {
            FinancialHealthEngine.UnavailableReason.NO_INCOME -> R.string.health_unavailable_no_income
            FinancialHealthEngine.UnavailableReason.NO_BUDGET -> R.string.health_unavailable_no_budget
            FinancialHealthEngine.UnavailableReason.NO_SAVINGS_DECLARED ->
                R.string.health_unavailable_no_savings_declared
            FinancialHealthEngine.UnavailableReason.NO_SPENDING -> R.string.health_unavailable_no_spending
        }
    )

@Composable
internal fun healthRequirementLabel(requirement: FinancialHealthEngine.Requirement): String =
    stringResource(
        when (requirement) {
            FinancialHealthEngine.Requirement.MIN_TRANSACTIONS -> R.string.health_requirement_min_transactions
            FinancialHealthEngine.Requirement.ONE_FULL_MONTH -> R.string.health_requirement_one_full_month
            FinancialHealthEngine.Requirement.INCOME_LOGGED -> R.string.health_requirement_income_logged
            FinancialHealthEngine.Requirement.ONE_MORE_PILLAR -> R.string.health_requirement_one_more_pillar
        }
    )

@Composable
internal fun healthRequirementBody(requirement: FinancialHealthEngine.Requirement): String =
    stringResource(
        when (requirement) {
            FinancialHealthEngine.Requirement.MIN_TRANSACTIONS ->
                R.string.health_requirement_min_transactions_body
            FinancialHealthEngine.Requirement.ONE_FULL_MONTH ->
                R.string.health_requirement_one_full_month_body
            FinancialHealthEngine.Requirement.INCOME_LOGGED ->
                R.string.health_requirement_income_logged_body
            FinancialHealthEngine.Requirement.ONE_MORE_PILLAR ->
                R.string.health_requirement_one_more_pillar_body
        }
    )

/** The action itself, with the amount in it, so the headline is the whole instruction. */
@Composable
internal fun healthNextStepHeadline(
    step: FinancialHealthEngine.NextStep,
    currencyCode: String,
    decimalPlaces: Int,
    useGrouping: Boolean
): String {
    val amount = CurrencyFormatter.format(
        amount = step.amount ?: 0.0,
        currencyCode = currencyCode,
        decimalPlaces = decimalPlaces,
        useGrouping = useGrouping
    )
    return stringResource(
        when (step.kind) {
            FinancialHealthEngine.StepKind.FREE_UP_CASH -> R.string.health_step_free_up_cash
            FinancialHealthEngine.StepKind.TRIM_TO_BUDGET -> R.string.health_step_trim_to_budget
            FinancialHealthEngine.StepKind.GROW_BUFFER -> R.string.health_step_grow_buffer
            FinancialHealthEngine.StepKind.REDUCE_COMMITMENTS -> R.string.health_step_reduce_commitments
        },
        amount
    )
}

@Composable
internal fun healthNextStepBody(
    step: FinancialHealthEngine.NextStep,
    currencyCode: String,
    decimalPlaces: Int,
    useGrouping: Boolean
): String {
    val amount = CurrencyFormatter.format(
        amount = step.amount ?: 0.0,
        currencyCode = currencyCode,
        decimalPlaces = decimalPlaces,
        useGrouping = useGrouping
    )
    val category = step.categoryName

    return when (step.kind) {
        // The largest category is only named when there is one: "trim your biggest
        // category" is useless advice when the engine could not identify it.
        FinancialHealthEngine.StepKind.FREE_UP_CASH ->
            if (category != null) {
                stringResource(R.string.health_step_free_up_cash_body, amount, category)
            } else {
                stringResource(R.string.health_step_free_up_cash_body_plain, amount)
            }

        FinancialHealthEngine.StepKind.TRIM_TO_BUDGET ->
            if (category != null) {
                stringResource(R.string.health_step_trim_to_budget_body, amount, category)
            } else {
                stringResource(R.string.health_step_trim_to_budget_body_plain, amount)
            }

        FinancialHealthEngine.StepKind.GROW_BUFFER -> stringResource(
            R.string.health_step_grow_buffer_body,
            healthMonthsText(step.months ?: FinancialHealthEngine.RUNWAY_MONTHS_TARGET)
        )

        FinancialHealthEngine.StepKind.REDUCE_COMMITMENTS ->
            stringResource(R.string.health_step_reduce_commitments_body)
    }
}

@Composable
internal fun healthMonthsText(months: Double): String = stringResource(
    R.string.health_months_value,
    String.format(Locale.getDefault(), "%.1f", months)
)

/**
 * A rate or ratio as a whole percentage. No decimals: the pillars move in whole points
 * and "19.7%" invites a precision the medians underneath do not have.
 */
internal fun formatHealthPercent(value: Double): String =
    String.format(Locale.getDefault(), "%.0f%%", value * 100)
