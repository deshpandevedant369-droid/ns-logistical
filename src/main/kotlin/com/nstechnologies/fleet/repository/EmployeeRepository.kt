package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.Employee
import org.springframework.data.jpa.repository.JpaRepository

interface EmployeeRepository : JpaRepository<Employee, Long> {
    fun findByCompanyId(companyId: Long): List<Employee>
}
