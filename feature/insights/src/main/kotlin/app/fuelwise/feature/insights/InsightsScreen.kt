package app.fuelwise.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fuelwise.core.designsystem.component.Delta
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwCard
import app.fuelwise.core.designsystem.component.FwEmptyState
import app.fuelwise.core.designsystem.component.FwEntryTile
import app.fuelwise.core.designsystem.component.FwFilterChip
import app.fuelwise.core.designsystem.component.FwHeroCard
import app.fuelwise.core.designsystem.component.FwIconBadge
import app.fuelwise.core.designsystem.component.FwInfoSheet
import app.fuelwise.core.designsystem.component.FwProgressBar
import app.fuelwise.core.designsystem.component.FwSectionHeader
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.insights.CustomRange
import app.fuelwise.core.domain.insights.InsightCard
import app.fuelwise.core.domain.insights.InsightPeriod
import app.fuelwise.core.domain.insights.InsightsReport
import app.fuelwise.core.domain.units.DisplayUnits
import app.fuelwise.core.model.QuantityUnit
import app.fuelwise.core.ui.entry.EntryDateRangePicker
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.format.UnitFormat
import app.fuelwise.core.ui.format.efficiencyText
import app.fuelwise.core.ui.format.efficiencyUnit
import app.fuelwise.core.ui.format.efficiencyValue
import app.fuelwise.core.ui.vehicle.AllVehiclesPill
import app.fuelwise.core.ui.vehicle.VehicleSwitcherPill
import app.fuelwise.core.ui.vehicle.VehicleSwitcherSheet
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class InsightsActions(
    val onAddEntry: () -> Unit = {},
    val onOpenChart: (ChartKind, InsightPeriod, Boolean, CustomRange?) -> Unit = { _, _, _, _ -> },
    val onOpenRecap: () -> Unit = {},
    val onPeriod: (InsightPeriod) -> Unit = {},
    val onSelectVehicle: (String?) -> Unit = {},
    /** A picked range (PRD F-06 custom period). */
    val onCustom: (from: LocalDate, to: LocalDate) -> Unit = { _, _ -> },
    /** Years the purchase price is spread over (PRD F-03.5). */
    val onOwnershipYears: (Int) -> Unit = {},
)

@Composable
internal fun InsightsScreen(
    onAddEntry: () -> Unit,
    onOpenChart: (ChartKind, InsightPeriod, Boolean, CustomRange?) -> Unit,
    onOpenRecap: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InsightsContent(
        state,
        InsightsActions(
            onAddEntry,
            onOpenChart,
            onOpenRecap,
            viewModel::selectPeriod,
            viewModel::selectVehicle,
            viewModel::selectCustom,
            viewModel::setOwnershipYears,
        ),
    )
}

/** Insights overview (design.md screen 14). */
@Composable
internal fun InsightsContent(state: InsightsSnapshot?, actions: InsightsActions) {
    var switcherOpen by rememberSaveable { mutableStateOf(false) }
    var info by rememberSaveable { mutableStateOf(false) }
    var pickingRange by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        if (state == null) return@Column
        val report = state.report
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(
                WindowInsets.statusBars,
            ).height(64.dp).padding(horizontal = FwTheme.spacing.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val vehicle = state.selected
            when {
                vehicle == null -> Unit
                state.allVehicles -> AllVehiclesPill(onClick = { switcherOpen = true })
                else -> VehicleSwitcherPill(vehicle, onClick = { switcherOpen = true })
            }
        }
        Row(
            Modifier.horizontalScroll(
                rememberScrollState(),
            ).padding(horizontal = FwTheme.spacing.gutter, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InsightPeriod.entries.forEach { p ->
                // The custom chip shows its days once picked, and always opens the picker.
                val label = if (p == state.period) periodLabel(state) else stringResource(p.label)
                FwFilterChip(label, p == state.period, {
                    if (p == InsightPeriod.Custom) pickingRange = true else actions.onPeriod(p)
                })
            }
        }
        if (report == null || report.isEmpty) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FwEmptyState(
                    icon = FwIcons.Insights,
                    headline = stringResource(R.string.insights_empty_title),
                    body = stringResource(R.string.insights_empty_body),
                    actionLabel = stringResource(R.string.insights_empty_action),
                    onAction = actions.onAddEntry,
                )
            }
        } else {
            Overview(state, report, actions) { info = true }
        }
    }
    if (pickingRange && state != null) {
        EntryDateRangePicker(
            initialFrom = state.custom?.from,
            initialTo = state.custom?.to,
            onPicked = { from, to ->
                pickingRange = false
                actions.onCustom(from, to)
            },
            onDismiss = { pickingRange = false },
        )
    }
    if (switcherOpen && state != null) {
        VehicleSwitcherSheet(
            vehicles = state.vehicles,
            selectedId = if (state.allVehicles) null else state.selected?.id,
            onSelect = {
                actions.onSelectVehicle(it)
                switcherOpen = false
            },
            onAddVehicle = { switcherOpen = false },
            onDismiss = { switcherOpen = false },
            showAllVehicles = state.vehicles.size > 1,
        )
    }
    if (info) {
        FwInfoSheet(
            stringResource(R.string.insights_info_cpk_title),
            listOf(stringResource(R.string.insights_info_cpk_body), stringResource(R.string.insights_info_tiles_body)),
            onDismiss = { info = false },
        )
    }
}

