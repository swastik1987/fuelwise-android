package app.fuelwise.feature.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.fuelwise.core.designsystem.component.FwRow
import app.fuelwise.core.designsystem.component.FwRowCard
import app.fuelwise.core.designsystem.component.fwBadge
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.model.BackupSettings

/** When backups run and whether they are encrypted, as icon rows. */
@Composable
internal fun BackupSwitches(s: BackupSettings, actions: BackupActions, onEncrypt: (Boolean) -> Unit) {
    val automatic = listOf(
        FwRow(
            fwBadge(FwIcons.CloudDone) { commute },
            stringResource(R.string.backup_wifi_only),
            checked = s.wifiOnly,
            onCheckedChange = actions.onWifiOnly,
        ),
        FwRow(
            fwBadge(FwIcons.Bolt) { battery },
            stringResource(R.string.backup_charging),
            checked = s.chargingOnly,
            onCheckedChange = actions.onCharging,
        ),
    )
    val encrypt = FwRow(
        fwBadge(FwIcons.Lock) { upkeep },
        stringResource(R.string.backup_encrypt),
        stringResource(R.string.backup_encrypt_body),
        checked = s.encrypted,
        onCheckedChange = onEncrypt,
    )
    FwRowCard(if (s.isSignedIn) automatic + encrypt else listOf(encrypt))
}
