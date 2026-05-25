package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.domain.PaymentStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import javax.validation.constraints.DecimalMin
import javax.validation.constraints.NotBlank
import javax.validation.constraints.NotNull
import javax.validation.constraints.Positive

data class CreateBookingRequest(
    @field:NotNull
    @field:Positive
    val clientId: Long,

    @field:NotNull
    @field:Positive
    val truckId: Long,

    @field:NotNull
    @field:Positive
    val driverId: Long,

    @field:NotBlank
    val origin: String,

    @field:NotBlank
    val destination: String,

    @field:NotNull
    @field:DecimalMin("0.01")
    val rate: BigDecimal,

    val gstPercent: BigDecimal = BigDecimal.ZERO,
    val dueDate: LocalDate? = null,
    val fuelExpense: BigDecimal = BigDecimal.ZERO,
    val tollExpense: BigDecimal = BigDecimal.ZERO,
    val driverAllowance: BigDecimal = BigDecimal.ZERO,
    val loadingExpense: BigDecimal = BigDecimal.ZERO,
    val maintenanceExpense: BigDecimal = BigDecimal.ZERO,
    val miscellaneousExpense: BigDecimal = BigDecimal.ZERO
)

data class UpdateBookingStatusRequest(
    @field:NotNull
    val status: BookingStatus,
    val receiverName: String? = null,
    val receiverPhone: String? = null,
    val deliveryNotes: String? = null,
    val podFileName: String? = null
)

data class UpdateBillingRequest(
    val gstPercent: BigDecimal = BigDecimal.ZERO,
    val amountPaid: BigDecimal = BigDecimal.ZERO,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val paymentMode: String? = null,
    val dueDate: LocalDate? = null,
    val fuelExpense: BigDecimal = BigDecimal.ZERO,
    val tollExpense: BigDecimal = BigDecimal.ZERO,
    val driverAllowance: BigDecimal = BigDecimal.ZERO,
    val loadingExpense: BigDecimal = BigDecimal.ZERO,
    val maintenanceExpense: BigDecimal = BigDecimal.ZERO,
    val miscellaneousExpense: BigDecimal = BigDecimal.ZERO
)

data class BookingResponse(
    val id: Long,
    val shipmentCode: String?,
    val company: CompanySummaryResponse?,
    val client: ClientSummaryResponse,
    val truck: TruckResponse,
    val driver: DriverResponse,
    val origin: String,
    val destination: String,
    val rate: BigDecimal,
    val invoiceNumber: String?,
    val gstPercent: BigDecimal,
    val taxAmount: BigDecimal,
    val invoiceTotal: BigDecimal,
    val amountPaid: BigDecimal,
    val outstandingBalance: BigDecimal,
    val paymentStatus: PaymentStatus,
    val paymentMode: String?,
    val dueDate: LocalDate?,
    val fuelExpense: BigDecimal,
    val tollExpense: BigDecimal,
    val driverAllowance: BigDecimal,
    val loadingExpense: BigDecimal,
    val maintenanceExpense: BigDecimal,
    val miscellaneousExpense: BigDecimal,
    val totalExpense: BigDecimal,
    val profit: BigDecimal,
    val receiverName: String?,
    val receiverPhone: String?,
    val deliveryNotes: String?,
    val podFileName: String?,
    val podUploadedAt: Instant?,
    val status: BookingStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deliveredAt: Instant?
)

data class SearchResultResponse(
    val type: String,
    val code: String?,
    val title: String,
    val subtitle: String,
    val booking: BookingResponse? = null,
    val customer: ClientResponse? = null,
    val truck: TruckResponse? = null,
    val driver: DriverResponse? = null
)

data class DashboardReportResponse(
    val monthlyRevenue: BigDecimal,
    val activeDeliveries: Int,
    val pendingPayments: BigDecimal,
    val availableTrucks: Int,
    val profitLoss: BigDecimal,
    val driverUtilizationPercent: BigDecimal,
    val truckUtilizationPercent: BigDecimal,
    val topCustomers: List<CustomerRevenueResponse>
)

data class CustomerRevenueResponse(
    val customerName: String,
    val amount: BigDecimal
)
