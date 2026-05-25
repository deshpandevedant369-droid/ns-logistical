package com.nstechnologies.fleet.api.dto

import java.time.Instant

data class AuditLogResponse(
    val id: Long,
    val company: CompanySummaryResponse?,
    val action: String,
    val method: String,
    val path: String,
    val status: Int,
    val actor: String,
    val createdAt: Instant
)

data class BackupStatusResponse(
    val mode: String,
    val lastBackupFile: String?,
    val lastBackupAt: Instant?,
    val message: String
)

data class BackupResponse(
    val fileName: String,
    val createdAt: Instant,
    val message: String
)

data class BackupFileResponse(
    val fileName: String,
    val createdAt: Instant,
    val sizeBytes: Long
)

data class CustomerLedgerResponse(
    val customer: ClientResponse,
    val shipments: List<BookingResponse>,
    val totalBilled: java.math.BigDecimal,
    val totalPaid: java.math.BigDecimal,
    val outstandingBalance: java.math.BigDecimal
)
