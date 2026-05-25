package com.nstechnologies.fleet.api.dto

import com.nstechnologies.fleet.domain.Booking
import com.nstechnologies.fleet.domain.Client
import com.nstechnologies.fleet.domain.Company
import com.nstechnologies.fleet.domain.Driver
import com.nstechnologies.fleet.domain.Employee
import com.nstechnologies.fleet.domain.AppUser
import com.nstechnologies.fleet.domain.AuditLog
import com.nstechnologies.fleet.domain.SoftwareLicense
import com.nstechnologies.fleet.domain.Truck

fun Company.toResponse() = CompanyResponse(
    id = requireNotNull(id),
    name = name,
    contactName = contactName,
    phone = phone,
    email = email,
    address = address,
    gstNumber = gstNumber,
    bankDetails = bankDetails,
    paymentDetails = paymentDetails,
    logoPath = logoPath,
    loginId = loginId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Company.toSummaryResponse() = CompanySummaryResponse(
    id = requireNotNull(id),
    name = name
)

fun AppUser.toResponse() = UserResponse(
    id = requireNotNull(id),
    company = company.toSummaryResponse(),
    fullName = fullName,
    email = email,
    role = role,
    active = active,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun SoftwareLicense.toResponse(activeDevices: Int = 0) = LicenseResponse(
    id = requireNotNull(id),
    licenseKey = licenseKey,
    company = company?.toSummaryResponse(),
    plan = plan,
    status = status,
    expiresOn = expiresOn,
    maxUsers = maxUsers,
    maxDevices = maxDevices,
    offlineGraceDays = offlineGraceDays,
    activeDevices = activeDevices,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun AuditLog.toResponse() = AuditLogResponse(
    id = requireNotNull(id),
    company = company?.toSummaryResponse(),
    action = action,
    method = method,
    path = path,
    status = status,
    actor = actor,
    createdAt = createdAt
)

fun Employee.toResponse() = EmployeeResponse(
    id = requireNotNull(id),
    company = company.toSummaryResponse(),
    fullName = fullName,
    role = role,
    phone = phone,
    email = email,
    active = active,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Client.toResponse() = ClientResponse(
    id = requireNotNull(id),
    customerCode = customerCode,
    company = company?.toSummaryResponse(),
    name = name,
    contactName = contactName,
    phone = phone,
    email = email,
    billingAddress = billingAddress,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Client.toSummaryResponse() = ClientSummaryResponse(
    id = requireNotNull(id),
    customerCode = customerCode,
    company = company?.toSummaryResponse(),
    name = name,
    contactName = contactName,
    phone = phone
)

fun Truck.toResponse() = TruckResponse(
    id = requireNotNull(id),
    company = company?.toSummaryResponse(),
    registrationNumber = registrationNumber,
    capacityTons = capacityTons,
    fuelConsumptionKmPerLiter = fuelConsumptionKmPerLiter,
    fuelCostPerLiter = fuelCostPerLiter,
    status = status,
    insuranceExpiryDate = insuranceExpiryDate,
    fitnessExpiryDate = fitnessExpiryDate,
    permitExpiryDate = permitExpiryDate,
    pucExpiryDate = pucExpiryDate,
    roadTaxExpiryDate = roadTaxExpiryDate,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Driver.toResponse() = DriverResponse(
    id = requireNotNull(id),
    company = company?.toSummaryResponse(),
    assignedTruck = assignedTruck?.toResponse(),
    fullName = fullName,
    licenseNumber = licenseNumber,
    licenseExpiryDate = licenseExpiryDate,
    phone = phone,
    availability = availability,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Booking.toResponse() = BookingResponse(
    id = requireNotNull(id),
    shipmentCode = shipmentCode,
    company = company?.toSummaryResponse(),
    client = client.toSummaryResponse(),
    truck = truck.toResponse(),
    driver = driver.toResponse(),
    origin = origin,
    destination = destination,
    rate = rate,
    invoiceNumber = invoiceNumber,
    gstPercent = gstPercent,
    taxAmount = taxAmount,
    invoiceTotal = rate + taxAmount,
    amountPaid = amountPaid,
    outstandingBalance = (rate + taxAmount) - amountPaid,
    paymentStatus = paymentStatus,
    paymentMode = paymentMode,
    dueDate = dueDate,
    fuelExpense = fuelExpense,
    tollExpense = tollExpense,
    driverAllowance = driverAllowance,
    loadingExpense = loadingExpense,
    maintenanceExpense = maintenanceExpense,
    miscellaneousExpense = miscellaneousExpense,
    totalExpense = fuelExpense + tollExpense + driverAllowance + loadingExpense + maintenanceExpense + miscellaneousExpense,
    profit = (rate + taxAmount) - amountPaid + amountPaid - (fuelExpense + tollExpense + driverAllowance + loadingExpense + maintenanceExpense + miscellaneousExpense),
    receiverName = receiverName,
    receiverPhone = receiverPhone,
    deliveryNotes = deliveryNotes,
    podFileName = podFileName,
    podUploadedAt = podUploadedAt,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deliveredAt = deliveredAt
)
