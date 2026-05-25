package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateBookingRequest
import com.nstechnologies.fleet.api.dto.CreateClientRequest
import com.nstechnologies.fleet.api.dto.CreateCompanyRequest
import com.nstechnologies.fleet.api.dto.CreateDriverRequest
import com.nstechnologies.fleet.api.dto.CreateTruckRequest
import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.domain.DriverAvailability
import com.nstechnologies.fleet.domain.TruckStatus
import com.nstechnologies.fleet.repository.DriverRepository
import com.nstechnologies.fleet.repository.TruckRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import java.time.LocalDate

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceTest @Autowired constructor(
    private val bookingService: BookingService,
    private val companyService: CompanyService,
    private val clientService: ClientService,
    private val truckService: TruckService,
    private val driverService: DriverService,
    private val truckRepository: TruckRepository,
    private val driverRepository: DriverRepository
) {
    @Test
    fun `creating a booking locks truck and driver`() {
        val ids = createResources()

        val booking = bookingService.create(
            CreateBookingRequest(
                clientId = ids.clientId,
                truckId = ids.truckId,
                driverId = ids.driverId,
                origin = "Mumbai",
                destination = "Pune",
                rate = BigDecimal("18000.00")
            )
        )

        val truck = truckRepository.findById(ids.truckId).orElseThrow { IllegalStateException("Truck missing") }
        val driver = driverRepository.findById(ids.driverId).orElseThrow { IllegalStateException("Driver missing") }
        assertThat(booking.status).isEqualTo(BookingStatus.BOOKED)
        assertThat(truck.status).isEqualTo(TruckStatus.ON_TRIP)
        assertThat(driver.availability).isEqualTo(DriverAvailability.ON_TRIP)
    }

    @Test
    fun `delivering a booking releases truck and driver`() {
        val ids = createResources()
        val booking = bookingService.create(
            CreateBookingRequest(
                clientId = ids.clientId,
                truckId = ids.truckId,
                driverId = ids.driverId,
                origin = "Bengaluru",
                destination = "Chennai",
                rate = BigDecimal("24000.00")
            )
        )

        bookingService.updateStatus(requireNotNull(booking.id), BookingStatus.DELIVERED)

        val truck = truckRepository.findById(ids.truckId).orElseThrow { IllegalStateException("Truck missing") }
        val driver = driverRepository.findById(ids.driverId).orElseThrow { IllegalStateException("Driver missing") }
        assertThat(truck.status).isEqualTo(TruckStatus.AVAILABLE)
        assertThat(driver.availability).isEqualTo(DriverAvailability.AVAILABLE)
    }

    @Test
    fun `active truck and driver cannot be double booked`() {
        val ids = createResources()
        val request = CreateBookingRequest(
            clientId = ids.clientId,
            truckId = ids.truckId,
            driverId = ids.driverId,
            origin = "Delhi",
            destination = "Jaipur",
            rate = BigDecimal("12500.00")
        )
        bookingService.create(request)

        assertThrows(ResourceConflictException::class.java) {
            bookingService.create(request.copy(destination = "Agra"))
        }
    }

    @Test
    fun `terminal booking status cannot be reopened`() {
        val ids = createResources()
        val booking = bookingService.create(
            CreateBookingRequest(
                clientId = ids.clientId,
                truckId = ids.truckId,
                driverId = ids.driverId,
                origin = "Hyderabad",
                destination = "Vijayawada",
                rate = BigDecimal("16000.00")
            )
        )
        val bookingId = requireNotNull(booking.id)
        bookingService.updateStatus(bookingId, BookingStatus.DELIVERED)

        assertThrows(InvalidStatusTransitionException::class.java) {
            bookingService.updateStatus(bookingId, BookingStatus.IN_TRANSIT)
        }
    }

    private fun createResources(): ResourceIds {
        val suffix = System.nanoTime().toString()
        val company = createCompany(suffix)
        val companyId = requireNotNull(company.id)
        val client = clientService.create(
            CreateClientRequest(
                companyId = companyId,
                name = "Client $suffix",
                contactName = "Dispatch Lead",
                phone = "9999999999",
                email = "client$suffix@example.com",
                billingAddress = "Billing address $suffix"
            )
        )
        val truck = truckService.create(
            CreateTruckRequest(
                companyId = companyId,
                registrationNumber = "MH12AB$suffix".takeLast(12),
                capacityTons = BigDecimal("18.50"),
                fuelConsumptionKmPerLiter = BigDecimal("4.50"),
                fuelCostPerLiter = BigDecimal("96.00")
            )
        )
        val driver = driverService.create(
            CreateDriverRequest(
                companyId = companyId,
                fullName = "Driver $suffix",
                licenseNumber = "DL$suffix",
                licenseExpiryDate = LocalDate.now().plusYears(3),
                phone = "8888888888"
            )
        )
        return ResourceIds(
            companyId = companyId,
            clientId = requireNotNull(client.id),
            truckId = requireNotNull(truck.id),
            driverId = requireNotNull(driver.id)
        )
    }

    private fun createCompany(suffix: String) =
        companyService.create(
            CreateCompanyRequest(
                name = "Fleet Company $suffix",
                contactName = "Owner $suffix",
                phone = "7777777777",
                email = "company$suffix@example.com",
                address = "Company address $suffix",
                loginId = "company$suffix",
                password = "pass$suffix"
            )
        )

    private data class ResourceIds(
        val companyId: Long,
        val clientId: Long,
        val truckId: Long,
        val driverId: Long
    )
}
