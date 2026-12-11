package app.fuelwise.core.domain.engine

import app.fuelwise.core.model.Money
import app.fuelwise.core.model.sum
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

/** An odometer reading from any entry (fill-up, charge, expense with odometer, trip end). */
data class OdometerReading(val odometerKm: Double, val atUtcMs: Long)

/**
 * Distance a GPS or automatic trip recorded, at its start (PRD F-21.5). Not an odometer reading: GPS km aren't
 * odometer km.
 */
data class GpsDistance(val atUtcMs: Long, val km: Double, val endUtcMs: Long = atUtcMs)

/** Money spent on a vehicle. FASTag recharges are transfers, not spends, and never appear here (PRD F-10.3). */
data class Spend(
    val amount: Money,
    val atUtcMs: Long,
    val kind: Kind,
    /** From the expense category setting. Default excludes "Purchase" and "Loan EMI" (PRD F-03.5). */
    val includeInCostPerKm: Boolean = true,
) {
    enum class Kind { Energy, Expense }
}

/** A half-open time range [startUtcMs, endUtcMs). */
data class Period(val startUtcMs: Long, val endUtcMs: Long) {
    init {
        require(endUtcMs > startUtcMs) { "Period must end after it starts" }
    }

    operator fun contains(atUtcMs: Long) = atUtcMs in startUtcMs until endUtcMs

    val days: Double get() = (endUtcMs - startUtcMs).toDouble() / MS_PER_DAY
}

/** Distance driven in a period. [isEstimated] means it was interpolated from readings outside the period. */
data class PeriodDistance(val km: Double, val isEstimated: Boolean)

data class CostMetrics(
    /** Fuel or charging paid (amount after discount). */
    val energySpend: Money,
    /** Expenses that count toward cost per km. */
    val includedExpenses: Money,
    /** Expenses left out of cost per km (e.g. purchase, loan EMI). Still part of [totalSpend]. */
    val excludedExpenses: Money,
    val distance: PeriodDistance?,
    /** (energy + included expenses) ÷ km, rounded to the paisa. Null without distance. */
    val costPerKm: Money?,
    val energyCostPerKm: Money?,
    val costPerDay: Money,
    /** Cost per day scaled to an average month (30.4375 days). */
    val monthlyBurn: Money,
    /** Fuel or charging actually paid in the period ("Paid at the pump"); [energySpend] itself on the paid basis. */
    val paidEnergy: Money = energySpend,
    /** [energySpend] is fuel used (km × the vehicle's rate), an estimate, not money paid. */
    val energyEstimated: Boolean = false,
) {
    val totalSpend: Money get() = energySpend + includedExpenses + excludedExpenses
    val costBasis: Money get() = energySpend + includedExpenses
}

/** Period cost metrics (PRD F-03.5). Combined cost/km is exact for bi-fuel vehicles, so it's their hero metric. */
class ComputeCostMetrics @Inject constructor() {
    operator fun invoke(spends: List<Spend>, readings: List<OdometerReading>, period: Period): CostMetrics {
        val inPeriod = spends.filter { it.atUtcMs in period }
        val energy = inPeriod.filter { it.kind == Spend.Kind.Energy }.map { it.amount }.sum()
        val expenses = inPeriod.filter { it.kind == Spend.Kind.Expense }
        val included = expenses.filter { it.includeInCostPerKm }.map { it.amount }.sum()
        val excluded = expenses.filterNot { it.includeInCostPerKm }.map { it.amount }.sum()
        val distance = distanceInPeriod(readings, period)
        val basis = energy + included
        val perDay = basis.divideBy(period.days)
        return CostMetrics(
            energySpend = energy,
            includedExpenses = included,
            excludedExpenses = excluded,
            distance = distance,
            costPerKm = distance?.takeIf { it.km > 0.0 }?.let { basis.divideBy(it.km) },
            energyCostPerKm = distance?.takeIf { it.km > 0.0 }?.let { energy.divideBy(it.km) },
            costPerDay = perDay,
            monthlyBurn = basis.divideBy(period.days / DAYS_PER_MONTH),
        )
    }

    /**
     * The fuel-used basis (owner decision 12 Nov 2026; PRD F-03.5): energy is km driven in [period] × the vehicle's
     * fuel cost per km ([FuelUse]), so a period without a fill-up still costs what its km burnt. Distance runs from the
     * odometer at the period's start to its end, GPS trips included, so it adds up across months. Without a rate yet
     * it falls back to money paid.
     */
    fun fuelUsed(spends: List<Spend>, use: FuelUse, period: Period): CostMetrics {
        val paid = invoke(spends, use.readings, period)
        val sorted = use.readings.sortedWith(BY_TIME)
        val energy = use.cost(period) { t -> odometerAt(sorted, t) } ?: return paid
        val distance = paid.distance
        val basis = energy + paid.includedExpenses
        val km = distance?.km?.takeIf { it > 0.0 }
        return paid.copy(
            energySpend = energy,
            costPerKm = km?.let { basis.divideBy(it) },
            energyCostPerKm = km?.let { energy.divideBy(it) },
            costPerDay = basis.divideBy(period.days),
            monthlyBurn = basis.divideBy(period.days / DAYS_PER_MONTH),
            paidEnergy = paid.energySpend,
            energyEstimated = true,
        )
    }

    /**
     * Kilometres on the odometer between the period's start and its end. Each boundary is interpolated from the closest
     * readings on either side (clamped to known data, never extrapolated past it). So km driven since a reading made
     * before the period count, even when nobody recorded them: a car driven without this phone (owner report, 11 Dec
     * 2026). Labelled estimated with fewer than two readings inside the period.
     */
    fun distanceInPeriod(readings: List<OdometerReading>, period: Period): PeriodDistance? {
        val sorted = readings.sortedWith(BY_TIME)
        val start = odometerAt(sorted, period.startUtcMs) ?: return null
        val end = odometerAt(sorted, period.endUtcMs) ?: return null
        return PeriodDistance(
            (end - start).coerceAtLeast(0.0),
            isEstimated = sorted.count { it.atUtcMs in period } < 2,
        )
    }

    private fun odometerAt(sorted: List<OdometerReading>, atUtcMs: Long): Double? {
        val before = sorted.lastOrNull { it.atUtcMs <= atUtcMs }
        val after = sorted.firstOrNull { it.atUtcMs >= atUtcMs }
        return when {
            before != null && after != null && after.atUtcMs > before.atUtcMs -> {
                val fraction = (atUtcMs - before.atUtcMs).toDouble() / (after.atUtcMs - before.atUtcMs)
                before.odometerKm + fraction * (after.odometerKm - before.odometerKm)
            }

            before != null -> before.odometerKm

            after != null -> after.odometerKm

            else -> null
        }
    }

    private companion object {
        const val DAYS_PER_MONTH = 30.4375
        val BY_TIME = compareBy<OdometerReading>({ it.atUtcMs }, { it.odometerKm })
    }
}

/** Divides money by a positive quantity, rounding half-up to the paisa. */
internal fun Money.divideBy(divisor: Double): Money {
    require(divisor > 0.0) { "Divisor must be positive" }
    val paise = BigDecimal.valueOf(paise).divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_UP)
    return Money(paise.longValueExact())
}

internal const val MS_PER_DAY = 86_400_000.0
