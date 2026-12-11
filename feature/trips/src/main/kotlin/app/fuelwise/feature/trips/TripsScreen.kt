package app.fuelwise.feature.trips

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fuelwise.core.designsystem.component.FwCard
import app.fuelwise.core.designsystem.component.FwChoiceSheet
import app.fuelwise.core.designsystem.component.FwEmptyState
import app.fuelwise.core.designsystem.component.FwEntryRow
import app.fuelwise.core.designsystem.component.FwFilterChip
import app.fuelwise.core.designsystem.component.FwInkButton
import app.fuelwise.core.designsystem.component.FwOverline
import app.fuelwise.core.designsystem.component.FwPrimaryButton
import app.fuelwise.core.designsystem.component.FwSecondaryButton
import app.fuelwise.core.designsystem.component.FwSnackbarHost
import app.fuelwise.core.designsystem.component.FwTopBar
import app.fuelwise.core.designsystem.icon.FwIcons
import app.fuelwise.core.designsystem.theme.FwTheme
import app.fuelwise.core.domain.trip.ExportRange
import app.fuelwise.core.domain.trip.RouteSketch
import app.fuelwise.core.domain.trip.TripRange
import app.fuelwise.core.model.Trip
import app.fuelwise.core.model.TripSource
import app.fuelwise.core.ui.entry.EntryDateRangePicker
import app.fuelwise.core.ui.entry.shortDate
import app.fuelwise.core.ui.format.IndianNumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal data class TripsActions(
    val onStart: () -> Unit = {},
    val onResume: (tripId: String) -> Unit = {},
    val onFinish: (tripId: String) -> Unit = {},
    val onExport: () -> Unit = {},
    /** Automatic trips only (PRD F-21.3, design.md screen 17 swipe actions). */
    val onNotMyDrive: (tripId: String) -> Unit = {},
    val onChangeVehicle: (tripId: String) -> Unit = {},
    /** The date filter: a preset, or the picked days for Custom. */
    val onRange: (TripRange) -> Unit = {},
    val onDays: (from: LocalDate, to: LocalDate) -> Unit = { _, _ -> },
    /** A GPS or automatic trip's card appeared: draw its route thumbnail. */
    val onSketch: (tripId: String) -> Unit = {},
)

