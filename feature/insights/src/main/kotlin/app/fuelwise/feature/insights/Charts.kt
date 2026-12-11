package app.fuelwise.feature.insights

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwIconBadge
import app.fuelwise.core.designsystem.component.FwProgressBar
import app.fuelwise.core.designsystem.component.FwSparkline
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.insights.InsightsReport
import app.fuelwise.core.domain.insights.MonthSpend
import app.fuelwise.core.domain.units.DisplayUnits
import app.fuelwise.core.model.Category
import app.fuelwise.core.model.Money
import app.fuelwise.core.model.QuantityUnit
import app.fuelwise.core.ui.entry.EntryLabels
import app.fuelwise.core.ui.entry.categoryBadge
import app.fuelwise.core.ui.entry.categoryName
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.format.efficiencyText
import app.fuelwise.core.ui.vehicle.VehicleLabels
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.DashedShape
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

/** The chart list on Insights (design.md screen 14) and the chart detail (screen 15). */
enum class ChartKind(
    @param:StringRes val title: Int,
    @param:StringRes val formula: Int,
    /** Mileage, prices and the odometer belong to one vehicle. */
    val needsOneVehicle: Boolean,
) {
    Mileage(R.string.chart_mileage, R.string.chart_mileage_formula, true),
    MonthlySpend(R.string.chart_monthly_spend, R.string.chart_monthly_spend_formula, false),
    PricePaid(R.string.chart_price_paid, R.string.chart_price_paid_formula, true),
    CostPerKm(R.string.chart_cost_per_km, R.string.chart_cost_per_km_formula, false),
    SpendByCategory(R.string.chart_by_category, R.string.chart_by_category_formula, false),
    Odometer(R.string.chart_odometer, R.string.chart_odometer_formula, true),
}

/** One data-table row: what the chart plots at a point, as text (accessibility + export, design.md 15). */
internal data class ChartRow(val label: String, val value: String)

/** Plotted values for [kind], oldest first. Money is plotted in rupees. */
internal fun InsightsReport.series(kind: ChartKind, units: DisplayUnits): List<Double> = when (kind) {
    ChartKind.Mileage -> mileage.map { shown(it.interval.kmPerUnit, units) ?: 0.0 }
    ChartKind.MonthlySpend -> monthlySpend.map { it.total.paise / PAISE }
    ChartKind.PricePaid -> prices.map { it.unitPrice.paise / PAISE }
    ChartKind.CostPerKm -> costPerKmByMonth.mapNotNull { it.costPerKm?.paise?.div(PAISE) }
    ChartKind.SpendByCategory -> spendByCategory.map { it.amount.paise / PAISE }
    ChartKind.Odometer -> odometer.map { it.odometerKm }
}

@Composable
internal fun InsightsReport.rows(
    kind: ChartKind,
    categories: Map<String, Category>,
    units: DisplayUnits,
    cityPrices: List<Money?> = emptyList(),
): List<ChartRow> {
    val quantity = quantityUnit()
    val unit = energyUnit()
    return when (kind) {
        ChartKind.Mileage -> mileage.map {
            ChartRow(shortDate(it.atUtcMs), efficiencyText(it.interval.kmPerUnit, quantity, units))
        }

        ChartKind.MonthlySpend -> monthlySpend.map {
            ChartRow(monthLabel(it.month.monthValue, it.month.year), IndianNumberFormat.rupeesWhole(it.total))
        }

        ChartKind.PricePaid -> prices.mapIndexed { i, point ->
            val paid = IndianNumberFormat.rupees(point.unitPrice) + "/$unit"
            val city = cityPrices.getOrNull(i)?.let {
                stringResource(R.string.chart_city_price, IndianNumberFormat.rupees(it))
            }
            ChartRow(shortDate(point.atUtcMs), listOfNotNull(paid, city).joinToString(" · "))
        }

        ChartKind.CostPerKm -> costPerKmByMonth.map {
            ChartRow(
                monthLabel(it.month.monthValue, it.month.year),
                it.costPerKm?.let { c -> IndianNumberFormat.rupees(c) + "/km" } ?: "—",
            )
        }

        ChartKind.SpendByCategory -> spendByCategory.map { spend ->
            val name =
                spend.categoryId?.let { categories[it] }?.let { categoryName(it) }
                    ?: stringResource(R.string.chart_fuel)
            ChartRow(name, IndianNumberFormat.rupeesWhole(spend.amount))
        }

        ChartKind.Odometer -> odometer.map {
            ChartRow(shortDate(it.atUtcMs), "${IndianNumberFormat.decimal(it.odometerKm, 0)} km")
        }
    }
}

