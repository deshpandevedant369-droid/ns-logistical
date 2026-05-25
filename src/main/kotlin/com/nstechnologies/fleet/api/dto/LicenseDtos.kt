package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.LicenseStatus
import com.nstechnologies.fleet.domain.SubscriptionPlan
import java.time.Instant
import java.time.LocalDate
import javax.validation.constraints.FutureOrPresent
import javax.validation.constraints.Min
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull

data class CreateLicenseRequest(
    val companyId: Long? = null,

    @field:NotNull
    val plan: SubscriptionPlan = SubscriptionPlan.STARTER,

    @field:NotNull
    @field:FutureOrPresent
    val expiresOn: LocalDate,

    @field:Min(1)
    val maxUsers: Int = 3,

    @field:Min(1)
    val maxDevices: Int = 1,

    @field:Min(0)
    val offlineGraceDays: Int = 7
)

data class UpdateLicenseRequest(
    @field:NotNull
    val status: LicenseStatus,

    @field:NotNull
    val plan: SubscriptionPlan,

    @field:NotNull
    val expiresOn: LocalDate,

    @field:Min(1)
    val maxUsers: Int,

    @field:Min(1)
    val maxDevices: Int,

    @field:Min(0)
    val offlineGraceDays: Int
)

data class ValidateLicenseRequest(
    @field:NotBlank
    val licenseKey: String,

    @field:NotBlank
    val deviceId: String,

    @field:NotBlank
    val deviceName: String
)

data class LicenseResponse(
    val id: Long,
    val licenseKey: String,
    val company: CompanySummaryResponse?,
    val plan: SubscriptionPlan,
    val status: LicenseStatus,
    val expiresOn: LocalDate,
    val maxUsers: Int,
    val maxDevices: Int,
    val offlineGraceDays: Int,
    val activeDevices: Int,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class LicenseValidationResponse(
    val valid: Boolean,
    val message: String,
    val license: LicenseResponse?
)
