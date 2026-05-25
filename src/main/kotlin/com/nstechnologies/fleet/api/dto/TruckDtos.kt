package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.TruckStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import javax.validation.constraints.DecimalMin
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull

data class CreateTruckRequest(
    @field:NotNull
    val companyId: Long,

    @field:NotBlank
    val registrationNumber: String,

    @field:NotNull
    @field:DecimalMin("0.01")
    val capacityTons: BigDecimal,

    @field:NotNull
    @field:DecimalMin("0.00")
    val fuelConsumptionKmPerLiter: BigDecimal,

    @field:NotNull
    @field:DecimalMin("0.00")
    val fuelCostPerLiter: BigDecimal,

    val insuranceExpiryDate: LocalDate? = null,
    val fitnessExpiryDate: LocalDate? = null,
    val permitExpiryDate: LocalDate? = null,
    val pucExpiryDate: LocalDate? = null,
    val roadTaxExpiryDate: LocalDate? = null
)

data class UpdateTruckStatusRequest(
    @field:NotNull
    val status: TruckStatus
)

data class UpdateTruckRequest(
    @field:NotBlank
    val registrationNumber: String,

    @field:NotNull
    @field:DecimalMin("0.01")
    val capacityTons: BigDecimal,

    @field:NotNull
    @field:DecimalMin("0.00")
    val fuelConsumptionKmPerLiter: BigDecimal,

    @field:NotNull
    @field:DecimalMin("0.00")
    val fuelCostPerLiter: BigDecimal,

    @field:NotNull
    val status: TruckStatus,

    val insuranceExpiryDate: LocalDate? = null,
    val fitnessExpiryDate: LocalDate? = null,
    val permitExpiryDate: LocalDate? = null,
    val pucExpiryDate: LocalDate? = null,
    val roadTaxExpiryDate: LocalDate? = null
)

data class TruckResponse(
    val id: Long,
    val company: CompanySummaryResponse?,
    val registrationNumber: String,
    val capacityTons: BigDecimal,
    val fuelConsumptionKmPerLiter: BigDecimal,
    val fuelCostPerLiter: BigDecimal,
    val status: TruckStatus,
    val insuranceExpiryDate: LocalDate?,
    val fitnessExpiryDate: LocalDate?,
    val permitExpiryDate: LocalDate?,
    val pucExpiryDate: LocalDate?,
    val roadTaxExpiryDate: LocalDate?,
    val createdAt: Instant,
    val updatedAt: Instant
)
