package app.fuelwise.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.fuelwise.core.designsystem.theme.FwTheme

/** Filter / selection chip: `surface-2`, selected = ink (owner choice 11 Dec 2026, so accent stays for actions). */
@Composable
fun FwFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val colors = FwTheme.colors
    FwChipBase(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        container = if (selected) colors.ink else colors.surface2,
        content = if (selected) colors.bg else colors.ink,
        border = null,
        icon = icon,
    )
}

/** In-sheet choice chip (grade, payment, charger), selected = ink like the filter chips (owner choice 11 Dec 2026). */
@Composable
fun FwChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val colors = FwTheme.colors
    FwChipBase(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        container = if (selected) colors.ink else colors.surface2,
        content = if (selected) colors.bg else colors.ink,
        border = null,
        icon = icon,
    )
}

@Composable
private fun FwChipBase(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    border: BorderStroke?,
    @DrawableRes icon: Int? = null,
) {
    // Surface(selected = …) adds selectable semantics and pads the touch target to 48 dp.
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = FwTheme.radius.pill,
        color = container,
        contentColor = content,
        border = border,
    ) {
        Row(
            Modifier.height(FwTheme.size.chipHeight).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs),
        ) {
            icon?.let { Icon(painterResource(it), null, modifier = Modifier.size(FwTheme.size.iconSmall)) }
            Text(label, style = FwTheme.type.label)
        }
    }
}

/** What a [FwStatusPill]'s dot says. */
enum class FwStatus { Positive, Neutral, Warning }

/**
 * Small status pill with a coloured dot (design.md "Tracking status pill"): green = on, grey = paused,
 * amber = needs attention. Tappable; the touch target is padded to 48 dp.
 */
@Composable
fun FwStatusPill(label: String, status: FwStatus, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = FwTheme.colors
    val dot = when (status) {
        FwStatus.Positive -> colors.positive
        FwStatus.Neutral -> colors.ink3
        FwStatus.Warning -> colors.warning
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = FwTheme.radius.pill,
        color = colors.surface2,
        contentColor = colors.ink,
    ) {
        Row(
            Modifier.height(FwTheme.size.chipHeight).padding(horizontal = FwTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(FwTheme.spacing.xs).background(dot, CircleShape))
            Spacer(Modifier.width(FwTheme.spacing.xs))
            Text(label, style = FwTheme.type.label)
        }
    }
}
