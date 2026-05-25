package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateLicenseRequest
import com.nstechnologies.fleet.api.dto.LicenseResponse
import com.nstechnologies.fleet.api.dto.LicenseValidationResponse
import com.nstechnologies.fleet.api.dto.UpdateLicenseRequest
import com.nstechnologies.fleet.api.dto.ValidateLicenseRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.LicenseActivation
import com.nstechnologies.fleet.domain.LicenseStatus
import com.nstechnologies.fleet.domain.SoftwareLicense
import com.nstechnologies.fleet.repository.CompanyRepository
import com.nstechnologies.fleet.repository.LicenseActivationRepository
import com.nstechnologies.fleet.repository.SoftwareLicenseRepository
import java.time.Instant
import java.time.LocalDate
import kotlin.random.Random
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class LicenseService(
    private val softwareLicenseRepository: SoftwareLicenseRepository,
    private val licenseActivationRepository: LicenseActivationRepository,
    private val companyRepository: CompanyRepository
) {
    private val characters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    @Transactional
    fun create(request: CreateLicenseRequest): LicenseResponse {
        val company = request.companyId?.let {
            companyRepository.findById(it).orElseThrow { NotFoundException("Company $it was not found") }
        }
        val license = softwareLicenseRepository.save(
            SoftwareLicense(
                licenseKey = generateLicenseKey(),
                company = company,
                plan = request.plan,
                expiresOn = request.expiresOn,
                maxUsers = request.maxUsers,
                maxDevices = request.maxDevices,
                offlineGraceDays = request.offlineGraceDays
            )
        )
        return license.toResponse()
    }

    @Transactional(readOnly = true)
    fun list(): List<LicenseResponse> =
        softwareLicenseRepository.findAll().map { it.toResponse(activeDeviceCount(it)) }

    @Transactional
    fun update(id: Long, request: UpdateLicenseRequest): LicenseResponse {
        val license = softwareLicenseRepository.findById(id)
            .orElseThrow { NotFoundException("License $id was not found") }
        license.status = request.status
        license.plan = request.plan
        license.expiresOn = request.expiresOn
        license.maxUsers = request.maxUsers
        license.maxDevices = request.maxDevices
        license.offlineGraceDays = request.offlineGraceDays
        return license.toResponse(activeDeviceCount(license))
    }

    @Transactional
    fun assignToCompany(licenseKey: String, companyId: Long): SoftwareLicense {
        val license = softwareLicenseRepository.findByLicenseKeyIgnoreCase(licenseKey.trim())
            .orElseThrow { NotFoundException("License key was not found") }
        val company = companyRepository.findById(companyId)
            .orElseThrow { NotFoundException("Company $companyId was not found") }
        if (license.company != null && license.company?.id != companyId) {
            throw ResourceConflictException("License key is already assigned to another company")
        }
        license.company = company
        return license
    }

    @Transactional
    fun validate(request: ValidateLicenseRequest, companyId: Long? = null): LicenseValidationResponse {
        val license = softwareLicenseRepository.findByLicenseKeyIgnoreCase(request.licenseKey.trim())
            .orElseThrow { NotFoundException("License key was not found") }
        validateLicenseState(license, companyId)
        val licenseId = requireNotNull(license.id)
        val activation = licenseActivationRepository.findByLicenseIdAndDeviceId(licenseId, request.deviceId.trim()).orElse(null)
        if (activation == null) {
            val activeDevices = licenseActivationRepository.countByLicenseId(licenseId)
            if (activeDevices >= license.maxDevices) {
                throw ResourceConflictException("Device limit reached for this subscription")
            }
            licenseActivationRepository.save(
                LicenseActivation(
                    license = license,
                    deviceId = request.deviceId.trim(),
                    deviceName = request.deviceName.trim()
                )
            )
        } else {
            activation.lastSeenAt = Instant.now()
            activation.deviceName = request.deviceName.trim()
        }
        return LicenseValidationResponse(
            valid = true,
            message = "License is active",
            license = license.toResponse(activeDeviceCount(license))
        )
    }

    @Transactional(readOnly = true)
    fun requireValidLicenseForCompany(companyId: Long, licenseKey: String?) {
        val licenses = softwareLicenseRepository.findByCompanyId(companyId)
        val selected = licenseKey?.takeIf { it.isNotBlank() }?.let { key ->
            softwareLicenseRepository.findByLicenseKeyIgnoreCase(key.trim()).orElse(null)
        } ?: licenses.firstOrNull { it.status == LicenseStatus.ACTIVE }
        if (selected == null) {
            throw ResourceConflictException("Active subscription license is required")
        }
        validateLicenseState(selected, companyId)
    }

    @Transactional(readOnly = true)
    fun currentLicenseForCompany(companyId: Long): LicenseResponse? =
        softwareLicenseRepository.findByCompanyId(companyId)
            .filter { it.status == LicenseStatus.ACTIVE }
            .maxByOrNull { it.expiresOn }
            ?.takeIf { !it.expiresOn.isBefore(LocalDate.now()) }
            ?.let { it.toResponse(activeDeviceCount(it)) }

    @Transactional(readOnly = true)
    fun vehicleLimitForCompany(companyId: Long): Int? {
        val license = softwareLicenseRepository.findByCompanyId(companyId)
            .filter { it.status == LicenseStatus.ACTIVE && !it.expiresOn.isBefore(LocalDate.now()) }
            .maxByOrNull { it.expiresOn }
            ?: return null
        return when (license.plan) {
            com.nstechnologies.fleet.domain.SubscriptionPlan.STARTER -> 40
            com.nstechnologies.fleet.domain.SubscriptionPlan.BUSINESS -> 80
            com.nstechnologies.fleet.domain.SubscriptionPlan.ENTERPRISE -> null
            com.nstechnologies.fleet.domain.SubscriptionPlan.LOCAL -> null
        }
    }

    private fun validateLicenseState(license: SoftwareLicense, companyId: Long?) {
        if (license.status != LicenseStatus.ACTIVE) {
            throw ResourceConflictException("Subscription is ${license.status}")
        }
        if (license.expiresOn.isBefore(LocalDate.now())) {
            license.status = LicenseStatus.EXPIRED
            throw ResourceConflictException("Subscription expired on ${license.expiresOn}")
        }
        if (companyId != null) {
            when (license.company?.id) {
                null -> license.company = companyRepository.findById(companyId)
                    .orElseThrow { NotFoundException("Company $companyId was not found") }
                companyId -> Unit
                else -> throw ResourceConflictException("License key does not belong to this company")
            }
        }
    }

    private fun activeDeviceCount(license: SoftwareLicense): Int =
        license.id?.let { licenseActivationRepository.countByLicenseId(it) } ?: 0

    private fun generateLicenseKey(): String {
        repeat(50) {
            val parts = (1..4).map {
                (1..4).map { characters[Random.nextInt(characters.length)] }.joinToString("")
            }
            val key = "NS-" + parts.joinToString("-")
            if (!softwareLicenseRepository.existsByLicenseKeyIgnoreCase(key)) return key
        }
        throw ResourceConflictException("Could not generate a unique license key")
    }
}
