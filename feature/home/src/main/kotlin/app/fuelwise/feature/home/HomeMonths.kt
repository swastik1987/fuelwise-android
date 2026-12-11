package app.fuelwise.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fuelwise.core.designsystem.component.Delta
import app.fuelwise.core.designsystem.component.FwEntryTile
import app.fuelwise.core.designsystem.component.FwHeroCard
import app.fuelwise.core.designsystem.component.FwPagerDots
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.summary.MonthSummary
import app.fuelwise.core.domain.units.DisplayUnits
import app.fuelwise.core.model.QuantityUnit
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.format.efficiencyUnit
import app.fuelwise.core.ui.format.efficiencyValue
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/** How a month card reads its numbers: units, privacy mode, and whether mileage is only ever an estimate. */
internal data class MonthCardStyle(
    val quantity: QuantityUnit,
    val units: DisplayUnits,
    val hideAmounts: Boolean,
    /** Bi-fuel: mileage is always an estimate. */
    val mileageEstimate: Boolean,
)

/**
 * Home's month cards (user feedback, 12 Nov 2026): a full-width pager, this month first, swiping back through earlier
 * months. A card is the saffron hero (owner choice 11 Dec 2026) and opens Insights on its month;
 * the distance tile opens Trips filtered to it.
 */
@Composable
internal fun MonthPager(months: List<MonthSummary>, style: MonthCardStyle, actions: HomeActions, onInfo: () -> Unit) {
    if (months.isEmpty()) return
    val pager = rememberPagerState { months.size }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pager,
            pageSpacing = TILE_GAP,
            verticalAlignment = Alignment.Top,
            key = { months[it].month.toString() },
        ) { page ->
            val month = months[page]
            MonthCard(
                month = month,
                style = style,
                // This month opens Insights as it is; a past month opens on that whole month.
                onOpen = { actions.onOpenMonthInsights(month.month.takeIf { page != 0 }) },
                onOpenTrips = { actions.onOpenMonthTrips(month.month) },
                onInfo = onInfo,
                current = page == 0,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FwPagerDots(
                count = months.size,
                selected = pager.currentPage,
                description = stringResource(R.string.home_month_page, pager.currentPage + 1, months.size),
            )
        }
    }
}

@Composable
private fun MonthCard(
    month: MonthSummary,
    style: MonthCardStyle,
    onOpen: () -> Unit,
    onOpenTrips: () -> Unit,
    onInfo: () -> Unit,
    current: Boolean,
) {
    FwHeroCard(
        title = monthTitle(month.month, current),
        value = month.metrics.costPerKm?.let { money(it, style.hideAmounts, whole = false) } ?: "—",
        unit = stringResource(R.string.home_per_km),
        delta = month.costPerKmChange?.let { costDelta(it, month.month.minusMonths(1)) },
        tiles = listOf(mileageTile(month, style), drivenTile(month, onOpenTrips), spentTile(month, style)),
        hero = FwTheme.colors.hero,
        infoContentDescription = stringResource(R.string.home_cost_per_km_title),
        onInfo = onInfo,
        onClick = onOpen,
    )
}

@Composable
private fun mileageTile(month: MonthSummary, style: MonthCardStyle): FwEntryTile {
    val label = stringResource(
        if (month.mileageCarried || style.mileageEstimate) R.string.home_mileage_est else R.string.home_mileage,
    )
    val value = efficiencyValue(month.mileage?.kmPerUnit, style.quantity, style.units)
    val unit = efficiencyUnit(style.quantity, style.units).takeIf { month.mileage != null }
    val carried = stringResource(R.string.home_month_mileage_carried).takeIf { month.mileageCarried }
    return FwEntryTile(
        value = value,
        unit = unit,
        caption = label,
        captionIcon = FwIcons.Speed,
        tint = FwTheme.colors.tints.mileage,
        description = listOfNotNull(label, listOfNotNull(value, unit).joinToString(" "), carried).joinToString(", "),
    )
}

/** Kilometres driven over the number of trips; opens Trips on the month. "~" marks an estimate. */
@Composable
private fun drivenTile(month: MonthSummary, onOpenTrips: () -> Unit): FwEntryTile {
    val distance = month.metrics.distance
    val estimated = distance?.isEstimated == true
    val label = stringResource(if (estimated) R.string.home_driven_est else R.string.home_driven)
    val km = distance?.let { IndianNumberFormat.decimal(it.km, 0) }
    val unit = stringResource(R.string.home_km)
    val trips = pluralStringResource(R.plurals.home_trip_count, month.trips.count, month.trips.count)
    return FwEntryTile(
        value = km?.let { if (estimated) "~$it" else it } ?: "—",
        unit = unit.takeIf { km != null },
        caption = trips,
        captionIcon = FwIcons.Route,
        tint = FwTheme.colors.tints.distance,
        onClick = onOpenTrips,
        description = listOf(label, "${km ?: "—"} $unit", trips).joinToString(", "),
    )
}

/** Fuel used plus expenses (PRD F-03.5), so it isn't ₹0 in a month without a fill-up; what was paid sits under it. */
@Composable
private fun spentTile(month: MonthSummary, style: MonthCardStyle): FwEntryTile {
    val metrics = month.metrics
    val estimated = metrics.energyEstimated
    val label = stringResource(if (estimated) R.string.home_spent_est else R.string.home_spent)
    val spent = money(metrics.totalSpend, style.hideAmounts, whole = true)
    val paid = money(metrics.paidEnergy, style.hideAmounts, whole = true)
    return FwEntryTile(
        value = if (estimated && !style.hideAmounts) "~$spent" else spent,
        caption = if (estimated) stringResource(R.string.home_paid, paid) else label,
        captionIcon = if (estimated) FwIcons.Fuel else FwIcons.Cash,
        tint = FwTheme.colors.tints.fuel,
        description = listOfNotNull(
            label,
            spent,
            stringResource(R.string.home_paid_at_pump, paid).takeIf { estimated },
        ).joinToString(", "),
    )
}

/** "November · so far" for this month; "October", or "December 2025" outside this year. */
@Composable
private fun monthTitle(month: YearMonth, current: Boolean): String {
    val name = monthName(month, TextStyle.FULL)
    return when {
        current -> stringResource(R.string.home_month_so_far, name)
        month.year == YearMonth.now().year -> name
        else -> "$name ${month.year}"
    }
}

@Composable
private fun monthName(month: YearMonth, style: TextStyle): String =
    month.month.getDisplayName(style, LocalConfiguration.current.locales[0])

@Composable
private fun costDelta(change: Double, previous: YearMonth): Delta {
    val pct = (abs(change) * PERCENT).roundToInt()
    val direction = when {
        pct == 0 -> Delta.Direction.Flat
        change < 0 -> Delta.Direction.Down
        else -> Delta.Direction.Up
    }
    return Delta(
        label = stringResource(R.string.home_delta_vs, pct, monthName(previous, TextStyle.SHORT)),
        direction = direction,
        isImprovement = if (direction == Delta.Direction.Flat) null else change < 0,
    )
}
