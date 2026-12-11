package app.fuelwise.feature.prices

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fuelwise.core.designsystem.component.Delta
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwCard
import app.fuelwise.core.designsystem.component.FwDeltaChip
import app.fuelwise.core.designsystem.component.FwEmptyState
import app.fuelwise.core.designsystem.component.FwHeroCard
import app.fuelwise.core.designsystem.component.FwOverline
import app.fuelwise.core.designsystem.component.FwRow
import app.fuelwise.core.designsystem.component.FwRowCard
import app.fuelwise.core.designsystem.component.FwSecondaryButton
import app.fuelwise.core.designsystem.component.FwSectionHeader
import app.fuelwise.core.designsystem.component.FwSparkline
import app.fuelwise.core.designsystem.component.FwSwitchRow
import app.fuelwise.core.designsystem.component.FwTextButton
import app.fuelwise.core.designsystem.component.FwTopBar
import app.fuelwise.core.designsystem.component.fwBadge
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.prices.FuelPriceRow
import app.fuelwise.core.model.EnergyType
import app.fuelwise.core.model.Money
import app.fuelwise.core.model.PriceFuel
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.price.PriceLabels
import java.time.LocalDate
import kotlin.math.abs

internal data class PricesActions(
    val onBack: () -> Unit = {},
    val onSetHome: (String) -> Unit = {},
    val onPin: (String) -> Unit = {},
    val onUnpin: (String) -> Unit = {},
    /** City, fuel, date and typed amount; returns false when the amount wasn't a price. */
    val onSavePrice: (String, PriceFuel, LocalDate, String) -> Boolean = { _, _, _, _ -> true },
    val onDeletePrice: (String) -> Unit = {},
    val onAlerts: (Boolean) -> Unit = {},
    val onFindPump: () -> Unit = {},
)

@Composable
internal fun PricesScreen(onBack: () -> Unit, pickCity: Boolean, viewModel: PricesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is PricesEvent.OpenMaps -> try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, event.url.toUri()))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.prices_no_maps, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    PricesContent(
        state = state,
        actions = PricesActions(
            onBack = onBack,
            onSetHome = viewModel::setHome,
            onPin = viewModel::pin,
            onUnpin = viewModel::unpin,
            onSavePrice = viewModel::savePrice,
            onDeletePrice = viewModel::deletePrice,
            onAlerts = viewModel::setAlerts,
            onFindPump = viewModel::findPump,
        ),
        pickCityOnStart = pickCity,
    )
}

/** What a sheet is open for. */
private sealed interface PricesSheet {
    data object PickHome : PricesSheet

    data object PickPinned : PricesSheet

    data class Edit(val cityId: String, val cityName: String, val fuel: PriceFuel) : PricesSheet
}

/** Fuel prices (design.md screen 25): city, a row per fuel, find a pump, compare cities, alerts. */
@Composable
internal fun PricesContent(state: PricesUiState, actions: PricesActions, pickCityOnStart: Boolean = false) {
    var sheetKey by rememberSaveable { mutableStateOf(if (pickCityOnStart) SHEET_HOME else "") }
    val sheet: PricesSheet? = sheetFor(sheetKey, state)
    Column(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        FwTopBar(
            title = stringResource(R.string.prices_title),
            onBack = actions.onBack,
            backContentDescription = stringResource(R.string.prices_back),
        )
        if (state.loading) return@Column
        val home = state.home
        if (home == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FwEmptyState(
                    icon = FwIcons.Fuel,
                    headline = stringResource(R.string.prices_no_city_title),
                    body = stringResource(R.string.prices_no_city_body),
                    actionLabel = stringResource(R.string.prices_no_city_action),
                    onAction = { sheetKey = SHEET_HOME },
                )
            }
        } else {
            Column(
                Modifier.verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.s),
                verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xl),
            ) {
                HomeCity(home, state, onChange = { sheetKey = SHEET_HOME }) { fuel ->
                    sheetKey = editKey(home.city.id, fuel)
                }
                FindPump(state.energy, actions.onFindPump)
                Compare(state, actions, onAdd = { sheetKey = SHEET_PINNED }) { cityId, fuel ->
                    sheetKey = editKey(cityId, fuel)
                }
                FwRowCard(
                    listOf(
                        FwRow(
                            fwBadge(FwIcons.Notifications) { insight },
                            stringResource(R.string.prices_alerts_title),
                            stringResource(
                                if (state.feedEnabled) R.string.prices_alerts_body else R.string.prices_alerts_no_feed,
                            ),
                            checked = state.alerts,
                            onCheckedChange = actions.onAlerts,
                        ),
                    ),
                )
            }
        }
    }
    when (sheet) {
        null -> Unit

        PricesSheet.PickHome -> CityPickerSheet(
            catalog = state.catalog,
            exclude = emptySet(),
            onPick = {
                actions.onSetHome(it)
                sheetKey = ""
            },
            onDismiss = { sheetKey = "" },
        )

        PricesSheet.PickPinned -> CityPickerSheet(
            catalog = state.catalog,
            exclude = (listOfNotNull(state.home?.city?.id) + state.pinned.map { it.city.id }).toSet(),
            onPick = {
                actions.onPin(it)
                sheetKey = ""
            },
            onDismiss = { sheetKey = "" },
        )

        is PricesSheet.Edit -> {
            val row = (listOfNotNull(state.home) + state.pinned).firstOrNull { it.city.id == sheet.cityId }
                ?.summary?.row(sheet.fuel)
            PriceEntrySheet(
                cityName = sheet.cityName,
                fuel = sheet.fuel,
                today = state.today,
                existing = row?.latest?.takeIf { it.date == state.today },
                onSave = { date, text ->
                    if (actions.onSavePrice(sheet.cityId, sheet.fuel, date, text)) sheetKey = ""
                },
                onDelete = { id ->
                    actions.onDeletePrice(id)
                    sheetKey = ""
                },
                onDismiss = { sheetKey = "" },
            )
        }
    }
}

