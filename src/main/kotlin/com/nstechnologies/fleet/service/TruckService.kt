package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateTruckRequest
import com.nstechnologies.fleet.api.dto.UpdateTruckRequest
import com.nstechnologies.fleet.domain.Truck
import com.nstechnologies.fleet.domain.TruckStatus
import com.nstechnologies.fleet.repository.TruckRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TruckService(
    private val truckRepository: TruckRepository,
    private val companyRepository: CompanyRepository,
    private val licenseService: LicenseService
) {
    @Transactional
    fun create(request: CreateTruckRequest): Truck {
        val company = companyRepository.findById(request.companyId)
            .orElseThrow { NotFoundException("Company ${request.companyId} was not found") }
        val registrationNumber = request.registrationNumber.trim().uppercase()
        if (truckRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw ResourceConflictException("Truck registration '$registrationNumber' already exists")
        }
        licenseService.vehicleLimitForCompany(request.companyId)?.let { limit ->
            if (truckRepository.countByCompanyId(request.companyId) >= limit) {
                throw ResourceConflictException("Your subscription allows up to $limit vehicles. Upgrade your plan to add more trucks.")
            }
        }
        return truckRepository.save(
            Truck(
                company = company,
                registrationNumber = registrationNumber,
                capacityTons = request.capacityTons,
                fuelConsumptionKmPerLiter = request.fuelConsumptionKmPerLiter,
                fuelCostPerLiter = request.fuelCostPerLiter,
                insuranceExpiryDate = request.insuranceExpiryDate,
                fitnessExpiryDate = request.fitnessExpiryDate,
                permitExpiryDate = request.permitExpiryDate,
                pucExpiryDate = request.pucExpiryDate,
                roadTaxExpiryDate = request.roadTaxExpiryDate
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(companyId: Long?, status: TruckStatus?): List<Truck> {
        val trucks = companyId?.let { truckRepository.findByCompanyId(it) } ?: truckRepository.findAll()
        return status?.let { selectedStatus -> trucks.filter { it.status == selectedStatus } } ?: trucks
    }

    @Transactional
    fun updateStatus(id: Long, status: TruckStatus): Truck {
        val truck = truckRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Truck $id was not found") }
        truck.status = status
        return truck
    }

    @Transactional
    fun update(id: Long, request: UpdateTruckRequest): Truck {
        val truck = truckRepository.findByIdForUpdate(id)
            .orElseThrow { NotFoundException("Truck $id was not found") }
        val registrationNumber = request.registrationNumber.trim().uppercase()
        if (registrationNumber != truck.registrationNumber && truckRepository.existsByRegistrationNumberIgnoreCase(registrationNumber)) {
            throw ResourceConflictException("Truck registration '$registrationNumber' already exists")
        }
        truck.registrationNumber = registrationNumber
        truck.capacityTons = request.capacityTons
        truck.fuelConsumptionKmPerLiter = request.fuelConsumptionKmPerLiter
        truck.fuelCostPerLiter = request.fuelCostPerLiter
        truck.status = request.status
        truck.insuranceExpiryDate = request.insuranceExpiryDate
        truck.fitnessExpiryDate = request.fitnessExpiryDate
        truck.permitExpiryDate = request.permitExpiryDate
        truck.pucExpiryDate = request.pucExpiryDate
        truck.roadTaxExpiryDate = request.roadTaxExpiryDate
        return truck
    }

    @Transactional
    fun delete(id: Long) {
        if (!truckRepository.existsById(id)) {
            throw NotFoundException("Truck $id was not found")
        }
        truckRepository.deleteById(id)
    }
}
