package com.nstechnologies.fleet.domain

import java.time.Instant
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.PrePersist
import javax.persistence.PreUpdate
import javax.persistence.Table
import javax.persistence.Version

@Entity
@Table(name = "companies")
class Company(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var name: String,

    @Column(nullable = false)
    var contactName: String,

    @Column(nullable = false)
    var phone: String,

    @Column(nullable = false)
    var email: String,

    @Column(nullable = false, length = 1000)
    var address: String,

    @Column
    var gstNumber: String? = null,

    @Column(length = 1000)
    var bankDetails: String? = null,

    @Column(length = 1000)
    var paymentDetails: String? = null,

    @Column(length = 1000)
    var logoPath: String? = null,

    @Column(unique = true)
    var loginId: String? = null,

    @Column
    var password: String? = null,

    @Column(nullable = false, columnDefinition = "integer default 0")
    var failedLoginAttempts: Int = 0,

    @Column
    var lockedUntil: Instant? = null,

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