@Composable
private fun HomeCity(home: CityPrices, state: PricesUiState, onChange: () -> Unit, onEdit: (PriceFuel) -> Unit) {
    val rows = home.summary.rows
    // The vehicle's own fuel leads; failing that, the first fuel with a price.
    val lead = rows.filter { it.latest != null }.let { priced ->
        priced.firstOrNull { it.fuel.matches(state.energy) } ?: priced.firstOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.s)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = FwTheme.size.minTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(home.city.name, style = FwTheme.type.h2, color = FwTheme.colors.ink)
                Text(
                    stringResource(R.string.prices_home_city) + " · " + home.city.state,
                    style = FwTheme.type.caption,
                    color = FwTheme.colors.ink2,
                )
            }
            val changeCd = stringResource(R.string.prices_change_city_cd, home.city.name)
            FwTextButton(
                stringResource(R.string.prices_change_city),
                onChange,
                Modifier.semantics { contentDescription = changeCd },
            )
        }
        lead?.let { PriceHero(it, state.today) { onEdit(it.fuel) } }
        rows.filter { it != lead }.forEach { row -> FuelCard(row, state.today) { onEdit(row.fuel) } }
        home.summary.updatedOn?.let { day ->
            Text(
                stringResource(
                    if (state.fromFeed(home)) R.string.prices_source_feed else R.string.prices_source_manual,
                    IndianNumberFormat.date(day),
                ),
                style = FwTheme.type.caption,
                color = FwTheme.colors.ink2,
            )
        }
    }
}

/** The main fuel's price on the saffron card, with its change and 30-day line (owner choice 11 Dec 2026). */
@Composable
private fun PriceHero(row: FuelPriceRow, today: LocalDate, onClick: () -> Unit) {
    val latest = row.latest ?: return
    val hero = FwTheme.colors.hero
    FwHeroCard(
        title = stringResource(PriceLabels.fuel(row.fuel)),
        value = IndianNumberFormat.rupees(latest.price),
        unit = "/" + stringResource(PriceLabels.unit(row.fuel)),
        tiles = emptyList(),
        hero = hero,
        footnote = changeText(row, today),
        extra = {
            if (row.sparkline.distinct().size > 1) {
                FwSparkline(
                    row.sparkline.map { it.paise.toDouble() },
                    Modifier.fillMaxWidth().padding(top = FwTheme.spacing.xs).clearAndSetSemantics {},
                    color = hero.content,
                )
            }
        },
        onClick = onClick,
    )
}

/** One fuel as its own card: price, and the change since the last revision (design.md screen 25). */
@Composable
private fun FuelCard(row: FuelPriceRow, today: LocalDate, onClick: () -> Unit) {
    val unit = stringResource(PriceLabels.unit(row.fuel))
    val latest = row.latest
    FwRowCard(
        listOf(
            FwRow(
                fuelBadge(row.fuel),
                stringResource(PriceLabels.fuel(row.fuel)),
                if (latest == null) stringResource(R.string.prices_no_price) else changeText(row, today),
                latest?.let { stringResource(R.string.prices_per_unit, IndianNumberFormat.rupees(it.price), unit) },
                onClick = onClick,
                trailing = {
                    if (latest == null) {
                        Icon(painterResource(FwIcons.Add), null, tint = FwTheme.colors.ink2)
                    } else if (row.sparkline.distinct().size > 1) {
                        FwSparkline(
                            row.sparkline.map { it.paise.toDouble() },
                            Modifier.width(FwTheme.spacing.huge).clearAndSetSemantics {},
                            color = FwTheme.colors.ink2,
                        )
                    }
                },
            ),
        ),
    )
}

/** Petrol and diesel get their own colours, so the cards tell apart at a glance. */
@Composable
private fun fuelBadge(fuel: PriceFuel): FwBadge {
    val badges = FwTheme.colors.badges
    val color = when (fuel) {
        PriceFuel.Petrol -> badges.fuel
        PriceFuel.Diesel -> badges.upkeep
        PriceFuel.Cng -> badges.commute
        PriceFuel.PremiumPetrol -> badges.personal
    }
    return FwBadge(FwIcons.Fuel, color)
}

