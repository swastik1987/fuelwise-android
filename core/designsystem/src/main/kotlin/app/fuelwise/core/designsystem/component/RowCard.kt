package app.fuelwise.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwBadges
import app.fuelwise.core.designsystem.theme.FwTheme

/** One line of a [FwRowCard]: a colour icon, the fact, and a small line saying what it is. */
data class FwRow(
    val badge: FwBadge,
    val title: String,
    val caption: String? = null,
    val value: String? = null,
    val onClick: (() -> Unit)? = null,
    /** In place of [value] and the chevron: a switch or a status label. */
    val trailing: (@Composable () -> Unit)? = null,
    /** A switch at the end; the whole row toggles it. */
    val checked: Boolean? = null,
    val onCheckedChange: ((Boolean) -> Unit)? = null,
    /** Null is ink: red for a destructive row. */
    val titleColor: Color? = null,
)

/** An icon on one of the badge colours: `fwBadge(FwIcons.Cash) { personal }`. */
@Composable
@ReadOnlyComposable
fun fwBadge(@DrawableRes icon: Int, color: FwBadges.() -> Color): FwBadge = FwBadge(icon, FwTheme.colors.badges.color())

/** Facts or links as icon rows in one card (owner choice 11 Dec 2026). Draws nothing without rows. */
@Composable
fun FwRowCard(rows: List<FwRow>, modifier: Modifier = Modifier) {
    if (rows.isEmpty()) return
    FwCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = FwTheme.spacing.s)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = FwTheme.colors.line)
            FwIconRow(row)
        }
    }
}

@Composable
fun FwIconRow(row: FwRow, modifier: Modifier = Modifier) {
    val toggle = row.onCheckedChange
    val click = if (row.checked != null && toggle != null) {
        Modifier.toggleable(row.checked, role = Role.Switch, onValueChange = toggle)
    } else {
        row.onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(click)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = FwTheme.size.buttonHeight)
            .padding(vertical = FwTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.s),
    ) {
        FwIconBadge(row.badge)
        Column(Modifier.weight(1f)) {
            Text(row.title, style = FwTheme.type.label, color = row.titleColor ?: FwTheme.colors.ink)
            row.caption?.let { Text(it, style = FwTheme.type.caption, color = FwTheme.colors.ink2) }
        }
        row.value?.let { Text(it, style = FwTheme.type.label, color = FwTheme.colors.ink) }
        when {
            row.trailing != null -> row.trailing.invoke()

            // The row owns the toggle semantics; the switch is decoration.
            row.checked != null -> FwSwitch(row.checked, onCheckedChange = null)

            row.onClick != null -> Icon(painterResource(FwIcons.ChevronRight), null, tint = FwTheme.colors.ink3)
        }
    }
}