@Composable
private fun Overview(state: InsightsSnapshot, report: InsightsReport, actions: InsightsActions, onInfo: () -> Unit) {
    val quantity = report.energyType?.canonicalUnit ?: QuantityUnit.LITRE
    Column(
        Modifier.verticalScroll(
            rememberScrollState(),
        ).padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.m),
    ) {
        Hero(state, report, quantity, onInfo)
        MonthlySpendCard(report) {
            actions.onOpenChart(ChartKind.MonthlySpend, state.period, state.allVehicles, state.custom)
        }
        val (soon, cards) = report.cards.partition { it is InsightCard.ComingSoon }
        cards.forEach { InsightCardView(it, quantity, state.units) }
        // R1 has no billing (PRD D15): no lock, no price, nothing that leads to a purchase.
        if (soon.isNotEmpty()) {
            Text(
                stringResource(R.string.insights_more_soon),
                style = FwTheme.type.bodyS,
                color = FwTheme.colors.ink2,
            )
        }
        report.ownership?.let { OwnershipCard(it, actions.onOwnershipYears) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FwSectionHeader(stringResource(R.string.insights_charts))
            // Monthly spend has its own card above.
            val charts = ChartKind.entries.filter {
                it != ChartKind.MonthlySpend && (!it.needsOneVehicle || report.energyType != null)
            }
            charts.forEach { kind ->
                FwCard(onClick = {
                    actions.onOpenChart(kind, state.period, state.allVehicles, state.custom)
                }, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(kind.title),
                            style = FwTheme.type.label,
                            color = FwTheme.colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(painterResource(FwIcons.ChevronRight), null, tint = FwTheme.colors.ink3)
                    }
                    ChartPreview(kind, report, state.units, Modifier.padding(top = 10.dp))
                }
            }
        }
        if (!state.allVehicles) {
            FwSectionHeader(title = stringResource(R.string.recap_title))
            FwCard(onClick = actions.onOpenRecap, contentPadding = PaddingValues(16.dp)) {
                Text(stringResource(R.string.recap_entry), style = FwTheme.type.body, color = FwTheme.colors.ink)
            }
        }
    }
}

/** Cost per km in indigo, with what it's made of (owner choice 11 Dec 2026). */
@Composable
private fun Hero(state: InsightsSnapshot, report: InsightsReport, quantity: QuantityUnit, onInfo: () -> Unit) {
    val m = report.metrics
    FwHeroCard(
        title = stringResource(R.string.insights_hero_overline, periodLabel(state)),
        value = m.costPerKm?.let { IndianNumberFormat.rupees(it) } ?: "—",
        unit = stringResource(R.string.insights_per_km),
        delta = report.costPerKmChange?.let { costDelta(it) },
        tiles = heroTiles(state, report, quantity),
        hero = FwTheme.colors.heroAlt,
        infoContentDescription = stringResource(R.string.insights_info_cpk_title),
        onInfo = onInfo,
        // Total spent counts fuel used (PRD F-03.5); what the fill-ups actually cost, and what ₹/km leaves out.
        footnote = listOfNotNull(
            m.paidEnergy.takeIf { m.energyEstimated }
                ?.let { stringResource(R.string.insights_paid_at_pump, IndianNumberFormat.rupeesWhole(it)) },
            m.excludedExpenses.takeIf { it.paise > 0 }
                ?.let { stringResource(R.string.insights_excluded, IndianNumberFormat.rupeesWhole(it)) },
        ).joinToString(" · ").ifEmpty { null },
    )
}

