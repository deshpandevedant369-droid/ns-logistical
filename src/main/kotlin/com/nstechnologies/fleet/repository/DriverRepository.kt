package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Driver
import com.nstechnologies.fleet.domain.DriverAvailability
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional
import javax.persistence.LockModeType

interface DriverRepository : JpaRepository<Driver, Long> {
    fun findByAvailability(availability: DriverAvailability): List<Driver>

    fun findByCompanyId(companyId: Long): List<Driver>

    fun existsByLicenseNumberIgnoreCase(licenseNumber: String): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Driver d where d.id = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Optional<Driver>
}
