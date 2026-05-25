package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.AppUser
import java.util.Optional
import org.springframework.data.jpa.repository.JpaRepository

interface AppUserRepository : JpaRepository<AppUser, Long> {
    fun findByCompanyId(companyId: Long): List<AppUser>
    fun findByCompanyIdAndEmailIgnoreCase(companyId: Long, email: String): Optional<AppUser>
    fun existsByCompanyIdAndEmailIgnoreCase(companyId: Long, email: String): Boolean
}
