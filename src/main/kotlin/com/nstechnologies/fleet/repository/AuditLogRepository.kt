package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.AuditLog
import org.springframework.data.jpa.repository.JpaRepository

interface AuditLogRepository : JpaRepository<AuditLog, Long> {
    fun findTop100ByCompanyIdOrderByCreatedAtDesc(companyId: Long): List<AuditLog>
    fun findTop100ByOrderByCreatedAtDesc(): List<AuditLog>
}
