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
@Table(name = "trucks")
class Truck(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne
    @JoinColumn(name = "company_id")
    var company: Company? = null,

    @Column(nullable = false, unique = true)
    var registrationNumber: String,

    @Column(nullable = false, precision = 10, scale = 2)
    var capacityTons: BigDecimal,

    @Column(precision = 10, scale = 2)
    var fuelConsumptionKmPerLiter: BigDecimal = BigDecimal.ZERO,

    @Column(precision = 10, scale = 2)
    var fuelCostPerLiter: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TruckStatus = TruckStatus.AVAILABLE,

    @Column
    var insuranceExpiryDate: LocalDate? = null,

    @Column
    var fitnessExpiryDate: LocalDate? = null,

    @Column
    var permitExpiryDate: LocalDate? = null,

    @Column
    var pucExpiryDate: LocalDate? = null,

    @Column
    var roadTaxExpiryDate: LocalDate? = null,

    @Column(nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),

    @Column(nullable = false)
    var updatedAt: Instant = Instant.now(),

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
