package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.BookingResponse
import com.nstechnologies.fleet.api.dto.CreateBookingRequest
import com.nstechnologies.fleet.api.dto.CustomerLedgerResponse
import com.nstechnologies.fleet.api.dto.UpdateBookingStatusRequest
import com.nstechnologies.fleet.api.dto.UpdateBillingRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.service.BookingService
import org.springframework.http.ResponseEntity
import org.springframework.beans.factory.annotation.Value
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.multipart.MultipartFile
import java.net.URI
import javax.validation.Valid

@RestController
@RequestMapping("/api/bookings")
class BookingController(
    private val bookingService: BookingService,
    @Value("\${APP_DATA_DIR:}") private val appDataDir: String?
) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateBookingRequest): ResponseEntity<BookingResponse> {
        val booking = bookingService.create(request)
        return ResponseEntity.created(URI.create("/api/bookings/${booking.id}"))
            .body(booking.toResponse())
    }

    @GetMapping
    fun list(
        @RequestParam(required = false) companyId: Long?,
        @RequestParam(required = false) status: BookingStatus?
    ): List<BookingResponse> =
        bookingService.list(companyId, status).map { it.toResponse() }

    @GetMapping("/search/{shipmentCode}")
    fun search(@PathVariable shipmentCode: String): BookingResponse =
        bookingService.findByShipmentCode(shipmentCode).toResponse()

    @GetMapping("/ledger/{clientId}")
    fun ledger(@PathVariable clientId: Long): CustomerLedgerResponse =
        bookingService.ledgerForClient(clientId)

    @PutMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateBookingStatusRequest
    ): BookingResponse = bookingService.updateStatus(
        id = id,
        newStatus = request.status,
        receiverName = request.receiverName,
        receiverPhone = request.receiverPhone,
        deliveryNotes = request.deliveryNotes,
        podFileName = request.podFileName
    ).toResponse()

    @PutMapping("/{id}/billing")
    fun updateBilling(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateBillingRequest
    ): BookingResponse = bookingService.updateBilling(id, request).toResponse()

    @PostMapping("/{id}/pod")
    fun uploadPod(
        @PathVariable id: Long,
        @RequestPart("file") file: MultipartFile
    ): BookingResponse = bookingService.uploadPod(id, file, appDataDir?.takeIf { it.isNotBlank() }).toResponse()
}
