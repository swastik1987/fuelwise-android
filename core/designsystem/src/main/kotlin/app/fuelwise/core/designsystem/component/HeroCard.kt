package app.fuelwise.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwHero
import app.fuelwise.core.designsystem.theme.FwTheme

/**
 * The one strong block of colour on Home and Insights (owner choice 11 Dec 2026): a big figure, how it changed, and
 * the Logbook card's three tiles. [footnote] is an optional line under the tiles.
 */
@Composable
fun FwHeroCard(
    title: String,
    value: String,
    unit: String?,
    tiles: List<FwEntryTile>,
    hero: FwHero,
    modifier: Modifier = Modifier,
    infoContentDescription: String? = null,
    onInfo: (() -> Unit)? = null,
    /** Right of the title when there's no info button: "Full tank". */
    trailing: String? = null,
    delta: Delta? = null,
    footnote: String? = null,
    /** Drawn between the figure and the tiles. */
    extra: (@Composable ColumnScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth(),
        shape = FwTheme.radius.card,
        color = hero.container,
        contentColor = hero.content,
    ) {
        Column(
            Modifier.padding(
                start = FwTheme.spacing.m,
                end = FwTheme.spacing.m,
                top = FwTheme.spacing.xxs,
                bottom = FwTheme.spacing.m,
            ),
        ) {
            Row(
                Modifier.heightIn(min = FwTheme.spacing.xxxl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = FwTheme.type.label, color = hero.muted, modifier = Modifier.weight(1f))
                trailing?.let { Text(it, style = FwTheme.type.label, color = hero.muted) }
                if (onInfo != null) {
                    IconButton(onClick = onInfo, modifier = Modifier.size(FwTheme.size.minTouchTarget)) {
                        Icon(
                            painterResource(FwIcons.Info),
                            contentDescription = infoContentDescription,
                            tint = hero.muted,
                            modifier = Modifier.size(FwTheme.spacing.l),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs)) {
                Text(value, style = FwTheme.type.display, color = hero.content, modifier = Modifier.alignByBaseline())
                unit?.let {
                    Text(it, style = FwTheme.type.h3, color = hero.muted, modifier = Modifier.alignByBaseline())
                }
            }
            delta?.let {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs),
                ) {
                    val icon = when (it.direction) {
                        Delta.Direction.Up -> FwIcons.TrendUp
                        Delta.Direction.Down -> FwIcons.TrendDown
                        Delta.Direction.Flat -> null
                    }
                    icon?.let { res ->
                        Icon(painterResource(res), null, Modifier.size(FwTheme.size.iconSmall), hero.muted)
                    }
                    Text(it.label, style = FwTheme.type.caption, color = hero.muted)
                }
            }
            extra?.invoke(this)
            if (tiles.isNotEmpty()) FwTileRow(tiles, Modifier.padding(top = FwTheme.spacing.s), hero = hero)
            footnote?.let {
                Text(
                    it,
                    style = FwTheme.type.caption,
                    color = hero.muted,
                    modifier = Modifier.padding(top = FwTheme.spacing.xs),
                )
            }
        }
    }
}

/** A thin rounded bar filled to [fraction] (0..1): range left, real vs claimed mileage. */
@Composable
fun FwProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(FwTheme.size.progressBar)
            .background(FwTheme.colors.surface2, FwTheme.radius.pill),
    ) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color, FwTheme.radius.pill),
        )
    }
}
