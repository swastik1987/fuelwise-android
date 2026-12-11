package app.fuelwise.feature.garage.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.fuelwise.core.designsystem.component.FwBadge
import app.fuelwise.core.designsystem.component.FwCard
import app.fuelwise.core.designsystem.component.FwIconBadge
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.ui.format.IndianNumberFormat
import app.fuelwise.feature.garage.R

private class GarageLink(
    val badge: FwBadge,
    val title: Int,
    val caption: String,
    val onClick: () -> Unit,
    val urgent: Boolean = false,
)

/**
 * Where Garage leads, two tiles a row (owner choice 11 Dec 2026; design.md screen 21): reminders due, documents
 * expiring, FASTag balance, prices, backup, import, export and Settings.
 */
@Composable
internal fun LinkGrid(state: GarageUiState.Ready, links: GarageLinks) {
    Column(
        Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
    ) {
        (statusLinks(state, links) + toolLinks(links)).chunked(2).forEach { pair ->
            Row(
                Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
            ) {
                pair.forEach { LinkTile(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun LinkTile(link: GarageLink, modifier: Modifier) {
    FwCard(modifier, onClick = link.onClick, contentPadding = PaddingValues(FwTheme.spacing.s)) {
        FwIconBadge(link.badge)
        Text(
            stringResource(link.title),
            style = FwTheme.type.label,
            color = FwTheme.colors.ink,
            modifier = Modifier.padding(top = FwTheme.spacing.xs),
        )
        Text(
            link.caption,
            style = FwTheme.type.caption,
            color = if (link.urgent) FwTheme.colors.negative else FwTheme.colors.ink2,
        )
    }
}

@Composable
private fun statusLinks(state: GarageUiState.Ready, links: GarageLinks): List<GarageLink> {
    val badges = FwTheme.colors.badges
    val due = state.remindersDue
    val expiring = state.documentsExpiring
    val reminders = if (due > 0) {
        pluralStringResource(R.plurals.garage_reminders_due, due, due)
    } else {
        stringResource(R.string.garage_reminders_none)
    }
    val documents = if (expiring > 0) {
        pluralStringResource(R.plurals.garage_documents_expiring, expiring, expiring)
    } else {
        stringResource(R.string.garage_documents_hint)
    }
    val fastag = state.fastagEstimate?.let {
        stringResource(R.string.garage_fastag_est, IndianNumberFormat.rupeesWhole(it))
    } ?: stringResource(R.string.garage_fastag_hint)
    val backup = when (state.backup) {
        BackupHealth.Ok -> R.string.garage_backup_ok
        BackupHealth.Error -> R.string.garage_backup_error
        BackupHealth.Off -> R.string.garage_backup_off
    }
    return listOf(
        GarageLink(
            FwBadge(FwIcons.Notifications, badges.personal),
            R.string.garage_reminders,
            reminders,
            links.onReminders,
            urgent = due > 0,
        ),
        GarageLink(
            FwBadge(FwIcons.Document, badges.upkeep),
            R.string.garage_documents,
            documents,
            links.onDocuments,
            urgent = expiring > 0,
        ),
        GarageLink(FwBadge(FwIcons.Toll, badges.commute), R.string.garage_fastag, fastag, links.onFastag),
        GarageLink(
            FwBadge(FwIcons.Fuel, badges.fuel),
            R.string.garage_prices,
            stringResource(R.string.garage_prices_hint),
            links.onPrices,
        ),
        GarageLink(
            FwBadge(FwIcons.CloudDone, badges.insight),
            R.string.garage_backup,
            stringResource(backup),
            links.onBackup,
            urgent = state.backup == BackupHealth.Error,
        ),
    )
}

@Composable
private fun toolLinks(links: GarageLinks): List<GarageLink> {
    val badges = FwTheme.colors.badges
    return listOf(
        GarageLink(
            FwBadge(FwIcons.UploadFile, badges.paperwork),
            R.string.garage_import,
            stringResource(R.string.garage_import_hint),
            links.onImport,
        ),
        GarageLink(
            FwBadge(FwIcons.Download, badges.battery),
            R.string.garage_export,
            stringResource(R.string.garage_export_hint),
            links.onExport,
        ),
        GarageLink(
            FwBadge(FwIcons.Settings, badges.other),
            R.string.garage_settings,
            stringResource(R.string.garage_settings_hint),
            links.onSettings,
        ),
    )
}
