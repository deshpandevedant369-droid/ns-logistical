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
@Table(name = "audit_logs")
class AuditLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    var company: Company? = null,

    @Column(nullable = false)
    var action: String,

    @Column(nullable = false)
    var method: String,

    @Column(nullable = false, length = 1000)
    var path: String,

    @Column(nullable = false)
    var status: Int,

    @Column(nullable = false)
    var actor: String = "system",

    @Column(nullable = false)
    var createdAt: Instant = Instant.now()
)
