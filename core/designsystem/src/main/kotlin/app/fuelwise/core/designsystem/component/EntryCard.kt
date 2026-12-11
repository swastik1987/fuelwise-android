package app.fuelwise.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.fuelwise.core.designsystem.theme.FwHero
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.designsystem.theme.FwTint

/**
 * One tile: a value with an optional small unit, over a caption with an optional icon ("33.1 L" over a drop and
 * "₹98.5 / L"). [tint] is the colour of its kind of figure (see `FwTints`); null is neutral.
 */
data class FwEntryTile(
    val value: String,
    val unit: String? = null,
    val caption: String? = null,
    @param:DrawableRes val captionIcon: Int? = null,
    val tint: FwTint? = null,
    /** Colours the caption too: mileage status, where the colour is the message. */
    val toneCaption: Boolean = false,
    /** Colours the value: an expense category's name. */
    val toneValue: Boolean = false,
    /** Makes the tile its own tap target, on a hero card only. */
    val onClick: (() -> Unit)? = null,
    /** What TalkBack says instead of the value and caption, when they aren't clear on their own. */
    val description: String? = null,
)

/** A card's leading icon: white on a solid colour that says what kind of entry it is (owner choice 11 Dec 2026). */
data class FwBadge(@param:DrawableRes val icon: Int, val color: Color)

/**
 * The Logbook entry card (design "Logbook entry card — one shell, two variants", 23 Nov 2026): 88 dp, a header line
 * with the date, a subtitle, an optional secondary figure and the amount, then three equal tiles. Fuel and expense
 * entries share this shell so a mixed list stays even; only the slot contents change. It grows with large fonts.
 */
@Composable
fun FwEntryCard(
    date: String,
    subtitle: String?,
    amount: String,
    tiles: List<FwEntryTile>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    badge: FwBadge? = null,
    secondary: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = FwTheme.colors
    val border = colors.cardBorder.takeIf { it != Color.Transparent }?.let { BorderStroke(FwTheme.size.hairline, it) }
    val body: @Composable () -> Unit = {
        Column(
            Modifier
                .heightIn(min = FwTheme.size.entryCardHeight)
                .padding(horizontal = FwTheme.spacing.entryCardH, vertical = FwTheme.spacing.entryCardV),
            verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.entryGap),
        ) {
            Header(badge, date, subtitle, secondary, amount)
            FwTileRow(tiles)
        }
    }
    // One TalkBack stop per card, read as a sentence; the tiles' fragments would be noise on their own.
    val semantics = modifier.fillMaxWidth().cardSemantics(contentDescription, onClick)
    if (onClick == null) {
        Surface(semantics, shape = FwTheme.radius.entryCard, color = colors.surface, border = border, content = body)
    } else {
        Surface(
            onClick = onClick,
            modifier = semantics,
            shape = FwTheme.radius.entryCard,
            color = colors.surface,
            border = border,
            content = body,
        )
    }
}

/**
 * One TalkBack stop read as a sentence. Clearing the semantics also drops the Surface's own click, so it is put back
 * here; without it the card could be read but not opened.
 */
private fun Modifier.cardSemantics(description: String, onClick: (() -> Unit)?): Modifier = clearAndSetSemantics {
    contentDescription = description
    if (onClick != null) {
        role = Role.Button
        onClick {
            onClick()
            true
        }
    }
}

/** The solid icon square on its own, for cards that aren't entries. */
@Composable
fun FwIconBadge(badge: FwBadge, modifier: Modifier = Modifier) {
    Box(
        modifier.size(FwTheme.size.badge).background(badge.color, FwTheme.radius.badge),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(badge.icon),
            null,
            Modifier.size(FwTheme.size.badgeIcon),
            FwTheme.colors.badges.onBadge,
        )
    }
}

@Composable
private fun Header(badge: FwBadge?, date: String, subtitle: String?, secondary: String?, amount: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.entryGap),
    ) {
        badge?.let { FwIconBadge(it) }
        Text(date, style = FwTheme.type.label, color = FwTheme.colors.ink, maxLines = 1)
        Text(
            subtitle.orEmpty(),
            style = FwTheme.type.caption,
            color = FwTheme.colors.ink2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        secondary?.let { Text(it, style = FwTheme.type.micro, color = FwTheme.colors.ink2, maxLines = 1) }
        // Never truncated: the amount wins over the subtitle.
        Text(amount, style = FwTheme.type.amount, color = FwTheme.colors.ink, maxLines = 1, softWrap = false)
    }
}

/** Equal tiles, all as tall as the tallest. Inside a hero card, [hero] supplies their colours. */
@Composable
fun FwTileRow(tiles: List<FwEntryTile>, modifier: Modifier = Modifier, hero: FwHero? = null) {
    Row(
        modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.entryGap),
    ) {
        tiles.forEach { Tile(it, hero, Modifier.weight(1f).fillMaxHeight()) }
    }
}

