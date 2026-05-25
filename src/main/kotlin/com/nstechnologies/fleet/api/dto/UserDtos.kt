package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.UserRole
import java.time.Instant
import javax.validation.constraints.Email
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull

data class CreateUserRequest(
    @field:NotBlank
    val fullName: String,

    @field:NotBlank
    @field:Email
    val email: String,

    @field:NotBlank
    val password: String,

    @field:NotNull
    val role: UserRole
)

data class UpdateUserRequest(
    @field:NotBlank
    val fullName: String,

    @field:NotNull
    val role: UserRole,

    @field:NotNull
    val active: Boolean
)

data class UserResponse(
    val id: Long,
    val company: CompanySummaryResponse,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val active: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant
)
