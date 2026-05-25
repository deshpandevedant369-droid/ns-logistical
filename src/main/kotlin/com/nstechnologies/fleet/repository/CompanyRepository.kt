package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Company
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface CompanyRepository : JpaRepository<Company, Long> {
    fun findByLoginId(loginId: String): Optional<Company>

    fun existsByLoginId(loginId: String): Boolean
}