@Composable
internal fun TripsScreen(
    links: TripsLinks,
    startTrip: Boolean = false,
    viewModel: TripsViewModel = hiltViewModel(),
    routeSketches: RouteSketchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sketches by routeSketches.sketches.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // What to do once location is granted: START, or the id of an interrupted trip to resume.
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val run: (String) -> Unit = { action ->
        if (action == START) viewModel.startTrip() else viewModel.resumeInterrupted(action)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val action = pending
        pending = null
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            action?.let(run)
        } else {
            scope.launch { snackbar.showSnackbar(resources.getString(R.string.trips_location_needed)) }
        }
    }
    // While-in-use location only, asked when the user starts recording (PRD §9). Notifications ride along so the
    // ongoing trip notification shows; recording works without them.
    val withLocation: (String) -> Unit = { action ->
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            run(action)
        } else {
            pending = action
            permission.launch(locationPermissions())
        }
    }
    // Opened from Home's "Start trip": start once, not again on rotation or when coming back from the live screen.
    var autoStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(startTrip) {
        if (startTrip && !autoStarted) {
            autoStarted = true
            withLocation(START)
        }
    }
    var choosingRange by rememberSaveable { mutableStateOf(false) }
    var changingVehicle by rememberSaveable { mutableStateOf<String?>(null) }
    var exportRange by rememberSaveable { mutableStateOf(ExportRange.ThisMonth) }
    val saveGpx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(GPX_MIME)) { uri ->
        uri?.let { viewModel.exportRange(it, exportRange) }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TripsEvent.GpxExported -> snackbar.showSnackbar(
                    when {
                        event.failed -> resources.getString(R.string.trips_gpx_failed)
                        event.saved == 0 -> resources.getString(R.string.trips_gpx_none)
                        else -> resources.getQuantityString(R.plurals.trips_gpx_saved_many, event.saved, event.saved)
                    },
                )

                is TripsEvent.Deleted -> {
                    // Deletes offer undo for 10 seconds (PRD F-02 AC).
                    val result = withTimeoutOrNull(UNDO_WINDOW_MS) {
                        snackbar.showSnackbar(
                            message = resources.getString(R.string.trips_deleted),
                            actionLabel = resources.getString(R.string.trips_undo),
                            duration = SnackbarDuration.Indefinite,
                        )
                    }
                    if (result == null) snackbar.currentSnackbarData?.dismiss()
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(event.token)
                }

                TripsEvent.OpenLive -> links.onOpenLive()

                is TripsEvent.OpenTrip -> links.onOpenTrip(event.tripId)

                TripsEvent.TooShort -> snackbar.showSnackbar(resources.getString(R.string.trips_too_short))
            }
        }
    }
    Box(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        TripsContent(
            state,
            links,
            TripsActions(
                onStart = { withLocation(START) },
                onResume = withLocation,
                onFinish = viewModel::finishInterrupted,
                onExport = { choosingRange = true },
                onNotMyDrive = viewModel::notMyDrive,
                onChangeVehicle = { changingVehicle = it },
                onRange = viewModel::selectRange,
                onDays = viewModel::selectDays,
                onSketch = routeSketches::load,
            ),
            sketches = sketches,
        )
        FwSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (choosingRange) {
        RangeSheet(onDismiss = { choosingRange = false }) { range ->
            choosingRange = false
            exportRange = range
            saveGpx.launch(gpxRangeFileName(LocalDate.now()))
        }
    }
    changingVehicle?.let { tripId ->
        val current = state.months.flatMap { it.rows }.firstOrNull { it.trip.id == tripId }?.trip?.vehicleId
        FwChoiceSheet(
            title = stringResource(R.string.trips_change_vehicle),
            options = state.vehicles.map { it.name },
            selectedIndex = state.vehicles.indexOfFirst { it.id == current },
            onSelect = {
                changingVehicle = null
                viewModel.changeVehicle(tripId, state.vehicles[it].id)
            },
            onDismiss = { changingVehicle = null },
        )
    }
}

/** Which trips go into one GPX file (PRD F-07.8: per trip or range). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangeSheet(onDismiss: () -> Unit, onPick: (ExportRange) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = FwTheme.colors.surface,
        shape = FwTheme.radius.sheet,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = FwTheme.spacing.m)) {
            Text(
                stringResource(R.string.trips_export_title),
                style = FwTheme.type.h3,
                color = FwTheme.colors.ink,
                modifier = Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = 8.dp),
            )
            ExportRange.entries.forEach { range ->
                Text(
                    stringResource(rangeLabel(range)),
                    style = FwTheme.type.body,
                    color = FwTheme.colors.ink,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(range) }
                        .heightIn(min = 56.dp).padding(horizontal = FwTheme.spacing.gutter, vertical = 16.dp),
                )
            }
            Text(
                stringResource(R.string.trips_export_note),
                style = FwTheme.type.caption,
                color = FwTheme.colors.ink2,
                modifier = Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = 8.dp),
            )
        }
    }
}

private fun rangeLabel(range: ExportRange) = when (range) {
    ExportRange.ThisWeek -> R.string.trips_range_week
    ExportRange.ThisMonth -> R.string.trips_range_month
    ExportRange.LastThreeMonths -> R.string.trips_range_three_months
    ExportRange.All -> R.string.trips_range_all
}

/**
 * Trips (design.md screen 17): start a GPS trip or add one by hand, the trip recording now, trips a crash cut short,
 * then weekly groups with totals, newest first.
 */
