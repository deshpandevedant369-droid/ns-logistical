package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Truck
import com.nstechnologies.fleet.domain.TruckStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.Optional
import javax.persistence.LockModeType

interface TruckRepository : JpaRepository<Truck, Long> {
    fun findByStatus(status: TruckStatus): List<Truck>

    fun findByCompanyId(companyId: Long): List<Truck>
    fun countByCompanyId(companyId: Long): Long

    fun existsByRegistrationNumberIgnoreCase(registrationNumber: String): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Truck t where t.id = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Optional<Truck>
}