@Composable
private fun heroTiles(state: InsightsSnapshot, report: InsightsReport, quantity: QuantityUnit): List<FwEntryTile> {
    val m = report.metrics
    val tints = FwTheme.colors.tints
    val spent = IndianNumberFormat.rupeesWhole(m.totalSpend)
    val perDay = stringResource(R.string.insights_per_day, IndianNumberFormat.rupeesWhole(m.costPerDay))
    val km = m.distance?.let { IndianNumberFormat.decimal(state.units.distance.fromKm(it.km), 0) } ?: "—"
    val distanceUnit = stringResource(UnitFormat.distance(state.units.distance))
    val distanceLabel = stringResource(R.string.insights_distance)
    val third = if (report.energyType != null) {
        val label = stringResource(R.string.insights_avg_mileage)
        val value = efficiencyValue(report.average?.kmPerUnit, quantity, state.units)
        val unit = efficiencyUnit(quantity, state.units)
        val best = report.best?.let {
            stringResource(R.string.insights_best, efficiencyValue(it.kmPerUnit, quantity, state.units))
        }
        FwEntryTile(
            value,
            unit,
            best ?: label,
            FwIcons.Speed,
            tints.mileage,
            description = listOfNotNull(label, "$value $unit", best).joinToString(", "),
        )
    } else {
        FwEntryTile(
            report.fillCount.toString(),
            caption = stringResource(R.string.insights_fill_ups),
            captionIcon = FwIcons.Fuel,
            tint = tints.fuel,
        )
    }
    return listOf(
        FwEntryTile(
            spent,
            caption = perDay,
            captionIcon = FwIcons.Cash,
            tint = tints.money,
            description = listOf(stringResource(R.string.insights_total_spent), spent, perDay).joinToString(", "),
        ),
        FwEntryTile(
            km,
            distanceUnit,
            if (m.distance?.isEstimated == true) stringResource(R.string.insights_estimated) else distanceLabel,
            FwIcons.Road,
            tints.distance,
            description = "$distanceLabel, $km $distanceUnit",
        ),
        third,
    )
}

/** Fuel and expenses per month, stacked; opens the full chart. */
@Composable
private fun MonthlySpendCard(report: InsightsReport, onOpen: () -> Unit) {
    val latest = report.monthlySpend.lastOrNull() ?: return
    FwCard(onClick = onOpen, contentPadding = PaddingValues(FwTheme.spacing.m)) {
        CardHeader(
            FwBadge(FwIcons.Insights, FwTheme.colors.badges.insight),
            stringResource(R.string.chart_monthly_spend),
            IndianNumberFormat.rupeesWhole(latest.total),
        )
        SpendBars(report.monthlySpend, Modifier.padding(top = FwTheme.spacing.m))
    }
}

/** Icon, title and an optional figure, like an entry card's header. */
@Composable
private fun CardHeader(badge: FwBadge, title: String, figure: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
    ) {
        FwIconBadge(badge)
        Text(title, style = FwTheme.type.label, color = FwTheme.colors.ink, modifier = Modifier.weight(1f))
        figure?.let { Text(it, style = FwTheme.type.amount, color = FwTheme.colors.ink) }
    }
}

@Composable
private fun InsightCardView(card: InsightCard, quantity: QuantityUnit, units: DisplayUnits) {
    val badges = FwTheme.colors.badges
    when (card) {
        is InsightCard.MileageDrop -> FwCard(contentPadding = PaddingValues(FwTheme.spacing.m)) {
            CardHeader(FwBadge(FwIcons.TrendDown, badges.fuel), stringResource(R.string.card_mileage_drop_title))
            Body(stringResource(R.string.card_mileage_drop_body, percent(card.fraction)))
        }

        is InsightCard.RealVsClaimed -> FwCard(contentPadding = PaddingValues(FwTheme.spacing.m)) {
            CardHeader(
                FwBadge(FwIcons.Verified, badges.personal),
                stringResource(R.string.card_real_vs_claimed_title),
                stringResource(R.string.card_percent, percent(card.ratio)),
            )
            FwProgressBar(card.ratio.toFloat(), badges.personal, Modifier.padding(top = FwTheme.spacing.s))
            Body(
                stringResource(
                    R.string.card_real_vs_claimed_body,
                    efficiencyText(card.actualKmPerUnit, quantity, units),
                    efficiencyText(card.claimedKmPerUnit, quantity, units),
                ),
            )
        }

        is InsightCard.ComingSoon -> Unit
    }
}

@Composable
private fun Body(text: String) {
    Text(
        text,
        style = FwTheme.type.bodyS,
        color = FwTheme.colors.ink2,
        modifier = Modifier.padding(top = FwTheme.spacing.xs),
    )
}

@Composable
private fun costDelta(change: Double): Delta {
    val pct = (abs(change) * PERCENT).roundToInt()
    val direction = when {
        pct == 0 -> Delta.Direction.Flat
        change < 0 -> Delta.Direction.Down
        else -> Delta.Direction.Up
    }
    return Delta(
        label = stringResource(R.string.insights_delta_previous, pct),
        direction = direction,
        isImprovement = if (direction == Delta.Direction.Flat) null else change < 0,
    )
}

private fun percent(fraction: Double): Int = (fraction * PERCENT).roundToInt()

private const val PERCENT = 100

/** The period as shown in headings: "3M", or "1 Aug – 30 Sep" for a picked range. */
@Composable
internal fun periodLabel(state: InsightsSnapshot): String =
    state.custom?.takeIf { state.period == InsightPeriod.Custom }
        ?.let { stringResource(R.string.period_custom_range, shortDay(it.from), shortDay(it.to)) }
        ?: stringResource(state.period.label)

/** "5 Oct" for the custom period chip. */
private fun shortDay(date: LocalDate): String = date.format(SHORT_DAY)

private val SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