/** The canonical quantity this report's efficiency is per: L, kg or kWh. */
internal fun InsightsReport.quantityUnit(): QuantityUnit = energyType?.canonicalUnit ?: QuantityUnit.LITRE

/** A km-per-unit figure in the user's efficiency unit (PRD F-18), e.g. L/100 km; null when it can't be shown. */
internal fun InsightsReport.shown(kmPerUnit: Double, units: DisplayUnits): Double? =
    units.efficiency(kmPerUnit, quantityUnit())?.value

@Composable
internal fun InsightsReport.energyUnit(): String =
    energyType?.let { stringResource(VehicleLabels.unit(it.canonicalUnit)) }.orEmpty()

/** Mini preview on the chart list card. */
@Composable
internal fun ChartPreview(
    kind: ChartKind,
    report: InsightsReport,
    units: DisplayUnits,
    modifier: Modifier = Modifier,
) {
    val values = report.series(kind, units)
    when (kind) {
        ChartKind.MonthlySpend, ChartKind.SpendByCategory -> MiniBars(
            if (kind == ChartKind.SpendByCategory) values.take(MINI_BARS) else values.takeLast(MINI_BARS),
            FwTheme.colors.ink,
            modifier,
        )

        else -> FwSparkline(
            values,
            modifier,
            color = if (kind == ChartKind.Mileage) FwTheme.colors.badges.insight else FwTheme.colors.ink,
        )
    }
}

@Composable
private fun MiniBars(values: List<Double>, color: Color, modifier: Modifier) {
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: return
    Row(
        modifier.fillMaxWidth().height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEach { v ->
            Box(
                Modifier.weight(1f).fillMaxHeight((v / max).toFloat().coerceIn(MIN_BAR, 1f))
                    .background(color, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
            )
        }
    }
}

/** Fuel under expenses for the last months, with a legend (owner choice 11 Dec 2026). */
@Composable
internal fun SpendBars(months: List<MonthSpend>, modifier: Modifier = Modifier) {
    val shown = months.takeLast(MINI_BARS)
    val max = shown.maxOfOrNull { it.total.paise }?.takeIf { it > 0 } ?: return
    val fuel = FwTheme.colors.badges.chartFuel
    val expense = FwTheme.colors.badges.chartExpense
    Column(modifier, verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs)) {
            shown.forEach { month ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(
                        Modifier.fillMaxWidth().height(FwTheme.size.chartPreview),
                        verticalArrangement = Arrangement.spacedBy(FwTheme.size.routeStroke, Alignment.Bottom),
                    ) {
                        listOf(month.expenses to expense, month.energy to fuel)
                            .filter { (amount, _) -> amount.paise > 0 }
                            .forEach { (amount, color) ->
                                val share = amount.paise.toFloat() / max
                                Box(
                                    Modifier.fillMaxWidth()
                                        .height((FwTheme.size.chartPreview - FwTheme.size.routeStroke) * share)
                                        .background(color, FwTheme.radius.bar),
                                )
                            }
                    }
                    Text(
                        monthLabel(month.month.monthValue, null),
                        style = FwTheme.type.micro,
                        color = FwTheme.colors.ink2,
                        modifier = Modifier.padding(top = FwTheme.spacing.xxs),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.m)) {
            Legend(fuel, stringResource(R.string.chart_fuel))
            Legend(expense, stringResource(R.string.chart_expenses))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs),
    ) {
        Box(Modifier.size(FwTheme.spacing.xs).background(color, FwTheme.radius.pill))
        Text(label, style = FwTheme.type.caption, color = FwTheme.colors.ink2)
    }
}

