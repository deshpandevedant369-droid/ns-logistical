package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateBookingRequest
import com.nstechnologies.fleet.api.dto.CustomerLedgerResponse
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.Booking
import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.domain.DriverAvailability
import com.nstechnologies.fleet.domain.TruckStatus
import com.nstechnologies.fleet.repository.BookingRepository
import com.nstechnologies.fleet.repository.ClientRepository
import com.nstechnologies.fleet.repository.DriverRepository
import com.nstechnologies.fleet.repository.TruckRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.file.Files
import java.nio.file.Path
import org.springframework.web.multipart.MultipartFile
import kotlin.random.Random

@Service
class BookingService(
    private val bookingRepository: BookingRepository,
    private val clientRepository: ClientRepository,
    private val truckRepository: TruckRepository,
    private val driverRepository: DriverRepository
) {
    private val activeStatuses = setOf(BookingStatus.BOOKED, BookingStatus.IN_TRANSIT)
    private val shipmentCodeCharacters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    @Transactional
    fun create(request: CreateBookingRequest): Booking {
        val client = clientRepository.findById(request.clientId)
            .orElseThrow { NotFoundException("Client ${request.clientId} was not found") }
        val truck = truckRepository.findByIdForUpdate(request.truckId)
            .orElseThrow { NotFoundException("Truck ${request.truckId} was not found") }
        val driver = driverRepository.findByIdForUpdate(request.driverId)
            .orElseThrow { NotFoundException("Driver ${request.driverId} was not found") }

        if (truck.status != TruckStatus.AVAILABLE) {
            throw ResourceConflictException("Truck ${truck.id} is ${truck.status} and cannot be booked")
        }
        if (driver.availability != DriverAvailability.AVAILABLE) {
            throw ResourceConflictException("Driver ${driver.id} is ${driver.availability} and cannot be booked")
        }
        val companyId = client.company?.id
            ?: throw ResourceConflictException("Client ${client.id} is not assigned to a company")
        if (truck.company?.id != companyId) {
            throw ResourceConflictException("Truck ${truck.id} does not belong to client company $companyId")
        }
        if (driver.company?.id != companyId) {
            throw ResourceConflictException("Driver ${driver.id} does not belong to client company $companyId")
        }
        if (bookingRepository.existsByTruckIdAndStatusIn(requireNotNull(truck.id), activeStatuses)) {
            throw ResourceConflictException("Truck ${truck.id} already has an active booking")
        }
        if (bookingRepository.existsByDriverIdAndStatusIn(requireNotNull(driver.id), activeStatuses)) {
            throw ResourceConflictException("Driver ${driver.id} already has an active booking")
        }

        truck.status = TruckStatus.ON_TRIP
        driver.availability = DriverAvailability.ON_TRIP

        return bookingRepository.save(
            Booking(
                company = client.company,
                client = client,
                truck = truck,
                driver = driver,
                origin = request.origin.trim(),
                destination = request.destination.trim(),
                rate = request.rate,
                shipmentCode = generateShipmentCode(),
                invoiceNumber = generateInvoiceNumber(),
                gstPercent = request.gstPercent,
                taxAmount = calculateTax(request.rate, request.gstPercent),
                dueDate = request.dueDate ?: LocalDate.now().plusDays(15),
                fuelExpense = request.fuelExpense,
                tollExpense = request.tollExpense,
                driverAllowance = request.driverAllowance,
                loadingExpense = request.loadingExpense,
                maintenanceExpense = request.maintenanceExpense,
                miscellaneousExpense = request.miscellaneousExpense,
                status = BookingStatus.BOOKED
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(companyId: Long?, status: BookingStatus?): List<Booking> {
        val bookings = companyId?.let { bookingRepository.findByCompanyId(it) } ?: bookingRepository.findAll()
        return status?.let { selectedStatus -> bookings.filter { it.status == selectedStatus } } ?: bookings
    }

    @Transactional(readOnly = true)
    fun findByShipmentCode(code: String): Booking =
        bookingRepository.findByShipmentCodeIgnoreCase(code.trim())
            .orElseThrow { NotFoundException("Shipment ${code.trim()} was not found") }

    @Transactional(readOnly = true)
    fun ledgerForClient(clientId: Long): CustomerLedgerResponse {
        val client = clientRepository.findById(clientId)
            .orElseThrow { NotFoundException("Client $clientId was not found") }
        val shipments = bookingRepository.findByClientId(clientId)
        val totalBilled = shipments.fold(BigDecimal.ZERO) { total, booking -> total + booking.rate + booking.taxAmount }
        val totalPaid = shipments.fold(BigDecimal.ZERO) { total, booking -> total + booking.amountPaid }
        return CustomerLedgerResponse(
            customer = client.toResponse(),
            shipments = shipments.map { it.toResponse() },
            totalBilled = totalBilled,
            totalPaid = totalPaid,
            outstandingBalance = totalBilled - totalPaid
        )
    }

    @Transactional
    fun updateStatus(
        id: Long,
        newStatus: BookingStatus,
        receiverName: String? = null,
        receiverPhone: String? = null,
        deliveryNotes: String? = null,
        podFileName: String? = null
    ): Booking {
        val booking = bookingRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Booking $id was not found") }

        if (booking.status == newStatus) {
            return booking
        }

        validateTransition(booking.status, newStatus)
        booking.status = newStatus

        when (newStatus) {
            BookingStatus.DELIVERED -> {
                booking.deliveredAt = Instant.now()
                booking.receiverName = receiverName?.trim()?.takeIf { it.isNotBlank() } ?: booking.receiverName
                booking.receiverPhone = receiverPhone?.trim()?.takeIf { it.isNotBlank() } ?: booking.receiverPhone
                booking.deliveryNotes = deliveryNotes?.trim()?.takeIf { it.isNotBlank() } ?: booking.deliveryNotes
                booking.podFileName = podFileName?.trim()?.takeIf { it.isNotBlank() } ?: booking.podFileName
                if (!booking.podFileName.isNullOrBlank()) {
                    booking.podUploadedAt = Instant.now()
                }
                releaseResources(booking)
            }
            BookingStatus.CANCELLED -> releaseResources(booking)
            BookingStatus.BOOKED,
            BookingStatus.IN_TRANSIT -> lockResources(booking)
        }

        return booking
    }

    @Transactional
    fun updateBilling(id: Long, request: com.nstechnologies.fleet.api.dto.UpdateBillingRequest): Booking {
        val booking = bookingRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Booking $id was not found") }
        booking.gstPercent = request.gstPercent
        booking.taxAmount = calculateTax(booking.rate, request.gstPercent)
        booking.amountPaid = request.amountPaid
        booking.paymentStatus = request.paymentStatus
        booking.paymentMode = request.paymentMode?.trim()?.takeIf { it.isNotBlank() }
        booking.dueDate = request.dueDate
        booking.fuelExpense = request.fuelExpense
        booking.tollExpense = request.tollExpense
        booking.driverAllowance = request.driverAllowance
        booking.loadingExpense = request.loadingExpense
        booking.maintenanceExpense = request.maintenanceExpense
        booking.miscellaneousExpense = request.miscellaneousExpense
        return booking
    }

    @Transactional
    fun uploadPod(id: Long, file: MultipartFile, appDataDir: String?): Booking {
        val booking = bookingRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Booking $id was not found") }
        if (file.isEmpty) {
            throw ResourceConflictException("POD file is empty")
        }
        val safeName = file.originalFilename?.replace(Regex("[^A-Za-z0-9._-]"), "_") ?: "pod-file"
        val baseDir = Path.of(appDataDir ?: "data", "pod")
        Files.createDirectories(baseDir)
        val fileName = "${booking.shipmentCode ?: booking.id}-$safeName"
        Files.copy(file.inputStream, baseDir.resolve(fileName), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        booking.podFileName = fileName
        booking.podUploadedAt = Instant.now()
        return booking
    }

    private fun validateTransition(current: BookingStatus, next: BookingStatus) {
        val allowed = when (current) {
            BookingStatus.BOOKED -> setOf(BookingStatus.IN_TRANSIT, BookingStatus.DELIVERED, BookingStatus.CANCELLED)
            BookingStatus.IN_TRANSIT -> setOf(BookingStatus.DELIVERED, BookingStatus.CANCELLED)
            BookingStatus.DELIVERED -> emptySet()
            BookingStatus.CANCELLED -> emptySet()
        }
        if (next !in allowed) {
            throw InvalidStatusTransitionException("Cannot move booking from $current to $next")
        }
    }

    private fun lockResources(booking: Booking) {
        booking.truck.status = TruckStatus.ON_TRIP
        booking.driver.availability = DriverAvailability.ON_TRIP
    }

    private fun releaseResources(booking: Booking) {
        booking.truck.status = TruckStatus.AVAILABLE
        booking.driver.availability = DriverAvailability.AVAILABLE
    }

    private fun generateShipmentCode(): String {
        repeat(30) {
            val code = (1..6)
                .map { shipmentCodeCharacters[Random.nextInt(shipmentCodeCharacters.length)] }
                .joinToString("")
            if (!bookingRepository.existsByShipmentCodeIgnoreCase(code)) {
                return code
            }
        }
        throw ResourceConflictException("Could not generate a unique shipment code")
    }

    private fun generateInvoiceNumber(): String {
        repeat(30) {
            val code = "INV-" + (1..6)
                .map { shipmentCodeCharacters[Random.nextInt(shipmentCodeCharacters.length)] }
                .joinToString("")
            if (!bookingRepository.existsByInvoiceNumberIgnoreCase(code)) {
                return code
            }
        }
        throw ResourceConflictException("Could not generate a unique invoice number")
    }

    private fun calculateTax(rate: BigDecimal, gstPercent: BigDecimal): BigDecimal =
        rate.multiply(gstPercent).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
}
