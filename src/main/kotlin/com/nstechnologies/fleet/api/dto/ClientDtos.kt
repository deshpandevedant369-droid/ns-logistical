package com.nstechnologies.fleet.api.dto

import java.time.Instant
import javax.validation.constraints.Email
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull
import javax.validation.constraints.Positive

data class CreateClientRequest(
    @field:NotNull
    @field:Positive
    val companyId: Long,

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
    val billingAddress: String
)

data class ClientResponse(
    val id: Long,
    val customerCode: String?,
    val company: CompanySummaryResponse?,
    val name: String,
    val contactName: String,
    val phone: String,
    val email: String,
    val billingAddress: String,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class UpdateClientRequest(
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
    val billingAddress: String
)

data class ClientSummaryResponse(
    val id: Long,
    val customerCode: String?,
    val company: CompanySummaryResponse?,
    val name: String,
    val contactName: String,
    val phone: String
)

data class CustomerDetailResponse(
    val customer: ClientResponse,
    val pastShipments: List<BookingResponse>,
    val upcomingShipments: List<BookingResponse>
)