/** Full chart on the detail screen. */
@Composable
@Suppress("SpreadOperator") // Vico takes layers as varargs; the array is two items at most.
internal fun ChartView(
    kind: ChartKind,
    report: InsightsReport,
    categories: Map<String, Category>,
    units: DisplayUnits,
    modifier: Modifier = Modifier,
    // The home-city price on each fill's day (PRD F-06 overlay); drawn as a second line where known.
    cityPrices: List<Money?> = emptyList(),
) {
    if (kind == ChartKind.SpendByCategory) {
        CategoryBars(report, categories, units, modifier)
        return
    }
    val labels = when (kind) {
        ChartKind.Mileage -> report.mileage.map { shortDate(it.atUtcMs) }

        ChartKind.PricePaid -> report.prices.map { shortDate(it.atUtcMs) }

        ChartKind.Odometer -> report.odometer.map { shortDate(it.atUtcMs) }

        ChartKind.MonthlySpend -> report.monthlySpend.map { monthLabel(it.month.monthValue, null) }

        ChartKind.CostPerKm -> report.costPerKmByMonth.filter {
            it.costPerKm != null
        }.map { monthLabel(it.month.monthValue, null) }

        ChartKind.SpendByCategory -> emptyList()
    }
    val values = report.series(kind, units)
    if (values.isEmpty()) return
    val producer = remember { CartesianChartModelProducer() }
    LaunchedEffect(report, kind, cityPrices) {
        producer.runTransaction {
            when (kind) {
                ChartKind.Mileage -> {
                    columnModel { series(values) }
                    lineModel { series(report.mileage.map { report.shown(it.rollingKmPerUnit, units) ?: 0.0 }) }
                }

                ChartKind.MonthlySpend -> columnModel {
                    series(report.monthlySpend.map { it.energy.paise / PAISE })
                    series(report.monthlySpend.map { it.expenses.paise / PAISE })
                }

                ChartKind.PricePaid -> lineModel {
                    series(values)
                    val known = cityPrices.mapIndexedNotNull { i, price -> price?.let { i to it.paise / PAISE } }
                    if (known.isNotEmpty()) series(known.map { it.first }, known.map { it.second })
                }

                else -> lineModel { series(values) }
            }
        }
    }
    val colors = FwTheme.colors
    val axisLabel = rememberAxisLabelComponent(style = FwTheme.type.caption.copy(color = colors.ink2))
    val axisLine = rememberAxisLineComponent(fill = Fill(colors.line))
    val guideline = rememberAxisGuidelineComponent(fill = Fill(colors.line))
    val bottomFormatter =
        remember(labels) { CartesianValueFormatter { _, x, _ -> labels.getOrNull(x.toInt()).orEmpty() } }
    val claimed = report.claimedKmPerUnit?.takeIf { kind == ChartKind.Mileage }?.let { report.shown(it, units) }
    // Keep the claimed line inside the plot even when every tank is below it.
    val range = remember(claimed) {
        object : CartesianLayerRangeProvider {
            override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore): Double =
                ceil(maxOf(maxY, (claimed ?: 0.0) * CLAIMED_HEADROOM, 1.0))
        }
    }
    val barShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val columns = rememberColumnCartesianLayer(
        columnProvider = ColumnCartesianLayer.ColumnProvider.series(
            rememberLineComponent(
                Fill(if (kind == ChartKind.Mileage) colors.badges.insight else colors.badges.chartFuel),
                10.dp,
                barShape,
            ),
            rememberLineComponent(Fill(colors.badges.chartExpense), 10.dp, barShape),
        ),
        mergeMode = { ColumnCartesianLayer.MergeMode.Stacked },
        rangeProvider = range,
    )
    val line = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = remember(colors.ink) { LineCartesianLayer.LineFill.single(Fill(colors.ink)) },
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp),
            ),
            // Second series: the city-price overlay on "Price paid".
            LineCartesianLayer.rememberLine(
                fill = remember(colors.ink3) { LineCartesianLayer.LineFill.single(Fill(colors.ink3)) },
                stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 1.dp),
            ),
        ),
        rangeProvider = range,
    )
    val claimedLabel = claimed?.let { stringResource(R.string.chart_claimed, IndianNumberFormat.decimal(it, 1)) }
    val claimedText = rememberTextComponent(style = FwTheme.type.caption.copy(color = colors.ink2))
    val claimedLine = rememberLineComponent(Fill(colors.ink2), 1.dp, DashedShape())
    val decorations = remember(claimed, claimedLabel, claimedText, claimedLine) {
        if (claimed == null || claimedLabel == null) {
            emptyList()
        } else {
            listOf(
                HorizontalLine(y = {
                    claimed
                }, line = claimedLine, labelComponent = claimedText, label = { claimedLabel }),
            )
        }
    }
    val layers = when (kind) {
        ChartKind.Mileage -> arrayOf(columns, line)
        ChartKind.MonthlySpend -> arrayOf(columns)
        else -> arrayOf(line)
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            *layers,
            startAxis = VerticalAxis.rememberStart(
                line = axisLine,
                label = axisLabel,
                guideline = guideline,
                tick = null,
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                line = axisLine,
                label = axisLabel,
                guideline = null,
                tick = null,
                valueFormatter = bottomFormatter,
            ),
            decorations = decorations,
        ),
        modelProducer = producer,
        modifier = modifier.fillMaxWidth().height(240.dp),
        scrollState = rememberVicoScrollState(scrollEnabled = values.size > SCROLL_AFTER),
        initialAnimationSpec = null,
    )
}

