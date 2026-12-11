package app.fuelwise.feature.garage.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fuelwise.core.designsystem.component.FwTextField
import app.fuelwise.core.designsystem.component.FwTileRow
import app.fuelwise.core.designsystem.component.FwTopBar
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.model.EmissionNorm
import app.fuelwise.core.model.Vehicle
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.core.ui.vehicle.VehicleLabels
import app.fuelwise.feature.garage.R

@Composable
internal fun VehicleDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    viewModel: VehicleDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        VehicleDetailUiState.Loading -> Box(Modifier.fillMaxSize().background(FwTheme.colors.bg))

        VehicleDetailUiState.Gone -> LaunchedEffect(Unit) { onBack() }

        is VehicleDetailUiState.Ready -> VehicleDetailContent(
            vehicle = s.vehicle,
            onBack = onBack,
            onEdit = { onEdit(s.vehicle.id) },
            onArchive = viewModel::setArchived,
            onDelete = { onDelete(s.vehicle.id) },
            confirmationMatches = { typed -> viewModel.confirmationMatches(typed, s.vehicle) },
            photo = s.photo,
            odometerKm = s.odometerKm,
            kmPerUnit = s.kmPerUnit,
        )
    }
}

/** Vehicle detail (design.md screen 22). */
@Composable
internal fun VehicleDetailContent(
    vehicle: Vehicle,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    confirmationMatches: (String) -> Boolean,
    photo: ImageBitmap? = null,
    odometerKm: Double = vehicle.startOdometerKm,
    kmPerUnit: Double? = vehicle.custom.kmPerUnit,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        FwTopBar(
            title = vehicle.name,
            onBack = onBack,
            backContentDescription = stringResource(R.string.editor_back),
            actions = {
                IconButton(onClick = onEdit) {
                    Icon(painterResource(FwIcons.Edit), stringResource(R.string.detail_edit), tint = FwTheme.colors.ink)
                }
            },
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = FwTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xl),
        ) {
            Header(vehicle, odometerKm, kmPerUnit, photo)
            Section(stringResource(R.string.detail_energy), energyRows(vehicle))
            Section(stringResource(R.string.detail_custom), estimateRows(vehicle))
            Section(stringResource(R.string.detail_registration), registrationRows(vehicle))
            Section(stringResource(R.string.editor_purchase_section), purchaseRows(vehicle))
            Column(Modifier.padding(horizontal = FwTheme.spacing.gutter)) {
                ActionRow(
                    icon = if (vehicle.isArchived) FwIcons.Unarchive else FwIcons.Archive,
                    title = stringResource(
                        if (vehicle.isArchived) R.string.detail_unarchive else R.string.detail_archive,
                    ),
                    subtitle = stringResource(R.string.detail_archive_hint),
                    tint = FwTheme.colors.ink,
                    onClick = { onArchive(!vehicle.isArchived) },
                )
                ActionRow(
                    icon = FwIcons.Delete,
                    title = stringResource(R.string.detail_delete),
                    subtitle = null,
                    tint = FwTheme.colors.negative,
                    onClick = { confirmingDelete = true },
                )
            }
        }
    }
    if (confirmingDelete) {
        DeleteDialog(
            vehicleName = vehicle.name,
            matches = confirmationMatches,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }
}

@Composable
private fun Header(vehicle: Vehicle, odometerKm: Double, kmPerUnit: Double?, photo: ImageBitmap?) {
    val card = Modifier.padding(horizontal = FwTheme.spacing.gutter).fillMaxWidth().clip(FwTheme.radius.card)
    if (photo == null) {
        // No photo: the type glyph on an ink block.
        Column(card.background(headerBlock()).padding(FwTheme.spacing.l)) {
            Icon(
                painterResource(VehicleLabels.typeIcon(vehicle.type)),
                null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
            HeaderText(vehicle, odometerKm, Modifier.padding(top = 12.dp))
            FwTileRow(vehicleTiles(vehicle, kmPerUnit), Modifier.padding(top = FwTheme.spacing.s))
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs)) {
        // The photo with the name over a scrim (design.md screen 22).
        Box(card.height(PHOTO_HEIGHT)) {
            Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            HeaderText(
                vehicle,
                odometerKm,
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(headerBlock().copy(alpha = 0f), headerBlock())))
                    .padding(
                        start = FwTheme.spacing.l,
                        end = FwTheme.spacing.l,
                        top = 40.dp,
                        bottom = FwTheme.spacing.l,
                    ),
            )
        }
        FwTileRow(vehicleTiles(vehicle, kmPerUnit), Modifier.padding(horizontal = FwTheme.spacing.gutter))
    }
}

@Composable
private fun HeaderText(vehicle: Vehicle, odometerKm: Double, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(vehicle.name, style = FwTheme.type.h1, color = Color.White)
        modelLine(vehicle)?.let { Text(it, style = FwTheme.type.bodyS, color = Color.White) }
        Text(
            listOfNotNull(
                vehicle.registrationNumber,
                stringResource(R.string.garage_km, IndianNumberFormat.decimal(odometerKm, 0)),
            ).joinToString(" · "),
            style = FwTheme.type.monoS,
            color = Color.White.copy(alpha = 0.75f),
        )
    }
}

/** A dark block in both themes, so the white name on it, or over a photo, always reads. */
@Composable
private fun headerBlock(): Color = FwTheme.colors.run { if (isDark) surface2 else ink }

private val PHOTO_HEIGHT = 220.dp

@Composable
private fun ActionRow(icon: Int, title: String, subtitle: String?, tint: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = FwTheme.colors.bg) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = tint)
            Column {
                Text(title, style = FwTheme.type.body.copy(fontWeight = FontWeight.Medium), color = tint)
                subtitle?.let { Text(it, style = FwTheme.type.caption, color = FwTheme.colors.ink2) }
            }
        }
    }
}

@Composable
private fun DeleteDialog(
    vehicleName: String,
    matches: (String) -> Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FwTheme.colors.surface,
        title = { Text(stringResource(R.string.detail_delete_title, vehicleName), style = FwTheme.type.h3) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.m)) {
                Text(
                    stringResource(R.string.detail_delete_body, vehicleName),
                    style = FwTheme.type.bodyS,
                    color = FwTheme.colors.ink2,
                )
                FwTextField(value = typed, onValueChange = {
                    typed = it
                }, label = stringResource(R.string.detail_delete_field))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = matches(typed)) {
                Text(
                    stringResource(R.string.detail_delete_confirm),
                    color = if (matches(typed)) FwTheme.colors.negative else FwTheme.colors.ink3,
                    style = FwTheme.type.label,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.detail_cancel), color = FwTheme.colors.ink, style = FwTheme.type.label)
            }
        },
    )
}

/** "Tata Safari XZ+ · 2023 · Hybrid", from what was filled in (PRD F-01.1, F-01.2). */
@Composable
private fun modelLine(vehicle: Vehicle): String? = listOfNotNull(
    listOfNotNull(vehicle.make, vehicle.model, vehicle.variant).joinToString(" ").ifEmpty { null },
    vehicle.year?.toString(),
    if (vehicle.isHybrid) stringResource(R.string.editor_hybrid) else null,
).joinToString(" · ").ifEmpty { null }

internal fun normName(norm: EmissionNorm): Int = when (norm) {
    EmissionNorm.BS3 -> R.string.norm_bs3
    EmissionNorm.BS4 -> R.string.norm_bs4
    EmissionNorm.BS6 -> R.string.norm_bs6
}
