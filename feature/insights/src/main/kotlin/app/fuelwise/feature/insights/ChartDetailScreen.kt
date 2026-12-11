package app.fuelwise.feature.insights

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwEntryTile
import app.fuelwise.core.designsystem.component.FwInfoSheet
import app.fuelwise.core.designsystem.component.FwMetricTile
import app.fuelwise.core.designsystem.component.FwRow
import app.fuelwise.core.designsystem.component.FwRowCard
import app.fuelwise.core.designsystem.component.FwSectionHeader
import app.fuelwise.core.designsystem.component.FwTextButton
import app.fuelwise.core.designsystem.component.FwTileRow
import app.fuelwise.core.designsystem.component.FwTopBar
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.insights.InsightsReport
import app.fuelwise.core.domain.units.DisplayUnits
import app.fuelwise.core.model.Money
import app.fuelwise.core.model.QuantityUnit
import app.fuelwise.core.model.sum
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.format.efficiencyText
import app.fuelwise.core.ui.format.efficiencyUnit
import app.fuelwise.core.ui.format.efficiencyValue

@Composable
internal fun ChartDetailScreen(onBack: () -> Unit, viewModel: ChartDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChartDetailContent(viewModel.chart, state, onBack)
}

/** Chart detail (design.md screen 15): summary numbers, the chart, a data table toggle and the formula sheet. */
@Composable
internal fun ChartDetailContent(kind: ChartKind, state: InsightsSnapshot?, onBack: () -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    var showFormula by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        FwTopBar(
            title = stringResource(kind.title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.insights_back),
            actions = {
                IconButton(onClick = { showFormula = true }) {
                    Icon(
                        painterResource(FwIcons.Info),
                        stringResource(R.string.insights_how_calculated),
                        tint = FwTheme.colors.ink,
                    )
                }
            },
        )
        val report = state?.report ?: return@Column
        Column(
            Modifier.verticalScroll(
                rememberScrollState(),
            ).padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xl),
        ) {
            Text(
                periodLabel(state),
                style = FwTheme.type.bodyS,
                color = FwTheme.colors.ink2,
            )
            Summary(kind, report, state.units)
            if (report.series(kind, state.units).isEmpty()) {
                Text(stringResource(R.string.chart_no_data), style = FwTheme.type.body, color = FwTheme.colors.ink2)
            } else {
                ChartView(kind, report, state.categories, state.units, cityPrices = state.cityPrices)
                // The category bars already say every figure in words.
                if (kind != ChartKind.SpendByCategory) {
                    val rows = report.rows(kind, state.categories, state.units, state.cityPrices)
                    Readings(kind, rows, showAll) { showAll = !showAll }
                }
            }
        }
    }
    if (showFormula) {
        FwInfoSheet(stringResource(kind.title), listOf(stringResource(kind.formula)), onDismiss = {
            showFormula = false
        })
    }
}

@Composable
private fun Summary(kind: ChartKind, report: InsightsReport, units: DisplayUnits) {
    val unit = report.energyUnit()
    val tints = FwTheme.colors.tints
    val tiles: List<FwEntryTile> = when (kind) {
        ChartKind.Mileage -> listOfNotNull(
            report.average?.let { mileageTile(R.string.summary_average, it.kmPerUnit, report, units, FwIcons.Speed) },
            report.best?.let { mileageTile(R.string.summary_best, it.kmPerUnit, report, units, FwIcons.TrendUp) },
            report.claimedKmPerUnit?.let {
                mileageTile(R.string.summary_claimed, it, report, units, FwIcons.Verified).copy(tint = tints.neutral)
            },
        )

        ChartKind.MonthlySpend -> listOf(
            moneyTile(R.string.summary_total, IndianNumberFormat.rupeesWhole(report.metrics.totalSpend)),
            moneyTile(R.string.summary_per_month, IndianNumberFormat.rupeesWhole(report.metrics.monthlyBurn)),
        )

        ChartKind.PricePaid -> listOfNotNull(
            report.averageUnitPrice?.let {
                moneyTile(R.string.summary_average, IndianNumberFormat.rupees(it), "/$unit")
            },
            report.averageFillQuantity?.let {
                FwEntryTile(
                    IndianNumberFormat.decimal(it, 1),
                    unit,
                    stringResource(R.string.summary_avg_fill),
                    FwIcons.Drop,
                    tints.fuel,
                )
            },
        )

        ChartKind.CostPerKm -> listOfNotNull(
            report.metrics.costPerKm?.let {
                moneyTile(R.string.summary_period, IndianNumberFormat.rupees(it), "/km")
            },
            report.metrics.energyCostPerKm?.let {
                moneyTile(R.string.summary_energy_only, IndianNumberFormat.rupees(it), "/km")
                    .copy(captionIcon = FwIcons.Fuel, tint = tints.fuel)
            },
        )

        ChartKind.SpendByCategory -> listOf(
            moneyTile(
                R.string.summary_total,
                IndianNumberFormat.rupeesWhole(
                    report.spendByCategory.map { it.amount }.sum().takeIf { it.paise > 0 } ?: Money.ZERO,
                ),
            ),
        )

        ChartKind.Odometer -> listOfNotNull(
            report.metrics.distance?.let {
                FwEntryTile(
                    IndianNumberFormat.decimal(it.km, 0),
                    "km",
                    stringResource(R.string.summary_distance),
                    FwIcons.Road,
                    tints.distance,
                )
            },
        )
    }
    if (tiles.isNotEmpty()) FwTileRow(tiles)
}

@Composable
private fun mileageTile(
    @StringRes label: Int,
    kmPerUnit: Double,
    report: InsightsReport,
    units: DisplayUnits,
    @DrawableRes icon: Int,
): FwEntryTile {
    val quantity = report.quantityUnit()
    return FwEntryTile(
        efficiencyValue(kmPerUnit, quantity, units),
        efficiencyUnit(quantity, units),
        stringResource(label),
        icon,
        FwTheme.colors.tints.mileage,
    )
}

@Composable
private fun moneyTile(@StringRes label: Int, value: String, unit: String? = null): FwEntryTile =
    FwEntryTile(value, unit, stringResource(label), FwIcons.Cash, FwTheme.colors.tints.money)

/** What the chart plots, newest first, as icon rows: "Each tank" under the mileage chart (owner choice 11 Dec 2026). */
@Composable
private fun Readings(kind: ChartKind, rows: List<ChartRow>, showAll: Boolean, onToggle: () -> Unit) {
    val badges = FwTheme.colors.badges
    val badge = when (kind) {
        ChartKind.Mileage -> FwBadge(FwIcons.Fuel, badges.fuel)
        ChartKind.MonthlySpend, ChartKind.SpendByCategory -> FwBadge(FwIcons.Cash, badges.personal)
        ChartKind.PricePaid -> FwBadge(FwIcons.Sell, badges.personal)
        ChartKind.CostPerKm -> FwBadge(FwIcons.Insights, badges.insight)
        ChartKind.Odometer -> FwBadge(FwIcons.Speed, badges.commute)
    }
    val newest = rows.asReversed()
    Column(verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs)) {
        val title = if (kind == ChartKind.Mileage) R.string.chart_each_tank else R.string.chart_data_table
        FwSectionHeader(stringResource(title))
        FwRowCard((if (showAll) newest else newest.take(SHOWN_FIRST)).map { FwRow(badge, it.label, value = it.value) })
        if (newest.size > SHOWN_FIRST) {
            FwTextButton(stringResource(if (showAll) R.string.chart_show_fewer else R.string.chart_show_all), onToggle)
        }
    }
}

private const val SHOWN_FIRST = 6
