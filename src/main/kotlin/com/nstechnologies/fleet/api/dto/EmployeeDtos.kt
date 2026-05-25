package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.EmployeeRole
import java.time.Instant
import javax.validation.constraints.Email
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull
import javax.validation.constraints.Positive

data class CreateEmployeeRequest(
    @field:NotNull
    @field:Positive
    val companyId: Long,

    @field:NotBlank
    val fullName: String,

    @field:NotNull
    val role: EmployeeRole,

    @field:NotBlank
    val phone: String,

    @field:NotBlank
    @field:Email
    val email: String
)

data class EmployeeResponse(
    val id: Long,
    val company: CompanySummaryResponse,
    val fullName: String,
    val role: EmployeeRole,
    val phone: String,
    val email: String,
    val active: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class UpdateEmployeeRequest(
    @field:NotBlank
    val fullName: String,

    @field:NotNull
    val role: EmployeeRole,

    @field:NotBlank
    val phone: String,

    @field:NotBlank
    @field:Email
    val email: String,

    @field:NotNull
    val active: Boolean
)
