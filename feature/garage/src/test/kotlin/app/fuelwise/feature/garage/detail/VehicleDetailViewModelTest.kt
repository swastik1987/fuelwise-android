package app.fuelwise.feature.garage.detail

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fuelwise.core.domain.engine.ComputeConsumption
import app.fuelwise.core.testing.FakeEntryRepository
import app.fuelwise.core.testing.FakeTripRepository
import app.fuelwise.core.testing.FakeVehiclePhotoRepository
import app.fuelwise.core.testing.FakeVehicleRepository
import app.fuelwise.core.testing.MainDispatcherRule
import app.fuelwise.core.testing.SampleEntries
import app.fuelwise.core.testing.SampleVehicles
import app.fuelwise.feature.garage.photo.VehiclePhotoLoader
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class VehicleDetailViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val vehicles = FakeVehicleRepository(listOf(SampleVehicles.safari))
    private val viewModel = VehicleDetailViewModel(
        SavedStateHandle(mapOf("vehicleId" to "safari")),
        vehicles,
        FakeEntryRepository(refuels = SampleEntries.safariRefuels),
        FakeTripRepository(),
        ComputeConsumption(),
        VehiclePhotoLoader(FakeVehiclePhotoRepository(), main.dispatcher),
    )

    @Test
    fun theOdometerIsTheLastOneTypedNotTheOneItWasAddedWith() = runTest {
        val ready = viewModel.uiState.first { it is VehicleDetailUiState.Ready } as VehicleDetailUiState.Ready
        assertThat(ready.odometerKm).isEqualTo(44_310.0)
        assertThat(ready.kmPerUnit!!).isWithin(0.1).of(15.4)
    }

    @Test
    fun deleteConfirmationNeedsTheVehicleName() {
        val safari = SampleVehicles.safari
        assertThat(viewModel.confirmationMatches("", safari)).isFalse()
        assertThat(viewModel.confirmationMatches("Safar", safari)).isFalse()
        assertThat(viewModel.confirmationMatches(" safari ", safari)).isTrue()
    }

    @Test
    fun archiveTogglesAndHidesFromTheSwitcher() = runTest {
        viewModel.setArchived(true)
        assertThat(vehicles.observeVehicle("safari").first()!!.isArchived).isTrue()
        assertThat(vehicles.observeVehicles().first()).isEmpty()
        viewModel.setArchived(false)
        assertThat(vehicles.observeVehicles().first()).hasSize(1)
    }
}