@Composable
internal fun TripsContent(
    state: TripsUiState,
    links: TripsLinks,
    actions: TripsActions = TripsActions(),
    zone: ZoneId = ZoneId.systemDefault(),
    sketches: Map<String, RouteSketch?> = emptyMap(),
) {
    Column(Modifier.fillMaxSize().background(FwTheme.colors.bg)) {
        FwTopBar(
            // A bottom-nav tab (design.md §6), so no back arrow.
            title = stringResource(R.string.trips_title),
            actions = {
                IconButton(onClick = links.onMap) {
                    Icon(
                        painterResource(FwIcons.Map),
                        stringResource(R.string.trips_map_title),
                        tint = FwTheme.colors.ink,
                    )
                }
                if (state.months.isNotEmpty()) {
                    IconButton(onClick = actions.onExport) {
                        Icon(
                            painterResource(FwIcons.Download),
                            stringResource(R.string.trips_export_gpx),
                            tint = FwTheme.colors.ink,
                        )
                    }
                }
                IconButton(onClick = links.onSettings) {
                    Icon(
                        painterResource(FwIcons.Settings),
                        stringResource(R.string.trip_settings_title),
                        tint = FwTheme.colors.ink,
                    )
                }
            },
        )
        if (state.loading) return@Column
        if (!state.hasVehicles) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FwEmptyState(
                    icon = FwIcons.Route,
                    headline = stringResource(R.string.trips_no_vehicles),
                    body = stringResource(R.string.trips_no_vehicles_body),
                )
            }
            return@Column
        }
        DateFilter(state.filter, actions)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = FwTheme.spacing.xl)) {
            item { StartButtons(state.recording, links, actions) }
            if (state.offerAutoTrips) item(key = "auto-offer") { AutoTripsCard(links.onAutoSetup) }
            items(state.interrupted, key = { "cut-${it.id}" }) { trip -> InterruptedCard(trip, zone, actions) }
            if (state.filteredOut) {
                item(key = "filtered-out") {
                    FwEmptyState(
                        icon = FwIcons.Route,
                        headline = stringResource(R.string.trips_none_in_range),
                        body = stringResource(R.string.trips_none_in_range_body),
                        actionLabel = stringResource(R.string.trips_show_all),
                        onAction = { actions.onRange(TripRange.All) },
                        modifier = Modifier.padding(top = FwTheme.spacing.xl),
                    )
                }
            } else if (state.months.isEmpty()) {
                item {
                    FwEmptyState(
                        icon = FwIcons.Route,
                        headline = stringResource(R.string.trips_empty),
                        body = stringResource(R.string.trips_empty_body),
                        modifier = Modifier.padding(top = FwTheme.spacing.xl),
                    )
                }
            }
            state.months.forEach { month ->
                item(key = "month-${month.month}") { MonthHeader(month) }
                items(month.rows, key = { it.trip.id }) { row ->
                    val card = TripCardInput(row, zone, sketches[row.trip.id], links.onOpenTrip, actions.onSketch)
                    Box(Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.xxs)) {
                        if (row.trip.source == TripSource.Auto) AutoTripRow(card, actions) else TripCard(card)
                    }
                }
            }
        }
    }
}

/** "Start trip" (accent) and "Add manual trip"; while recording, the accent button leads back to the live screen. */
@Composable
private fun StartButtons(recording: RecordingBanner?, links: TripsLinks, actions: TripsActions) {
    // Side by side (owner choice 24 Nov 2026), so the trips start higher up the screen.
    Row(
        Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.s),
    ) {
        if (recording == null) {
            FwPrimaryButton(
                stringResource(R.string.trips_start),
                actions.onStart,
                Modifier.weight(1f),
                leadingIcon = FwIcons.Play,
            )
        } else {
            val label = if (recording.paused) R.string.trips_paused_banner else R.string.trips_recording_banner
            FwPrimaryButton(
                stringResource(label, formatKm(recording.km)),
                links.onOpenLive,
                Modifier.weight(1f),
                leadingIcon = FwIcons.Route,
            )
        }
        FwSecondaryButton(
            stringResource(R.string.trips_manual),
            links.onAddManual,
            Modifier.weight(1f),
            leadingIcon = FwIcons.Edit,
        )
    }
}

