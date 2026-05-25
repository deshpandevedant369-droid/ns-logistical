package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Client
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface ClientRepository : JpaRepository<Client, Long> {
    fun findByCompanyId(companyId: Long): List<Client>

    fun findByCustomerCodeIgnoreCase(customerCode: String): Optional<Client>

    fun existsByCustomerCodeIgnoreCase(customerCode: String): Boolean

    fun existsByCompanyIdAndEmailIgnoreCase(companyId: Long, email: String): Boolean
}
