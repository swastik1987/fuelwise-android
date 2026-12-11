package app.fuelwise.feature.garage.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwEntryTile
import app.fuelwise.core.designsystem.component.FwRow
import app.fuelwise.core.designsystem.component.FwRowCard
import app.fuelwise.core.designsystem.component.FwSectionHeader
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.model.EnergyType
import app.fuelwise.core.model.Vehicle
import app.fuelwise.core.ui.entry.EntryLabels
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.vehicle.VehicleLabels
import app.fuelwise.feature.garage.R

/** Mileage, tank size and the range they give; a vehicle with two fuels shows its primary one. */
@Composable
internal fun vehicleTiles(vehicle: Vehicle, kmPerUnit: Double?): List<FwEntryTile> {
    val tank = vehicle.primaryTank ?: return emptyList()
    val tints = FwTheme.colors.tints
    val unit = stringResource(VehicleLabels.unit(tank.energyType.canonicalUnit))
    val range = vehicle.custom.rangeKm ?: tank.capacity?.let { cap -> kmPerUnit?.let { cap * it } }
    return listOf(
        FwEntryTile(
            kmPerUnit?.let { IndianNumberFormat.decimal(it, 1) } ?: "—",
            stringResource(R.string.editor_claimed_unit, unit).takeIf { kmPerUnit != null },
            stringResource(R.string.detail_tile_mileage),
            FwIcons.Speed,
            tints.mileage,
        ),
        FwEntryTile(
            tank.capacity?.let { tankSize(it) } ?: "—",
            unit.takeIf { tank.capacity != null },
            stringResource(VehicleLabels.energy(tank.energyType)),
            FwIcons.Fuel,
            tints.fuel,
        ),
        FwEntryTile(
            range?.let { IndianNumberFormat.decimal(it, 0) } ?: "—",
            stringResource(R.string.detail_tile_km).takeIf { range != null },
            stringResource(R.string.detail_tile_range),
            FwIcons.Road,
            tints.distance,
        ),
    )
}

private fun tankSize(value: Double) = IndianNumberFormat.decimal(value, if (value % 1.0 == 0.0) 0 else 1)

@Composable
internal fun energyRows(vehicle: Vehicle): List<FwRow> {
    val unit = vehicle.primaryTank?.let { stringResource(VehicleLabels.unit(it.energyType.canonicalUnit)) }
    val tanks = vehicle.tanks.map { tank ->
        val tankUnit = stringResource(VehicleLabels.unit(tank.energyType.canonicalUnit))
        FwRow(
            FwBadge(
                if (tank.energyType == EnergyType.ELECTRIC) FwIcons.Bolt else FwIcons.Fuel,
                FwTheme.colors.badges.fuel,
            ),
            stringResource(VehicleLabels.energy(tank.energyType)),
            listOfNotNull(
                tank.defaultGrade?.let { stringResource(EntryLabels.grade(it)) },
                stringResource(R.string.detail_primary).takeIf { tank.isPrimary && vehicle.isBiFuel },
            ).joinToString(" · ").ifEmpty { null },
            tank.capacity?.let { "${tankSize(it)} $tankUnit" } ?: stringResource(R.string.detail_not_set),
        )
    }
    return tanks + fact(
        FwIcons.Verified,
        FwTheme.colors.badges.personal,
        R.string.editor_claimed,
        vehicle.claimedKmPerUnit?.let {
            IndianNumberFormat.decimal(it, 1) + " " + stringResource(R.string.editor_claimed_unit, unit.orEmpty())
        },
    )
}

/** Custom parameters (PRD F-01.4, design.md screen 22): overrides for estimates, marked "manual". */
@Composable
internal fun estimateRows(vehicle: Vehicle): List<FwRow> {
    val unit = stringResource(VehicleLabels.unit(vehicle.primaryTank?.energyType?.canonicalUnit ?: return emptyList()))
    val history = stringResource(R.string.detail_from_history)
    val custom = vehicle.custom
    val badges = FwTheme.colors.badges
    return listOf(
        fact(
            FwIcons.Speed,
            badges.insight,
            R.string.editor_custom_consumption,
            custom.kmPerUnit?.let {
                manual(IndianNumberFormat.decimal(it, 1) + " " + stringResource(R.string.editor_claimed_unit, unit))
            } ?: history,
        ),
        fact(
            FwIcons.Cash,
            badges.fuel,
            R.string.editor_custom_price,
            custom.pricePerUnit?.let { manual(IndianNumberFormat.rupees(it) + "/" + unit) } ?: history,
        ),
        fact(
            FwIcons.Road,
            badges.upkeep,
            R.string.editor_custom_range,
            custom.rangeKm?.let { manual(km(it)) } ?: history,
        ),
    )
}

@Composable
internal fun registrationRows(vehicle: Vehicle): List<FwRow> {
    val badges = FwTheme.colors.badges
    return listOf(
        fact(FwIcons.CreditCard, badges.upkeep, R.string.editor_registration, vehicle.registrationNumber),
        fact(
            FwIcons.Eco,
            badges.commute,
            R.string.editor_emission_norm,
            vehicle.emissionNorm?.let { stringResource(normName(it)) },
        ),
    )
}

/** Purchase details (design.md screen 22). */
@Composable
internal fun purchaseRows(vehicle: Vehicle): List<FwRow> {
    val badge = FwTheme.colors.badges.paperwork
    return listOf(
        fact(
            FwIcons.Schedule,
            badge,
            R.string.editor_purchase_date,
            vehicle.purchaseDate?.let { IndianNumberFormat.date(it) },
        ),
        fact(FwIcons.Speed, badge, R.string.editor_purchase_odometer, vehicle.purchaseOdometerKm?.let { km(it) }),
        fact(
            FwIcons.Sell,
            badge,
            R.string.editor_purchase_price,
            vehicle.purchasePrice?.let(IndianNumberFormat::rupeesWhole),
        ),
    )
}

@Composable
internal fun Section(title: String, rows: List<FwRow>) {
    Column(
        Modifier.padding(horizontal = FwTheme.spacing.gutter),
        verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
    ) {
        FwSectionHeader(title)
        FwRowCard(rows)
    }
}

/** The value over what it is, or "Not set". */
@Composable
private fun fact(icon: Int, color: Color, label: Int, value: String?) =
    FwRow(FwBadge(icon, color), value ?: stringResource(R.string.detail_not_set), stringResource(label))

@Composable
private fun manual(value: String) = stringResource(R.string.detail_manual, value)

@Composable
private fun km(value: Double) = stringResource(R.string.garage_km, IndianNumberFormat.decimal(value, 0))
