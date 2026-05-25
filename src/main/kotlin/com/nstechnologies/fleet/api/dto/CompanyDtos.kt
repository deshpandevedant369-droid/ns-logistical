package com.nstechnologies.fleet.api.dto

import java.time.Instant
import javax.validation.constraints.Email
import javax.validation.constraints.NotBlank

data class CreateCompanyRequest(
    @field:NotBlank
    val name: String,

    @field:NotBlank
    val contactName: String,

    @field:NotBlank
    val phone: String,

    @field:NotBlank
    @field:Email
    val email: String,

    @field:NotBlank
    val address: String,

    val gstNumber: String? = null,
    val bankDetails: String? = null,
    val paymentDetails: String? = null,
    val logoPath: String? = null,

    @field:NotBlank
    val loginId: String,

    @field:NotBlank
    val password: String
)

data class LoginRequest(
    @field:NotBlank
    val loginId: String,

    @field:NotBlank
    val password: String,

    val licenseKey: String? = null,
    val deviceId: String? = null,
    val deviceName: String? = null
)

data class LoginResponse(
    val company: CompanyResponse,
    val token: String,
    val expiresAt: Instant,
    val license: LicenseResponse? = null
)

data class ChangePasswordRequest(
    @field:NotBlank
    val currentPassword: String,

    @field:NotBlank
    val newPassword: String
)

data class ResetPasswordRequest(
    @field:NotBlank
    val loginId: String,

    @field:NotBlank
    val email: String,

    @field:NotBlank
    val newPassword: String
)

data class ActivateLicenseRequest(
    @field:NotBlank
    val licenseKey: String,

    val deviceId: String? = null,
    val deviceName: String? = null
)

data class CompanyResponse(
    val id: Long,
    val name: String,
    val contactName: String,
    val phone: String,
    val email: String,
    val address: String,
    val gstNumber: String?,
    val bankDetails: String?,
    val paymentDetails: String?,
    val logoPath: String?,
    val loginId: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class CompanySummaryResponse(
    val id: Long,
    val name: String
)

data class CompanyOverviewResponse(
    val company: CompanyResponse,
    val employees: List<EmployeeResponse>,
    val trucks: List<TruckResponse>,
    val drivers: List<DriverResponse>,
    val clients: List<ClientResponse>,
    val deliveries: List<BookingResponse>
)
