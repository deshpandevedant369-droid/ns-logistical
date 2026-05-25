package com.nstechnologies.fleet.domain

import java.time.Instant
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.FetchType
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.ManyToOne
import javax.persistence.Table

@Entity
@Table(name = "license_activations")
class LicenseActivation(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "license_id", nullable = false)
    var license: SoftwareLicense,

    @Column(nullable = false)
    var deviceId: String,

    @Column(nullable = false)
    var deviceName: String,

    @Column(nullable = false)
    var activatedAt: Instant = Instant.now(),

    @Column(nullable = false)
    var lastSeenAt: Instant = Instant.now()
)
