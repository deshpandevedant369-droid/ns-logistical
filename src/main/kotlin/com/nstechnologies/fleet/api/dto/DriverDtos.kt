package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.DriverAvailability
import java.time.Instant
import java.time.LocalDate
import javax.validation.constraints.Future
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull

data class CreateDriverRequest(
    @field:NotNull
    val companyId: Long,

    @field:NotBlank
    val fullName: String,

    @field:NotBlank
    val licenseNumber: String,

    @field:NotNull
    @field:Future
    val licenseExpiryDate: LocalDate,

    @field:NotBlank
    val phone: String,

    val assignedTruckId: Long? = null
)

data class UpdateDriverAvailabilityRequest(
    @field:NotNull
    val availability: DriverAvailability
)

data class UpdateDriverRequest(
    @field:NotBlank
    val fullName: String,

    @field:NotBlank
    val licenseNumber: String,

    @field:NotNull
    @field:Future
    val licenseExpiryDate: LocalDate,

    @field:NotBlank
    val phone: String,

    @field:NotNull
    val availability: DriverAvailability,

    val assignedTruckId: Long? = null
)

data class DriverResponse(
    val id: Long,
    val company: CompanySummaryResponse?,
    val assignedTruck: TruckResponse?,
    val fullName: String,
    val licenseNumber: String,
    val licenseExpiryDate: LocalDate,
    val phone: String,
    val availability: DriverAvailability,
    val createdAt: Instant,
    val updatedAt: Instant
)
