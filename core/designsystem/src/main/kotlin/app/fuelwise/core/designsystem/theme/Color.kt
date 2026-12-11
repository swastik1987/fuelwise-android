package app.fuelwise.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Colour tokens from docs/design.md §4.1. Read them through [FwTheme.colors]; never use raw colours in features. */
@Immutable
data class FwColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val positive: Color,
    val warning: Color,
    val negative: Color,
    /** Solid backdrop behind bottom sheets. */
    val scrim: Color,
    /** Card border: a hairline in light theme, none in dark. */
    val cardBorder: Color,
    /** Tile colours: one per kind of figure, plus mileage status and expense categories. */
    val tints: FwTints,
    /** Solid icon badges at the start of a card. */
    val badges: FwBadges,
    /** The cost-per-km card on Home, and the one on Insights. */
    val hero: FwHero,
    val heroAlt: FwHero,
    val isDark: Boolean,
)

/** A tile background and the text and icon colour on it. */
@Immutable
data class FwTint(val container: Color, val content: Color)

/**
 * Tile colours (owner choice 11 Dec 2026). Each kind of figure has one colour everywhere: mileage, speed and time are
 * violet, fuel amber, distance blue, money pink. Green and red mean mileage status only; categories never use them.
 */
@Immutable
data class FwTints(
    val mileage: FwTint,
    val fuel: FwTint,
    val distance: FwTint,
    val money: FwTint,
    val better: FwTint,
    val worse: FwTint,
    val neutral: FwTint,
    val upkeep: FwTint,
    val battery: FwTint,
    val paperwork: FwTint,
    val other: FwTint,
)

/** Badge fills; the icon on them is [onBadge]. The same in both themes. */
@Immutable
data class FwBadges(
    val fuel: Color = Color(0xFFD95F08),
    val upkeep: Color = Color(0xFF2F6FED),
    val battery: Color = Color(0xFF7A4FE0),
    val paperwork: Color = Color(0xFFA86A14),
    val other: Color = Color(0xFF6B7280),
    val commute: Color = Color(0xFF0B7C9E),
    val personal: Color = Color(0xFFD6336C),
    val insight: Color = Color(0xFF6A4CE0),
    /** Chart bars: fuel and expenses. */
    val chartFuel: Color = Color(0xFFFFB454),
    val chartExpense: Color = Color(0xFF2F6FED),
    val onBadge: Color = Color.White,
)

/** A hero card and the tiles inside it. */
@Immutable
data class FwHero(
    val container: Color,
    val content: Color,
    val muted: Color,
    val tile: Color,
    val tileInk: Color,
    val tileMuted: Color,
)

val LightFwTints = FwTints(
    mileage = FwTint(Color(0xFFEFEBFF), Color(0xFF5B3FD1)),
    fuel = FwTint(Color(0xFFFFF1DC), Color(0xFF9A5200)),
    distance = FwTint(Color(0xFFE3F3FF), Color(0xFF0A66AD)),
    money = FwTint(Color(0xFFFFE9F1), Color(0xFFB3265F)),
    better = FwTint(Color(0xFFE2F6E9), Color(0xFF136B41)),
    worse = FwTint(Color(0xFFFFE7E3), Color(0xFFB3261A)),
    neutral = FwTint(Color(0xFFF5F5F7), Color(0xFF5B5F68)),
    upkeep = FwTint(Color(0xFFE6EEFF), Color(0xFF1F4FB8)),
    battery = FwTint(Color(0xFFF1ECFF), Color(0xFF5E35B1)),
    paperwork = FwTint(Color(0xFFFBF0DC), Color(0xFF7A5212)),
    other = FwTint(Color(0xFFF0F0F2), Color(0xFF4A4E57)),
)

/** Dark: the same hues as dim containers with light text, keeping AA contrast on the dark surface. */
val DarkFwTints = FwTints(
    mileage = FwTint(Color(0xFF292344), Color(0xFFBBABFF)),
    fuel = FwTint(Color(0xFF33260F), Color(0xFFFFC46B)),
    distance = FwTint(Color(0xFF12283B), Color(0xFF7CC4FF)),
    money = FwTint(Color(0xFF3A1C29), Color(0xFFFF9DC0)),
    better = FwTint(Color(0xFF15281E), Color(0xFF7AD3A2)),
    worse = FwTint(Color(0xFF36191A), Color(0xFFFF9A8A)),
    neutral = FwTint(Color(0xFF1F1F22), Color(0xFFB4B3AE)),
    upkeep = FwTint(Color(0xFF1A2440), Color(0xFFA9C0FF)),
    battery = FwTint(Color(0xFF271D3D), Color(0xFFC6AEEC)),
    paperwork = FwTint(Color(0xFF2B2216), Color(0xFFE6C083)),
    other = FwTint(Color(0xFF242427), Color(0xFFD2D0CA)),
)