@Composable
private fun Tile(tile: FwEntryTile, hero: FwHero?, modifier: Modifier) {
    val colors = FwTheme.colors
    val tint = tile.tint ?: colors.tints.neutral
    val muted = hero?.tileMuted ?: colors.ink2
    val shape = FwTheme.radius.entryTile
    Column(
        modifier
            .clip(shape)
            .background(hero?.tile ?: tint.container)
            .then(tile.onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier)
            .semantics(mergeDescendants = true) { tile.description?.let { contentDescription = it } }
            .heightIn(min = if (hero != null) FwTheme.size.minTouchTarget else FwTheme.size.entryTileHeight)
            .padding(horizontal = FwTheme.spacing.entryTileH, vertical = FwTheme.spacing.entryTileV),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs)) {
            Text(
                tile.value,
                style = FwTheme.type.tileValue,
                color = if (tile.toneValue) tint.content else hero?.tileInk ?: colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            )
            tile.unit?.let {
                Text(
                    it,
                    style = FwTheme.type.micro,
                    color = muted,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        tile.caption?.let { caption ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                tile.captionIcon?.let {
                    Icon(
                        painterResource(it),
                        null,
                        Modifier.padding(end = FwTheme.size.routeStroke).size(FwTheme.size.iconMicro),
                        tint.content,
                    )
                }
                Text(
                    caption,
                    style = if (tile.toneCaption) FwTheme.type.microStrong else FwTheme.type.micro,
                    color = if (tile.toneCaption) tint.content else muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A Trips card (owner choice 24 Nov 2026, option B): the Logbook card's header and tiles, with a route thumbnail on the
 * left and the "From → To" line above two tiles. [thumbnail] is usually [FwRouteThumbnail].
 */
@Composable
fun FwRouteCard(
    date: String,
    subtitle: String?,
    amount: String,
    title: String,
    tiles: List<FwEntryTile>,
    contentDescription: String,
    thumbnail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    badge: FwBadge? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = FwTheme.colors
    val border = colors.cardBorder.takeIf { it != Color.Transparent }?.let { BorderStroke(FwTheme.size.hairline, it) }
    val semantics = modifier.fillMaxWidth().cardSemantics(contentDescription, onClick)
    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = semantics,
        shape = FwTheme.radius.entryCard,
        color = colors.surface,
        border = border,
    ) {
        Column(
            Modifier.padding(horizontal = FwTheme.spacing.entryCardH, vertical = FwTheme.spacing.entryCardV),
            verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.entryGap),
        ) {
            Header(badge, date, subtitle, secondary = null, amount = amount)
            Row(horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.entryGap)) {
                thumbnail()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(FwTheme.spacing.xxs)) {
                    Text(
                        title,
                        style = FwTheme.type.caption,
                        color = FwTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FwTileRow(tiles)
                }
            }
        }
    }
}

/**
 * A route drawn in a square tile: [xs] and [ys] in 0..1 (y down), the start dot in `positive` and the end in
 * accent, over a blue line.
 * Without a route (a manual trip, or one whose route was cleared) it shows [fallbackIcon].
 */
@Composable
fun FwRouteThumbnail(xs: FloatArray?, ys: FloatArray?, @DrawableRes fallbackIcon: Int, modifier: Modifier = Modifier) {
    val line = FwTheme.colors.badges.upkeep
    val end = FwTheme.colors.accent
    val start = FwTheme.colors.positive
    val strokeWidth = FwTheme.size.routeStroke
    val dotRadius = FwTheme.size.routeDot
    Box(
        modifier
            .size(FwTheme.size.routeThumb)
            .background(FwTheme.colors.tints.neutral.container, FwTheme.radius.entryTile),
        contentAlignment = Alignment.Center,
    ) {
        if (xs == null || ys == null || xs.size < 2) {
            Icon(
                painterResource(fallbackIcon),
                null,
                tint = FwTheme.colors.ink2,
                modifier = Modifier.size(FwTheme.size.icon),
            )
        } else {
            Canvas(Modifier.matchParentSize().padding(FwTheme.spacing.xs)) {
                val path = Path().apply {
                    moveTo(xs[0] * size.width, ys[0] * size.height)
                    for (i in 1 until xs.size) lineTo(xs[i] * size.width, ys[i] * size.height)
                }
                val stroke = strokeWidth.toPx()
                val dot = dotRadius.toPx()
                drawPath(path, line, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(start, dot, Offset(xs[0] * size.width, ys[0] * size.height))
                drawCircle(end, dot, Offset(xs.last() * size.width, ys.last() * size.height))
            }
        }
    }
}

/** A route drawn across a hero card: [xs] and [ys] in 0..1, scaled to fit the width and centred. */
@Composable
fun FwRouteLine(xs: FloatArray, ys: FloatArray, color: Color, modifier: Modifier = Modifier) {
    if (xs.size < 2) return
    val start = FwTheme.colors.tints.better.container
    val end = FwTheme.colors.badges.chartFuel
    val stroke = FwTheme.size.routeStroke
    val dot = FwTheme.size.routeDot
    Canvas(modifier.fillMaxWidth().height(FwTheme.size.chartPreview).padding(dot)) {
        val width = (xs.max() - xs.min()).coerceAtLeast(MIN_SPAN)
        val height = (ys.max() - ys.min()).coerceAtLeast(MIN_SPAN)
        val scale = minOf(size.width / width, size.height / height)
        val left = (size.width - width * scale) / 2 - xs.min() * scale
        val top = (size.height - height * scale) / 2 - ys.min() * scale
        val points = xs.indices.map { Offset(left + xs[it] * scale, top + ys[it] * scale) }
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color, style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(start, dot.toPx(), points.first())
        drawCircle(end, dot.toPx(), points.last())
    }
}

private const val MIN_SPAN = 0.05f
