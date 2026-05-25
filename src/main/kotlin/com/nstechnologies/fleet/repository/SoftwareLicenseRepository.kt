package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.SoftwareLicense
import java.util.Optional
import org.springframework.data.jpa.repository.JpaRepository

interface SoftwareLicenseRepository : JpaRepository<SoftwareLicense, Long> {
    fun findByLicenseKeyIgnoreCase(licenseKey: String): Optional<SoftwareLicense>
    fun findByCompanyId(companyId: Long): List<SoftwareLicense>
    fun existsByLicenseKeyIgnoreCase(licenseKey: String): Boolean
}