private val LightHero = FwHero(
    container = Color(0xFFFFB454),
    content = Color(0xFF17181C),
    muted = Color(0xFF4F3610),
    tile = Color(0xFFFFFFFF),
    tileInk = Color(0xFF17181C),
    tileMuted = Color(0xFF5B5F68),
)

private val LightHeroAlt = LightHero.copy(
    container = Color(0xFF5546D6),
    content = Color(0xFFFFFFFF),
    muted = Color(0xFFE2DEFF),
)

private val DarkHero = FwHero(
    container = Color(0xFF3D2A12),
    content = Color(0xFFFFC46B),
    muted = Color(0xFFE5D2B4),
    tile = Color(0xFF523A1C),
    tileInk = Color(0xFFFFF6E9),
    tileMuted = Color(0xFFE5D2B4),
)

private val DarkHeroAlt = FwHero(
    container = Color(0xFF29245C),
    content = Color(0xFFD5CFFF),
    muted = Color(0xFFC5C0EC),
    tile = Color(0xFF39337A),
    tileInk = Color(0xFFF5F3FF),
    tileMuted = Color(0xFFC9C4F0),
)

val LightFwColors = FwColors(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF5F5F7),
    ink = Color(0xFF17181C),
    ink2 = Color(0xFF5B5F68),
    ink3 = Color(0xFF8A8E97),
    line = Color(0xFFEAEAED),
    accent = Color(0xFFCC4A0A),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFFDE8DB),
    positive = Color(0xFF1F9D55),
    warning = Color(0xFFE8A317),
    negative = Color(0xFFD93025),
    scrim = Color(0xFF8A8B90),
    cardBorder = Color(0xFFEAEAED),
    tints = LightFwTints,
    badges = FwBadges(),
    hero = LightHero,
    heroAlt = LightHeroAlt,
    isDark = false,
)

val DarkFwColors = FwColors(
    bg = Color(0xFF0D0D0E),
    surface = Color(0xFF161618),
    surface2 = Color(0xFF1F1F22),
    ink = Color(0xFFF2F1ED),
    ink2 = Color(0xFFA6A5A0),
    ink3 = Color(0xFF6E6D69),
    line = Color(0xFF2A2A2E),
    accent = Color(0xFFFF8A4C),
    onAccent = Color(0xFF1A0E06),
    accentSoft = Color(0xFF3A1E14),
    positive = Color(0xFF3CCB7F),
    warning = Color(0xFFF2B84B),
    negative = Color(0xFFFF6B5E),
    scrim = Color(0xFF050506),
    cardBorder = Color.Transparent,
    tints = DarkFwTints,
    badges = FwBadges(),
    hero = DarkHero,
    heroAlt = DarkHeroAlt,
    isDark = true,
)

/** Energy colours: data only (chart series, fuel dots and tags), never buttons. */
object EnergyColors {
    val Petrol = Color(0xFFF2B705)
    val Diesel = Color(0xFF3A6FF7)
    val Cng = Color(0xFF18A866)
    val Lpg = Color(0xFF8E5CF6)
    val Electric = Color(0xFF00B3C7)
    val Premium = Color(0xFFE85D9E)
}

/** A hero card in a badge's colour (owner choice 11 Dec 2026): details pages take their entry's colour. */
fun FwColors.heroOf(badge: Color): FwHero = if (isDark) {
    FwHero(
        container = lerp(badge, Color.Black, DARK_HERO),
        content = Color.White,
        muted = lerp(badge, Color.White, DARK_HERO_TEXT),
        tile = lerp(badge, Color.Black, DARK_HERO_TILE),
        tileInk = Color.White,
        tileMuted = lerp(badge, Color.White, DARK_HERO_TEXT),
    )
} else {
    hero.copy(container = badge, content = Color.White, muted = Color.White)
}

private const val DARK_HERO = 0.45f
private const val DARK_HERO_TILE = 0.25f
private const val DARK_HERO_TEXT = 0.75f
