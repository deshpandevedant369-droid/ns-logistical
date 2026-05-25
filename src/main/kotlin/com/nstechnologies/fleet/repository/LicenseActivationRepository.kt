package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.LicenseActivation
import java.util.Optional
import org.springframework.data.jpa.repository.JpaRepository

interface LicenseActivationRepository : JpaRepository<LicenseActivation, Long> {
    fun countByLicenseId(licenseId: Long): Int
    fun findByLicenseIdAndDeviceId(licenseId: Long, deviceId: String): Optional<LicenseActivation>
}
