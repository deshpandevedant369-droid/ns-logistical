package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateDriverRequest
import com.nstechnologies.fleet.api.dto.UpdateDriverRequest
import com.nstechnologies.fleet.domain.Driver
import com.nstechnologies.fleet.domain.DriverAvailability
import com.nstechnologies.fleet.repository.DriverRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import com.nstechnologies.fleet.repository.TruckRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class DriverService(
    private val driverRepository: DriverRepository,
    private val companyRepository: CompanyRepository,
    private val truckRepository: TruckRepository
) {
    @Transactional
    fun create(request: CreateDriverRequest): Driver {
        val company = companyRepository.findById(request.companyId)
            .orElseThrow { NotFoundException("Company ${request.companyId} was not found") }
        val licenseNumber = request.licenseNumber.trim().uppercase()
        if (driverRepository.existsByLicenseNumberIgnoreCase(licenseNumber)) {
            throw ResourceConflictException("Driver license '$licenseNumber' already exists")
        }
        return driverRepository.save(
            Driver(
                company = company,
                assignedTruck = resolveAssignedTruck(request.assignedTruckId, request.companyId),
                fullName = request.fullName.trim(),
                licenseNumber = licenseNumber,
                licenseExpiryDate = request.licenseExpiryDate,
                phone = request.phone.trim()
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(companyId: Long?, availability: DriverAvailability?): List<Driver> {
        val drivers = companyId?.let { driverRepository.findByCompanyId(it) } ?: driverRepository.findAll()
        return availability?.let { selectedAvailability ->
            drivers.filter { it.availability == selectedAvailability }
        } ?: drivers
    }

    @Transactional
    fun updateAvailability(id: Long, availability: DriverAvailability): Driver {
        val driver = driverRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Driver $id was not found") }
        driver.availability = availability
        return driver
    }

    @Transactional
    fun update(id: Long, request: UpdateDriverRequest): Driver {
        val driver = driverRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Driver $id was not found") }
        val licenseNumber = request.licenseNumber.trim().uppercase()
        if (licenseNumber != driver.licenseNumber && driverRepository.existsByLicenseNumberIgnoreCase(licenseNumber)) {
            throw ResourceConflictException("Driver license '$licenseNumber' already exists")
        }
        driver.fullName = request.fullName.trim()
        driver.licenseNumber = licenseNumber
        driver.licenseExpiryDate = request.licenseExpiryDate
        driver.phone = request.phone.trim()
        driver.availability = request.availability
        driver.assignedTruck = resolveAssignedTruck(request.assignedTruckId, requireNotNull(driver.company?.id))
        return driver
    }

    @Transactional
    fun delete(id: Long) {
        if (!driverRepository.existsById(id)) {
            throw NotFoundException("Driver $id was not found")
        }
        driverRepository.deleteById(id)
    }

    private fun resolveAssignedTruck(truckId: Long?, companyId: Long): com.nstechnologies.fleet.domain.Truck? {
        if (truckId == null) return null
        val truck = truckRepository.findById(truckId)
            .orElseThrow { NotFoundException("Assigned truck $truckId was not found") }
        if (truck.company?.id != companyId) {
            throw ResourceConflictException("Assigned truck ${truck.registrationNumber} does not belong to this company")
        }
        return truck
    }
}