private fun PriceFuel.matches(energy: EnergyType?): Boolean = when (this) {
    PriceFuel.Petrol -> energy == EnergyType.PETROL
    PriceFuel.Diesel -> energy == EnergyType.DIESEL
    PriceFuel.Cng -> energy == EnergyType.CNG
    PriceFuel.PremiumPetrol -> false
}

/** "↑ ₹0.42 since 1 Oct", no change, or the day of the only price. The arrow carries the meaning, not a colour. */
@Composable
private fun changeText(row: FuelPriceRow, today: LocalDate): String? {
    val latest = row.latest ?: return null
    val previous = row.previous
    val change = row.change
    if (previous == null || change == null) return IndianNumberFormat.date(latest.date).takeIf { latest.date != today }
    val since = IndianNumberFormat.date(previous.date)
    if (change.paise == 0L) return stringResource(R.string.prices_no_change_since, since)
    val arrow = if (change.paise > 0) "↑" else "↓"
    return arrow + " " +
        stringResource(R.string.prices_change_since, IndianNumberFormat.rupees(Money(abs(change.paise))), since)
}

@Composable
private fun FindPump(energy: EnergyType?, onClick: () -> Unit) {
    FwRowCard(
        listOf(
            FwRow(
                FwBadge(
                    if (energy == EnergyType.ELECTRIC) FwIcons.Charge else FwIcons.Map,
                    FwTheme.colors.badges.commute,
                ),
                stringResource(
                    when (energy) {
                        EnergyType.CNG -> R.string.prices_find_cng
                        EnergyType.ELECTRIC -> R.string.prices_find_charger
                        else -> R.string.prices_find_pump
                    },
                ),
                stringResource(R.string.prices_find_note),
                onClick = onClick,
            ),
        ),
    )
}

@Composable
private fun Compare(
    state: PricesUiState,
    actions: PricesActions,
    onAdd: () -> Unit,
    onEdit: (String, PriceFuel) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FwSectionHeader(
            stringResource(R.string.prices_compare),
            actionLabel = if (state.canPin) stringResource(R.string.prices_compare_add) else null,
            onAction = if (state.canPin) onAdd else null,
        )
        if (state.pinned.isEmpty()) {
            Text(stringResource(R.string.prices_compare_body), style = FwTheme.type.bodyS, color = FwTheme.colors.ink2)
        }
        state.pinned.forEach { pinned ->
            FwCard(contentPadding = PaddingValues(start = 18.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pinned.city.name, style = FwTheme.type.label, color = FwTheme.colors.ink)
                        Text(pinned.city.state, style = FwTheme.type.caption, color = FwTheme.colors.ink2)
                    }
                    IconButton(onClick = { actions.onUnpin(pinned.city.id) }) {
                        Icon(
                            painterResource(FwIcons.Close),
                            stringResource(R.string.prices_unpin_cd, pinned.city.name),
                            tint = FwTheme.colors.ink2,
                        )
                    }
                }
                pinned.summary.rows.forEach { row -> CompactRow(row) { onEdit(pinned.city.id, row.fuel) } }
            }
        }
    }
}

@Composable
private fun CompactRow(row: FuelPriceRow, onClick: () -> Unit) {
    val name = stringResource(PriceLabels.fuel(row.fuel))
    val unit = stringResource(PriceLabels.unit(row.fuel))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick).padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = FwTheme.type.body, color = FwTheme.colors.ink2, modifier = Modifier.weight(1f))
        Text(
            row.latest?.let { stringResource(R.string.prices_per_unit, IndianNumberFormat.rupees(it.price), unit) }
                ?: stringResource(R.string.prices_add),
            style = FwTheme.type.label,
            color = if (row.latest == null) FwTheme.colors.ink2 else FwTheme.colors.ink,
        )
    }
}

private fun sheetFor(key: String, state: PricesUiState): PricesSheet? = when {
    key == SHEET_HOME -> PricesSheet.PickHome

    key == SHEET_PINNED -> PricesSheet.PickPinned

    key.startsWith(SHEET_EDIT) -> {
        val (cityId, fuel) = key.removePrefix(SHEET_EDIT).split(':').let { it[0] to PriceFuel.valueOf(it[1]) }
        val city = (listOfNotNull(state.home) + state.pinned).firstOrNull { it.city.id == cityId }?.city
        city?.let { PricesSheet.Edit(cityId, it.name, fuel) }
    }

    else -> null
}

private fun editKey(cityId: String, fuel: PriceFuel) = "$SHEET_EDIT$cityId:${fuel.name}"

// Sheets are keyed by strings so the open sheet survives rotation (rememberSaveable).
private const val SHEET_HOME = "home"
private const val SHEET_PINNED = "pinned"
private const val SHEET_EDIT = "edit:"
