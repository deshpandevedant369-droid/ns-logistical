package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CustomerRevenueResponse
import com.nstechnologies.fleet.api.dto.DashboardReportResponse
import com.nstechnologies.fleet.api.dto.SearchResultResponse
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.domain.TruckStatus
import com.nstechnologies.fleet.repository.BookingRepository
import com.nstechnologies.fleet.repository.ClientRepository
import com.nstechnologies.fleet.repository.DriverRepository
import com.nstechnologies.fleet.repository.TruckRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.math.RoundingMode

@RestController
@RequestMapping("/api")
class SearchController(
    private val bookingRepository: BookingRepository,
    private val clientRepository: ClientRepository,
    private val truckRepository: TruckRepository,
    private val driverRepository: DriverRepository
) {
    @GetMapping("/search")
    fun search(
        @RequestParam companyId: Long,
        @RequestParam q: String
    ): List<SearchResultResponse> {
        val query = q.trim()
        if (query.length < 2) return emptyList()
        val bookings = bookingRepository.findByCompanyId(companyId)
        val clients = clientRepository.findByCompanyId(companyId)
        val trucks = truckRepository.findByCompanyId(companyId)
        val drivers = driverRepository.findByCompanyId(companyId)

        val results = mutableListOf<SearchResultResponse>()
        bookings.filter {
            contains(it.shipmentCode, query) ||
                contains(it.invoiceNumber, query) ||
                contains(it.client.name, query) ||
                contains(it.origin, query) ||
                contains(it.destination, query)
        }.take(10).forEach {
            results += SearchResultResponse(
                type = "SHIPMENT",
                code = it.shipmentCode,
                title = "${it.origin} to ${it.destination}",
                subtitle = "${it.client.name} | ${it.invoiceNumber ?: "No invoice"} | ${it.status}",
                booking = it.toResponse()
            )
        }
        clients.filter {
            contains(it.customerCode, query) || contains(it.name, query) || contains(it.phone, query) || contains(it.email, query)
        }.take(10).forEach {
            results += SearchResultResponse(
                type = "CUSTOMER",
                code = it.customerCode,
                title = it.name,
                subtitle = "${it.contactName} | ${it.phone}",
                customer = it.toResponse()
            )
        }
        trucks.filter { contains(it.registrationNumber, query) }.take(10).forEach {
            results += SearchResultResponse(
                type = "TRUCK",
                code = it.registrationNumber,
                title = it.registrationNumber,
                subtitle = "${it.capacityTons} tons | ${it.status}",
                truck = it.toResponse()
            )
        }
        drivers.filter { contains(it.fullName, query) || contains(it.licenseNumber, query) }.take(10).forEach {
            results += SearchResultResponse(
                type = "DRIVER",
                code = it.licenseNumber,
                title = it.fullName,
                subtitle = "${it.licenseNumber} | ${it.availability}",
                driver = it.toResponse()
            )
        }
        return results.take(25)
    }

    @GetMapping("/reports/dashboard")
    fun dashboard(@RequestParam companyId: Long): DashboardReportResponse {
        val bookings = bookingRepository.findByCompanyId(companyId)
        val trucks = truckRepository.findByCompanyId(companyId)
        val drivers = driverRepository.findByCompanyId(companyId)
        val active = bookings.count { it.status == BookingStatus.BOOKED || it.status == BookingStatus.IN_TRANSIT }
        val revenue = bookings.fold(BigDecimal.ZERO) { total, booking -> total + booking.rate + booking.taxAmount }
        val expenses = bookings.fold(BigDecimal.ZERO) { total, booking ->
            total + booking.fuelExpense + booking.tollExpense + booking.driverAllowance + booking.loadingExpense + booking.maintenanceExpense + booking.miscellaneousExpense
        }
        val pending = bookings.fold(BigDecimal.ZERO) { total, booking -> total + ((booking.rate + booking.taxAmount) - booking.amountPaid) }
        val topCustomers = bookings
            .groupBy { it.client.name }
            .map { (name, customerBookings) ->
                CustomerRevenueResponse(
                    customerName = name,
                    amount = customerBookings.fold(BigDecimal.ZERO) { total, booking -> total + booking.rate + booking.taxAmount }
                )
            }
            .sortedByDescending { it.amount }
            .take(5)

        return DashboardReportResponse(
            monthlyRevenue = revenue,
            activeDeliveries = active,
            pendingPayments = pending,
            availableTrucks = trucks.count { it.status == TruckStatus.AVAILABLE },
            profitLoss = revenue - expenses,
            driverUtilizationPercent = percent(drivers.count { it.availability.name == "ON_TRIP" }, drivers.size),
            truckUtilizationPercent = percent(trucks.count { it.status == TruckStatus.ON_TRIP }, trucks.size),
            topCustomers = topCustomers
        )
    }

    private fun contains(value: String?, query: String): Boolean =
        value?.contains(query, ignoreCase = true) == true

    private fun percent(value: Int, total: Int): BigDecimal =
        if (total == 0) BigDecimal.ZERO else BigDecimal(value * 100).divide(BigDecimal(total), 2, RoundingMode.HALF_UP)
}
