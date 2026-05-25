package com.nstechnologies.fleet.api.dto

import java.time.Instant
import javax.validation.constraints.NotBlank

data class AdminLoginRequest(
    @field:NotBlank
    val email: String,

    @field:NotBlank
    val password: String,

    val otp: String? = null
)

data class AdminLoginResponse(
    val token: String,
    val expiresAt: Instant
)

data class AdminChangePasswordRequest(
    @field:NotBlank
    val currentPassword: String,

    @field:NotBlank
    val newPassword: String
)