/** Horizontal bars in each category's colour, largest first (PRD F-06.3: no pie charts). */
@Composable
private fun CategoryBars(
    report: InsightsReport,
    categories: Map<String, Category>,
    units: DisplayUnits,
    modifier: Modifier,
) {
    val rows = report.rows(ChartKind.SpendByCategory, categories, units)
    val values = report.series(ChartKind.SpendByCategory, units)
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.m)) {
        report.spendByCategory.forEachIndexed { i, spend ->
            val category = spend.categoryId?.let { categories[it] }
            val color = if (spend.categoryId == null) FwTheme.colors.badges.fuel else categoryBadge(category)
            val icon = if (spend.categoryId == null) FwIcons.Fuel else EntryLabels.categoryIcon(category)
            Row(
                horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FwIconBadge(FwBadge(icon, color))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs)) {
                    Row(Modifier.semantics(mergeDescendants = true) {}) {
                        Text(
                            rows[i].label,
                            style = FwTheme.type.bodyS,
                            color = FwTheme.colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(rows[i].value, style = FwTheme.type.label, color = FwTheme.colors.ink)
                    }
                    FwProgressBar((values[i] / max).toFloat().coerceAtLeast(MIN_BAR), color)
                }
            }
        }
    }
}

private fun shortDate(utcMs: Long): String = DateTimeFormatter.ofPattern(
    "d MMM",
    Locale.ENGLISH,
).format(Instant.ofEpochMilli(utcMs).atZone(ZoneId.systemDefault()))

private fun monthLabel(month: Int, year: Int?): String {
    val name = java.time.Month.of(month).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    return if (year == null) name else "$name $year"
}

private const val PAISE = 100.0
private const val MINI_BARS = 6
private const val MIN_BAR = 0.04f
private const val SCROLL_AFTER = 12
private const val CLAIMED_HEADROOM = 1.08
