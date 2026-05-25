package com.nstechnologies.fleet.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.ManyToOne
import javax.persistence.PrePersist
import javax.persistence.PreUpdate
import javax.persistence.Table
import javax.persistence.Version

@Entity
@Table(name = "bookings")
class Booking(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne
    @JoinColumn(name = "company_id")
    var company: Company? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    var client: Client,

    @ManyToOne(optional = false)
    @JoinColumn(name = "truck_id", nullable = false)
    var truck: Truck,

    @ManyToOne(optional = false)
    @JoinColumn(name = "driver_id", nullable = false)
    var driver: Driver,

    @Column(nullable = false)
    var origin: String,

    @Column(nullable = false)
    var destination: String,

    @Column(nullable = false, precision = 12, scale = 2)
    var rate: BigDecimal,

    @Column(unique = true, length = 6)
    var shipmentCode: String? = null,

    @Column(unique = true)
    var invoiceNumber: String? = null,

    @Column(nullable = false, precision = 6, scale = 2, columnDefinition = "numeric(6,2) default 0")
    var gstPercent: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var taxAmount: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var amountPaid: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(255) default 'UNPAID'")
    var paymentStatus: PaymentStatus = PaymentStatus.UNPAID,

    @Column
    var paymentMode: String? = null,

    @Column
    var dueDate: LocalDate? = null,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var fuelExpense: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var tollExpense: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var driverAllowance: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var loadingExpense: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var maintenanceExpense: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0")
    var miscellaneousExpense: BigDecimal = BigDecimal.ZERO,

    @Column(length = 1000)
    var deliveryNotes: String? = null,

    @Column
    var receiverName: String? = null,

    @Column
    var receiverPhone: String? = null,

    @Column
    var podFileName: String? = null,

    @Column
    var podUploadedAt: Instant? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: BookingStatus = BookingStatus.BOOKED,

    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    var updatedAt: Instant = Instant.now(),

    @Column
    var deliveredAt: Instant? = null,

    @Version
    var version: Long? = null
) {
    @PrePersist
    fun onCreate() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}