/** A quiet card leading to automatic trips setup (design.md screen 17 → 32). */
@Composable
private fun AutoTripsCard(onSetup: () -> Unit) {
    FwCard(Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = 6.dp), onClick = onSetup) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.trips_auto_card_title),
                    style = FwTheme.type.label,
                    color = FwTheme.colors.ink,
                )
                Text(
                    stringResource(R.string.trips_auto_card_body),
                    style = FwTheme.type.bodyS,
                    color = FwTheme.colors.ink2,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Icon(painterResource(FwIcons.ChevronRight), null, tint = FwTheme.colors.ink3)
        }
    }
}

/** A GPS trip cut short by a crash, reboot or revoked permission (PRD F-07.3): resume it or finish it. */
@Composable
private fun InterruptedCard(trip: Trip, zone: ZoneId, actions: TripsActions) {
    val time = Instant.ofEpochMilli(trip.startUtcMs).atZone(zone)
    FwCard(Modifier.padding(horizontal = FwTheme.spacing.gutter, vertical = 6.dp)) {
        Text(stringResource(R.string.trips_interrupted_title), style = FwTheme.type.label, color = FwTheme.colors.ink)
        Text(
            stringResource(R.string.trips_interrupted_body, shortDate(trip.startUtcMs, zone), time.format(TIME_FORMAT)),
            style = FwTheme.type.bodyS,
            color = FwTheme.colors.ink2,
            modifier = Modifier.padding(top = 4.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
            FwInkButton(stringResource(R.string.trips_resume), { actions.onResume(trip.id) }, Modifier.weight(1f))
            FwSecondaryButton(
                stringResource(R.string.trips_finish),
                { actions.onFinish(trip.id) },
                Modifier.weight(1f),
            )
        }
    }
}

private fun locationPermissions(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private const val START = "start"
private const val GPX_MIME = "application/gpx+xml"

@Composable
private fun MonthHeader(month: TripMonthUi) {
    val locale = LocalConfiguration.current.locales[0]
    val name = month.month.month.getDisplayName(TextStyle.FULL, locale)
    // The year only when it isn't this one, as in the Logbook.
    val title = if (month.month.year == LocalDate.now().year) name else "$name ${month.month.year}"
    val count = month.rows.size
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = FwTheme.size.minTouchTarget)
            .padding(horizontal = FwTheme.spacing.gutter)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
    ) {
        // Logbook month header style (design 23 Nov 2026): month and distance left, a summary right.
        Text(title, style = FwTheme.type.label.copy(fontWeight = FontWeight.SemiBold), color = FwTheme.colors.ink)
        Text(
            stringResource(R.string.trips_km, formatKm(month.km)),
            style = FwTheme.type.label,
            color = FwTheme.colors.ink2,
        )
        Box(Modifier.weight(1f))
        val words = pluralStringResource(R.plurals.trips_month_count, count, count)
        Icon(painterResource(FwIcons.Route), null, Modifier.size(FwTheme.size.iconSmall), FwTheme.colors.ink2)
        Text(
            count.toString(),
            style = FwTheme.type.caption,
            color = FwTheme.colors.ink2,
            modifier = Modifier.clearAndSetSemantics { contentDescription = words },
        )
        Text(
            month.cost.takeIf { it.paise > 0 }?.let {
                stringResource(R.string.trips_cost_est, IndianNumberFormat.rupeesWhole(it))
            }.orEmpty(),
            style = FwTheme.type.caption,
            color = FwTheme.colors.ink2,
            maxLines = 1,
        )
    }
}

/**
 * An automatic trip: swipe left for "Not my drive", right for "Change vehicle" (design.md screen 17). The same two
 * actions are offered to TalkBack, since a swipe isn't discoverable without sight.
 */
