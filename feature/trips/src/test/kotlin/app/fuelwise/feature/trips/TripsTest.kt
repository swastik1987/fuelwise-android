package app.fuelwise.feature.trips

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuelwise.core.data.repository.CarLink
import app.fuelwise.core.designsystem.theme.FuelwiseTheme
import app.fuelwise.core.domain.engine.ComputeConsumption
import app.fuelwise.core.domain.trip.EstimateTripCost
import app.fuelwise.core.domain.trip.ExportRange
import app.fuelwise.core.domain.trip.RouteSketch
import app.fuelwise.core.domain.trip.TrackSummary
import app.fuelwise.core.domain.trip.TripCostBasis
import app.fuelwise.core.domain.trip.TripCostEstimate
import app.fuelwise.core.domain.trip.TripRange
import app.fuelwise.core.domain.trip.TripSplit
import app.fuelwise.core.location.FillUpCheck
import app.fuelwise.core.location.RecordingHost
import app.fuelwise.core.location.RecordingState
import app.fuelwise.core.location.TripLocationSource
import app.fuelwise.core.location.TripPlaceNames
import app.fuelwise.core.location.TripPrompts
import app.fuelwise.core.location.TripRecorder
import app.fuelwise.core.model.EnergyType
import app.fuelwise.core.model.Expense
import app.fuelwise.core.model.Money
import app.fuelwise.core.model.SystemCategory
import app.fuelwise.core.model.TrackPoint
import app.fuelwise.core.model.Trip
import app.fuelwise.core.model.TripPurpose
import app.fuelwise.core.model.TripSource
import app.fuelwise.core.model.TripStatus
import app.fuelwise.core.testing.FakeAutoTripSettingsRepository
import app.fuelwise.core.testing.FakeCategoryRepository
import app.fuelwise.core.testing.FakeEntryRepository
import app.fuelwise.core.testing.FakeTripRepository
import app.fuelwise.core.testing.FakeUserDataRepository
import app.fuelwise.core.testing.FakeVehicleRepository
import app.fuelwise.core.testing.MainDispatcherRule
import app.fuelwise.core.testing.SampleEntries
import app.fuelwise.core.testing.SampleVehicles
import app.fuelwise.core.ui.map.LocalMapsEnabled
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// runCurrent drives the recorder's background work on the test scheduler.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class TripsTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Kolkata")
    private val clock = Clock.fixed(Instant.ofEpochMilli(SampleEntries.at(2026, 10, 16)), zone)
    private val estimate = EstimateTripCost(ComputeConsumption())
    private val vehicles = FakeVehicleRepository(listOf(SampleVehicles.safari, SampleVehicles.ertiga))
    private val userData = FakeUserDataRepository(FakeUserDataRepository.DEFAULT.copy(selectedVehicleId = "safari"))
    private val autoTrips = FakeAutoTripSettingsRepository()
    private val mysuru = Trip(
        id = "mysuru",
        vehicleId = "safari",
        startUtcMs = SampleEntries.at(2026, 10, 12, hour = 7),
        endUtcMs = SampleEntries.at(2026, 10, 12, hour = 10),
        zoneId = zone.id,
        distanceKm = 146.0,
        purpose = TripPurpose.Personal,
        startOdometerKm = 44_320.0,
        endOdometerKm = 44_466.0,
        fromPlace = "Bengaluru",
        toPlace = "Mysuru",
        estimatedFuelCost = Money(89_600),
    )
    private val toll = Expense(
        "t1",
        "safari",
        SystemCategory.TollFastag.id,
        SampleEntries.at(2026, 10, 12, hour = 8),
        zone.id,
        Money(23_000),
        tollPlaza = "Kaniminike",
        tripId = "mysuru",
    )

    private fun editor(trips: FakeTripRepository, tripId: String? = null) = TripEditorViewModel(
        SavedStateHandle(mapOf("tripId" to tripId)),
        trips,
        vehicles,
        FakeEntryRepository(refuels = SampleEntries.safariRefuels),
        userData,
        estimate,
        clock,
        zone,
    )

    private fun detail(trips: FakeTripRepository, tripId: String = "mysuru") = TripDetailViewModel(
        SavedStateHandle(mapOf("tripId" to tripId, "editOdometer" to false)),
        trips,
        vehicles,
        FakeEntryRepository(refuels = SampleEntries.safariRefuels, expenses = listOf(toll)),
        FakeCategoryRepository(),
        userData,
        estimate,
        files,
    )

    // Keeps what was written, keyed by the uri, instead of touching storage.
    private val written = mutableMapOf<String, String>()
    private val files = object : TripFileWriter {
        override suspend fun write(uri: Uri, text: String): Boolean {
            written[uri.toString()] = text
            return true
        }
    }

    @Test
    fun manualTripFromOdometersGetsAFuelEstimate() = runTest {
        val trips = FakeTripRepository()
        val vm = editor(trips)
        vm.state.first { !it.loading }
        vm.onStartOdometer("44320")
        vm.onEndOdometer("44466")
        vm.onPurpose(TripPurpose.Business)
        vm.onFrom("Bengaluru")
        vm.onTo("Mysuru")
        assertThat(vm.state.value.odometerDistanceKm).isEqualTo(146.0)
        vm.save()
        vm.saved.first()
        val saved = trips.trips.single()
        assertThat(saved.distanceKm).isEqualTo(146.0)
        assertThat(saved.purpose).isEqualTo(TripPurpose.Business)
        // Safari's own history: 1,910 km on 123.7 L = 15.44 km/L; 146 km ≈ 9.46 L × ₹89.30 (last price paid).
        assertThat(saved.estimatedFuelCost).isEqualTo(Money(84_439))
    }

    @Test
    fun saveNeedsADistance() = runTest {
        val trips = FakeTripRepository()
        val vm = editor(trips)
        vm.state.first { !it.loading }
        vm.save()
        assertThat(vm.state.value.distanceError).isEqualTo(DistanceError.Missing)
        vm.onStartOdometer("44466")
        vm.onEndOdometer("44320")
        vm.save()
        assertThat(vm.state.value.distanceError).isEqualTo(DistanceError.EndNotAfterStart)
        assertThat(trips.trips).isEmpty()
    }

    @Test
    fun editingNotesKeepsTheSavedEstimate() = runTest {
        val trips = FakeTripRepository(listOf(mysuru))
        val vm = editor(trips, "mysuru")
        vm.state.first { !it.loading }
        vm.onNotes("Weekend with family")
        vm.save()
        vm.saved.first()
        assertThat(trips.trips.single().estimatedFuelCost).isEqualTo(Money(89_600))
        assertThat(trips.trips.single().notes).isEqualTo("Weekend with family")
    }

    @Test
    fun listGroupsByMonthFiltersByDateAndAddsLinkedTolls() = runTest {
        val commute = mysuru.copy(
            id = "c1",
            startUtcMs = SampleEntries.at(2026, 10, 15, hour = 18),
            endUtcMs = null,
            distanceKm = 23.1,
            purpose = TripPurpose.Commute,
            fromPlace = "Whitefield",
            toPlace = "HSR Layout",
            estimatedFuelCost = Money(15_300),
        )
        val repo = FakeTripRepository(listOf(mysuru, commute))
        val vm = TripsViewModel(
            repo,
            vehicles,
            FakeEntryRepository(expenses = listOf(toll)),
            userData,
            recorder(repo),
            autoTrips,
            files,
            estimate,
            clock,
            zone,
            SavedStateHandle(),
        )
        val months = vm.state.first { !it.loading }.months
        assertThat(months.map { it.month }).containsExactly(YearMonth.of(2026, 10)).inOrder()
        assertThat(months.single().km).isWithin(1e-9).of(169.1)
        // ₹896 + ₹230 toll + ₹153
        assertThat(months.single().cost).isEqualTo(Money(127_900))

        // The date filter (today is 16 Oct): nothing last month, so it says so and offers everything.
        vm.selectRange(TripRange.LastMonth)
        val none = vm.state.first { it.filter.range == TripRange.LastMonth }
        assertThat(none.months).isEmpty()
        assertThat(none.filteredOut).isTrue()
        // Only the commute on the 15th.
        vm.selectDays(LocalDate.of(2026, 10, 15), LocalDate.of(2026, 10, 15))
        val picked = vm.state.first { it.filter.range == TripRange.Custom }
        assertThat(picked.months.single().rows.map { it.trip.id }).containsExactly(commute.id)
        vm.selectRange(TripRange.ThisMonth)
        assertThat(vm.state.first { it.filter.range == TripRange.ThisMonth }.months.single().rows).hasSize(2)
    }

    @Test
    fun sharingAsksForTheUpiIdOnceThenSendsTheLink() = runTest {
        val vm = detail(FakeTripRepository(listOf(mysuru)))
        val loaded = vm.state.first { !it.loading }
        assertThat(loaded.split?.total).isEqualTo(Money(112_600))
        vm.onPeople(3)
        assertThat(vm.state.first { it.split?.people == 3 }.split?.share).isEqualTo(Money(37_500))

        vm.share("Bengaluru → Mysuru")
        assertThat(vm.events.first()).isEqualTo(TripDetailEvent.NeedUpi)
        assertThat(vm.saveUpiAndShare("not-an-id", "Asha", "Bengaluru → Mysuru")).isFalse()
        assertThat(vm.state.first { it.upiError }.upiError).isTrue()

        assertThat(vm.saveUpiAndShare("asha.k@okaxis", "Asha K", "Bengaluru → Mysuru")).isTrue()
        val share = vm.events.first() as TripDetailEvent.Share
        assertThat(share.link).startsWith("upi://pay?pa=asha.k%40okaxis&pn=Asha%20K&am=375.00&cu=INR")
        assertThat(userData.userData.value.upiVpa).isEqualTo("asha.k@okaxis")
    }

    @Test
    fun aloneThereIsNoLink() = runTest {
        val vm = detail(FakeTripRepository(listOf(mysuru)))
        vm.state.first { !it.loading }
        vm.onPeople(1)
        vm.state.first { it.split?.people == 1 }
        vm.share("Bengaluru → Mysuru")
        assertThat((vm.events.first() as TripDetailEvent.Share).link).isNull()
    }

    @Test
    fun gpsTripStartsRecordsAndStopsIntoTheList() = runTest {
        val repo = FakeTripRepository()
        val recorder = recorder(repo)
        val list = TripsViewModel(
            repo,
            vehicles,
            FakeEntryRepository(),
            userData,
            recorder,
            autoTrips,
            files,
            estimate,
            clock,
            zone,
            SavedStateHandle(),
        )
        list.startTrip()
        assertThat(list.events.first()).isEqualTo(TripsEvent.OpenLive)
        runCurrent()
        assertThat(list.state.first { it.recording != null }.recording?.km).isEqualTo(0.0)

        val refuels = FakeEntryRepository(refuels = SampleEntries.safariRefuels)
        val live = LiveTripViewModel(recorder, vehicles, refuels, estimate)
        source.emit((0..10).map { TrackPoint(it * 5_000L, 12.900 + it * 0.001, 77.6, 8f, 20f, 0) })
        runCurrent()
        val recording = live.state.first { (it.recording?.summary?.distanceKm ?: 0.0) > 1.0 }
        assertThat(recording.vehicleName).isEqualTo("Safari")
        assertThat(recording.estimate).isNotNull()

        live.stop()
        val finished = live.events.first() as LiveTripEvent.Finished
        val trip = repo.trips.single()
        assertThat(finished.tripId).isEqualTo(trip.id)
        assertThat(trip.status).isEqualTo(TripStatus.Done)
        assertThat(trip.distanceKm).isWithin(0.01).of(1.11)
        val after = list.state.first { it.recording == null }
        assertThat(after.months.single().rows.single().trip.id).isEqualTo(trip.id)
        assertThat(after.interrupted).isEmpty()
    }

    @Test
    fun aTripCutShortOffersFinish() = runTest {
        val cut = mysuru.copy(
            id = "cut",
            source = TripSource.Gps,
            status = TripStatus.Recording,
            endUtcMs = null,
            estimatedFuelCost = null,
        )
        val repo = FakeTripRepository(listOf(cut))
        repo.appendPoints("cut", (0..10).map { TrackPoint(it * 5_000L, 12.900 + it * 0.001, 77.6, 8f, null, 0) })
        val list = listViewModel(repo)
        val state = list.state.first { !it.loading }
        assertThat(state.interrupted.map { it.id }).containsExactly("cut")
        // Unfinished trips stay out of the weekly list until finished.
        assertThat(state.months).isEmpty()
        list.finishInterrupted("cut")
        assertThat(list.events.first()).isEqualTo(TripsEvent.OpenTrip("cut"))
        assertThat(repo.trips.single().status).isEqualTo(TripStatus.Done)
    }

    @Test
    fun automaticTripCanBeReassignedOrDiscarded() = runTest {
        val auto = mysuru.copy(id = "auto", source = TripSource.Auto, estimatedFuelCost = null)
        val repo = FakeTripRepository(listOf(auto))
        val list = listViewModel(repo)
        list.state.first { !it.loading }
        list.changeVehicle("auto", SampleVehicles.ertiga.id)
        val moved = repo.observeTrip("auto").first { it?.vehicleId == SampleVehicles.ertiga.id }!!
        assertThat(moved.vehicleId).isEqualTo(SampleVehicles.ertiga.id)
        list.notMyDrive("auto")
        assertThat(list.events.first()).isInstanceOf(TripsEvent.Deleted::class.java)
        assertThat(repo.trips).isEmpty()
    }

    @Test
    fun automaticTripsAreOfferedUntilTurnedOn() = runTest {
        val list = listViewModel(FakeTripRepository())
        assertThat(list.state.first { !it.loading }.offerAutoTrips).isTrue()
        autoTrips.setEnabled(true)
        assertThat(list.state.first { !it.offerAutoTrips }.offerAutoTrips).isFalse()
        // Behind the kill switch (CLAUDE.md rule 6): never offered.
        autoTrips.settings.value = autoTrips.settings.value.copy(available = false, enabled = false)
        assertThat(list.state.first { !it.loading }.offerAutoTrips).isFalse()
    }

    @Test
    fun routeThumbnailsAreDrawnOnceFromTheSavedRoute() = runTest {
        val repo = FakeTripRepository()
        val gps = mysuru.copy(id = "gps", source = TripSource.Gps)
        repo.finishRecording(
            gps,
            (0..20).map {
                TrackPoint(it * 5_000L, 12.97 + it * 0.002, 77.64 - it * 0.001, 8f, 12f, 0)
            },
        )
        val vm = RouteSketchViewModel(repo, Dispatchers.Unconfined)
        vm.load("gps")
        vm.load("nothing-saved")
        val sketches = vm.sketches.first { it.size == 2 }
        assertThat(requireNotNull(sketches["gps"]).size).isAtLeast(2)
        assertThat(sketches).containsEntry("nothing-saved", null)
        // Asked again, it isn't decrypted again.
        vm.load("gps")
        assertThat(vm.sketches.value["gps"]).isSameInstanceAs(sketches["gps"])
    }

    private fun TestScope.listViewModel(repo: FakeTripRepository, saved: SavedStateHandle = SavedStateHandle()) =
        TripsViewModel(
            repo,
            vehicles,
            FakeEntryRepository(),
            userData,
            recorder(repo),
            autoTrips,
            files,
            estimate,
            clock,
            zone,
            saved,
        )

    @Test
    fun aMonthFromHomeOpensTheListFilteredToIt() = runTest {
        suspend fun openedOn(month: String) =
            listViewModel(FakeTripRepository(), SavedStateHandle(mapOf("month" to month)))
                .state.first { !it.loading }.filter
        // Today is 16 Oct 2026.
        assertThat(openedOn("2026-10")).isEqualTo(TripFilter(TripRange.ThisMonth))
        assertThat(openedOn("2026-09")).isEqualTo(TripFilter(TripRange.LastMonth))
        assertThat(openedOn("2026-06"))
            .isEqualTo(TripFilter(TripRange.Custom, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)))
    }

    @Test
    fun gpsTripAsksForTheOdometerAndExportsGpx() = runTest {
        val route = liveState().recording!!.route
        val gps = mysuru.copy(
            id = "gps",
            source = TripSource.Gps,
            startOdometerKm = null,
            endOdometerKm = null,
            distanceKm = 23.4,
            recordedSeconds = 2_292,
        )
        val repo = FakeTripRepository(listOf(gps))
        repo.finishRecording(gps, route)
        val vm = detail(repo, tripId = "gps")
        val state = vm.state.first { !it.loading && it.route.isNotEmpty() }
        assertThat(state.needsOdometer).isTrue()
        // Last reading before the trip (r3, 43,690 km on 30 Sept) plus 23.4 km.
        assertThat(state.odometerHint!!).isWithin(0.01).of(43_713.4)

        assertThat(vm.saveOdometer("100")).isFalse()
        assertThat(vm.state.first { it.odometerError }.odometerError).isTrue()
        assertThat(vm.saveOdometer("43715")).isTrue()
        val saved = vm.state.first { !it.needsOdometer }.trip!!
        assertThat(saved.endOdometerKm).isEqualTo(43_715.0)
        assertThat(saved.startOdometerKm!!).isWithin(0.01).of(43_691.6)

        vm.exportGpx(Uri.parse("content://test/trip.gpx"))
        assertThat((vm.events.first() as TripDetailEvent.GpxExported).saved).isTrue()
        val gpx = written.getValue("content://test/trip.gpx")
        assertThat(gpx).contains("<name>Bengaluru → Mysuru</name>")
        assertThat(Regex("<trkseg>").findAll(gpx).count()).isEqualTo(2)
    }

    @Test
    fun theNextTripsOdometerHintStartsFromTheLastTripsReading() = runTest {
        val earlier = mysuru.copy(
            id = "earlier",
            startUtcMs = SampleEntries.at(2026, 10, 10, 8),
            endUtcMs = SampleEntries.at(2026, 10, 10, 9),
            startOdometerKm = null,
            endOdometerKm = 44_000.0,
        )
        val gps = mysuru.copy(
            id = "gps",
            source = TripSource.Gps,
            startOdometerKm = null,
            endOdometerKm = null,
            distanceKm = 23.4,
        )
        val vm = detail(FakeTripRepository(listOf(gps, earlier)), tripId = "gps")
        val state = vm.state.first { !it.loading }
        assertThat(state.odometerHint!!).isWithin(0.01).of(44_023.4)
        // Below that reading can't be right, though it's above the last fill-up's.
        assertThat(vm.saveOdometer("43900")).isFalse()
    }

    @Test
    fun rangeExportWritesOneTrackPerRecordedTrip() = runTest {
        val route = liveState().recording!!.route
        val repo = FakeTripRepository(listOf(mysuru))
        val list = listViewModel(repo)
        list.exportRange(Uri.parse("content://test/none.gpx"), ExportRange.All)
        // Manual trips have no route: nothing to write.
        assertThat(list.events.first()).isEqualTo(TripsEvent.GpxExported(saved = 0))

        val gps = mysuru.copy(id = "gps", source = TripSource.Gps, fromPlace = null, toPlace = null)
        repo.finishRecording(gps, route)
        list.exportRange(Uri.parse("content://test/all.gpx"), ExportRange.All)
        assertThat(list.events.first()).isEqualTo(TripsEvent.GpxExported(saved = 1))
        assertThat(written.getValue("content://test/all.gpx")).contains("<name>Trip 2026-10-12 07:00</name>")
    }

    @Test
    fun waitingForGpsClearsOnTheFirstFixEvenStandingStill() {
        val live = liveState()
        val active = live.recording!!
        var route by mutableStateOf(emptyList<TrackPoint>())
        compose.setContent {
            CompositionLocalProvider(LocalMapsEnabled provides false) {
                FuelwiseTheme {
                    LiveTripContent(
                        live.copy(recording = active.copy(route = route)),
                        clock.millis(),
                        TripsLinks(),
                        LiveTripActions(),
                    )
                }
            }
        }
        compose.onNodeWithText("Waiting for GPS…").assertIsDisplayed()
        // A phone that isn't moving gets one fix and no second (25 m between fixes).
        route = active.route.take(1)
        compose.onNodeWithText("Waiting for GPS…").assertDoesNotExist()
    }

    @Test fun liveLight() = capture("trip_live_light", false) {
        LiveTripContent(liveState(), clock.millis(), TripsLinks(), LiveTripActions())
    }

    @Test fun liveDark() = capture("trip_live_dark", true) {
        LiveTripContent(liveState(), clock.millis(), TripsLinks(), LiveTripActions())
    }

    @Test fun listRecordingLight() = capture("trips_list_recording_light", false) {
        TripsContent(
            listState().copy(
                recording = RecordingBanner("live", 12.4, paused = false),
                interrupted = listOf(mysuru.copy(id = "cut", status = TripStatus.Recording)),
            ),
            TripsLinks(),
            zone = zone,
        )
    }

    @Test fun detailGpsLight() = capture("trip_detail_gps_light", false) {
        TripDetailContent(
            detailState().copy(
                trip = mysuru.copy(
                    source = TripSource.Gps,
                    recordedSeconds = 9_840,
                    idleSeconds = 720,
                    maxSpeedKmh = 96.0,
                ),
                route = liveState().recording!!.route,
                needsOdometer = true,
            ),
            TripsLinks(),
            TripDetailActions(),
        )
    }

    @Test
    fun autoSetupDisclosureComesFirstAndLeadsOn() {
        var turnedOn = 0
        var oneTap = 0
        var step by mutableStateOf(SetupStep.Disclosure)
        compose.setContent {
            FuelwiseTheme {
                AutoTripSetupContent(
                    step,
                    activityRefused = false,
                    previewVehicle = "Safari",
                    SetupActions(onTurnOn = { turnedOn++ }, onOneTap = { oneTap++ }),
                )
            }
        }
        // Play's prominent disclosure names location and background (PRD §9), before any prompt.
        compose.onNodeWithText("location", substring = true).assertIsDisplayed()
        compose.onNodeWithText("background", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Turn on").performClick()
        assertThat(turnedOn).isEqualTo(1)
        step = SetupStep.Denied
        compose.onNodeWithText("Driving Safari? Tap to record this trip.").assertIsDisplayed()
        compose.onNodeWithText("Start trips with one tap instead").performClick()
        assertThat(oneTap).isEqualTo(1)
    }

    @Test fun autoDisclosureLight() = capture("auto_setup_disclosure_light", false) {
        AutoTripSetupContent(SetupStep.Disclosure, false, "Safari", SetupActions())
    }

    @Test fun autoDisclosureDark() = capture("auto_setup_disclosure_dark", true) {
        AutoTripSetupContent(SetupStep.Disclosure, false, "Safari", SetupActions())
    }

    @Test fun autoLocationLight() = capture("auto_setup_location_light", false) {
        AutoTripSetupContent(SetupStep.Location, false, "Safari", SetupActions())
    }

    @Test fun autoCarStepLight() = capture("auto_setup_car_light", false) {
        AutoTripSetupContent(
            SetupStep.Car,
            false,
            "Safari",
            SetupActions(),
            cars = listOf(
                SetupCar("safari", "Safari", CarLink("AA:BB:CC:DD:EE:FF", 3, "Safari Audio")),
                SetupCar("ertiga", "Ertiga", null),
            ),
            carStep = true,
        )
    }

    @Test fun batteryXiaomiLight() = capture("battery_saver_xiaomi_light", false) {
        androidx.compose.foundation.layout.Column {
            BatterySaverBody(app.fuelwise.core.domain.trip.PhoneBrand.Xiaomi, BatteryCheck.Blocked)
            BatterySaverButtons(BatteryCheck.Blocked, BatteryActions())
        }
    }

    @Test fun batteryPassedDark() = capture("battery_saver_passed_dark", true) {
        androidx.compose.foundation.layout.Column {
            BatterySaverBody(app.fuelwise.core.domain.trip.PhoneBrand.Samsung, BatteryCheck.Passed)
            BatterySaverButtons(BatteryCheck.Passed, BatteryActions())
        }
    }

    @Test fun autoDeniedDark() = capture("auto_setup_denied_dark", true) {
        AutoTripSetupContent(SetupStep.Denied, false, "Safari", SetupActions())
    }

    @Test fun listAutoOfferLight() = capture("trips_list_auto_offer_light", false) {
        TripsContent(listState().copy(offerAutoTrips = true), TripsLinks(), zone = zone)
    }

    @Test fun listLight() = capture("trips_list_light", false) {
        TripsContent(listState(), TripsLinks(), zone = zone, sketches = listSketches)
    }

    @Test fun listDark() = capture("trips_list_dark", true) {
        TripsContent(listState(), TripsLinks(), zone = zone, sketches = listSketches)
    }

    // Whitefield to HSR Layout, roughly: west then south-west.
    private val listSketches = mapOf(
        "c1" to RouteSketch.of(
            listOf(
                12.9698 to 77.7500,
                12.9600 to 77.7200,
                12.9550 to 77.7000,
                12.9400 to 77.6900,
                12.9300 to 77.6700,
                12.9200 to 77.6500,
                12.9116 to 77.6474,
            ).mapIndexed { i, (lat, lng) -> TrackPoint(i * 60_000L, lat, lng, 8f, 10f, 0) },
        ),
    )

    @Test fun detailLight() = capture("trip_detail_light", false) {
        TripDetailContent(detailState(), TripsLinks(), TripDetailActions())
    }

    @Test fun detailDark() = capture("trip_detail_dark", true) {
        TripDetailContent(detailState(), TripsLinks(), TripDetailActions())
    }

    @Test fun editorLight() = capture("trip_editor_light", false) {
        TripEditorContent(
            TripFormState(
                loading = false,
                vehicles = listOf(SampleVehicles.safari),
                vehicle = SampleVehicles.safari,
                startUtcMs = clock.millis(),
                startOdometer = "44320",
                endOdometer = "44466",
                purpose = TripPurpose.Business,
                fromPlace = "Bengaluru",
                toPlace = "Mysuru",
                odometerDistanceKm = 146.0,
                estimate = TripCostEstimate(
                    Money(84_439),
                    TripCostBasis.Efficiency(EnergyType.DIESEL, 9.46, 15.44, Money(8_930), isManual = false),
                ),
            ),
            TripEditorActions(),
            onClose = {},
            nowUtcMs = clock.millis(),
        )
    }

    private fun listState() = TripsUiState(
        loading = false,
        hasVehicles = true,
        months = listOf(
            TripMonthUi(
                YearMonth.of(2026, 10),
                169.1,
                Money(127_900),
                listOf(
                    TripRow(
                        mysuru.copy(
                            id = "c1",
                            source = TripSource.Gps,
                            recordedSeconds = 3_480,
                            startUtcMs = SampleEntries.at(2026, 10, 15, 18),
                            endUtcMs = SampleEntries.at(2026, 10, 15, 19),
                            distanceKm = 23.1,
                            purpose = TripPurpose.Commute,
                            fromPlace = "Whitefield",
                            toPlace = "HSR Layout",
                        ),
                        Money(15_300),
                        null,
                    ),
                    TripRow(mysuru, Money(112_600), null),
                ),
            ),
        ),
    )

    private fun detailState() = TripDetailUiState(
        loading = false,
        trip = mysuru,
        vehicle = SampleVehicles.safari,
        linked = listOf(LinkedCost(toll, FakeCategoryRepository.SYSTEM.first { it.id == toll.categoryId })),
        fuelBasis = TripCostBasis.Efficiency(EnergyType.DIESEL, 10.0, 14.6, Money(8_960), isManual = false),
        split = TripSplit(3, Money(112_600), Money(37_500)),
    )

    private fun liveState(): LiveTripUiState {
        // A bend through Koramangala, with a pause in the middle.
        val route = listOf(
            TrackPoint(0, 12.9352, 77.6245, 8f, null, 0),
            TrackPoint(60_000, 12.9300, 77.6290, 8f, null, 0),
            TrackPoint(120_000, 12.9280, 77.6380, 8f, null, 0),
            TrackPoint(400_000, 12.9220, 77.6420, 8f, null, 1),
            TrackPoint(460_000, 12.9150, 77.6440, 8f, null, 1),
        )
        return LiveTripUiState(
            loading = false,
            recording = RecordingState.Active(
                tripId = "live",
                vehicleId = "safari",
                startUtcMs = clock.millis() - 2_292_000,
                paused = false,
                summary = TrackSummary(23.4, 2_292, 300, 62.0),
                route = route,
                activeMsBefore = 0,
                activeSinceUtcMs = clock.millis() - 2_292_000,
            ),
            vehicleName = "Safari",
            estimate = Money(15_900),
        )
    }

    private fun TestScope.recorder(repo: FakeTripRepository) = TripRecorder(
        repo,
        vehicles,
        FakeEntryRepository(refuels = SampleEntries.safariRefuels),
        estimate,
        source,
        object : RecordingHost {
            override fun startForegroundRecording() = Unit
        },
        object : TripPrompts {
            override fun odometerAfterTrip(tripId: String, distanceKm: Double) = Unit

            override fun startTripPrompt() = Unit
        },
        object : FillUpCheck {
            override suspend fun afterTrip(trip: Trip, points: List<TrackPoint>) = Unit
        },
        object : TripPlaceNames {
            override fun request(all: Boolean) = Unit
        },
        clock,
        zone,
        backgroundScope,
    )

    private val source = object : TripLocationSource {
        private val batches = MutableSharedFlow<List<TrackPoint>>()

        override val hasPermission = true

        override fun fixes(lifetimeMs: Long): Flow<List<TrackPoint>> = batches

        override fun flush() = Unit

        suspend fun emit(batch: List<TrackPoint>) = batches.emit(batch)
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        // Robolectric can't run the Maps SDK: maps draw their plain fallback.
        compose.setContent {
            CompositionLocalProvider(LocalMapsEnabled provides false) { FuelwiseTheme(darkTheme = dark) { content() } }
        }
        compose.onNode(isRoot()).captureRoboImage("src/test/screenshots/$name.png")
    }
}
