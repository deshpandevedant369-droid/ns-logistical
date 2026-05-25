package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Booking
import com.nstechnologies.fleet.domain.BookingStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional
import javax.persistence.LockModeType

interface BookingRepository : JpaRepository<Booking, Long> {
    fun findByStatus(status: BookingStatus): List<Booking>

    fun findByCompanyId(companyId: Long): List<Booking>

    fun findByClientId(clientId: Long): List<Booking>

    fun findByShipmentCodeIgnoreCase(shipmentCode: String): Optional<Booking>

    fun findByInvoiceNumberIgnoreCase(invoiceNumber: String): Optional<Booking>

    fun existsByShipmentCodeIgnoreCase(shipmentCode: String): Boolean

    fun existsByInvoiceNumberIgnoreCase(invoiceNumber: String): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Optional<Booking>

    fun existsByTruckIdAndStatusIn(truckId: Long, statuses: Collection<BookingStatus>): Boolean

    fun existsByDriverIdAndStatusIn(driverId: Long, statuses: Collection<BookingStatus>): Boolean
}