@Composable
private fun AutoTripRow(card: TripCardInput, actions: TripsActions) {
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val notMine = stringResource(R.string.trips_not_my_drive)
    val change = stringResource(R.string.trips_change_vehicle)
    val id = card.row.trip.id
    SwipeToDismissBox(
        state = state,
        backgroundContent = { SwipeBackground(state.dismissDirection, notMine, change) },
        modifier = Modifier.clip(FwTheme.radius.entryCard).semantics {
            customActions = listOf(
                CustomAccessibilityAction(notMine) {
                    actions.onNotMyDrive(id)
                    true
                },
                CustomAccessibilityAction(change) {
                    actions.onChangeVehicle(id)
                    true
                },
            )
        },
        onDismiss = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> actions.onNotMyDrive(id)
                SwipeToDismissBoxValue.StartToEnd -> actions.onChangeVehicle(id)
                SwipeToDismissBoxValue.Settled -> Unit
            }
            // The row stays (undo, or a vehicle change): spring back.
            scope.launch { state.reset() }
        },
    ) {
        TripCard(card)
    }
}

@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue, notMine: String, change: String) {
    val (label, color, alignment) = when (direction) {
        SwipeToDismissBoxValue.EndToStart -> Triple(notMine, FwTheme.colors.negative, Alignment.CenterEnd)
        SwipeToDismissBoxValue.StartToEnd -> Triple(change, FwTheme.colors.ink, Alignment.CenterStart)
        SwipeToDismissBoxValue.Settled -> Triple("", FwTheme.colors.bg, Alignment.Center)
    }
    Box(
        Modifier.fillMaxSize().background(color).padding(horizontal = FwTheme.spacing.gutter),
        contentAlignment = alignment,
    ) {
        Text(label, style = FwTheme.type.label, color = FwTheme.colors.bg)
    }
}

private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private const val UNDO_WINDOW_MS = 10_000L

/**
 * The date filter (user feedback, 12 Nov 2026): this month, last month, 3 months, this year, all, or a picked range.
 * The custom chip shows its days once picked, and always opens the picker.
 */
@Composable
private fun DateFilter(filter: TripFilter, actions: TripsActions) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.horizontalScroll(rememberScrollState())
            .padding(horizontal = FwTheme.spacing.gutter, vertical = FwTheme.spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(FwTheme.spacing.xs),
    ) {
        TripRange.entries.forEach { range ->
            val selected = range == filter.range
            val picked = if (range == TripRange.Custom && selected) {
                filter.from?.let { from -> filter.to?.let { to -> customLabel(from, to) } }
            } else {
                null
            }
            val label = picked ?: stringResource(rangeLabel(range))
            FwFilterChip(label, selected, {
                if (range == TripRange.Custom) picking = true else actions.onRange(range)
            })
        }
    }
    if (picking) {
        EntryDateRangePicker(
            initialFrom = filter.from,
            initialTo = filter.to,
            onPicked = { from, to ->
                picking = false
                actions.onDays(from, to)
            },
            onDismiss = { picking = false },
        )
    }
}

private fun rangeLabel(range: TripRange): Int = when (range) {
    TripRange.ThisMonth -> R.string.trips_filter_this_month
    TripRange.LastMonth -> R.string.trips_filter_last_month
    TripRange.ThreeMonths -> R.string.trips_filter_3_months
    TripRange.ThisYear -> R.string.trips_filter_this_year
    TripRange.All -> R.string.trips_filter_all
    TripRange.Custom -> R.string.trips_filter_custom
}

/** "5–20 Oct", or "28 Sept – 3 Nov" across months. */
private fun customLabel(from: LocalDate, to: LocalDate): String = if (from.month == to.month && from.year == to.year) {
    "${from.dayOfMonth}–${to.format(DAY_MONTH)}"
} else {
    "${from.format(DAY_MONTH)} – ${to.format(DAY_MONTH)}"
}
