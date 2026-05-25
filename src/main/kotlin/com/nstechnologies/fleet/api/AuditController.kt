package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.AuditLogResponse
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.repository.AuditLogRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/audit")
class AuditController(private val auditLogRepository: AuditLogRepository) {
    @GetMapping
    fun list(@RequestParam(required = false) companyId: Long?): List<AuditLogResponse> =
        (companyId?.let { auditLogRepository.findTop100ByCompanyIdOrderByCreatedAtDesc(it) }
            ?: auditLogRepository.findTop100ByOrderByCreatedAtDesc()).map { it.toResponse() }
}
