package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateEmployeeRequest
import com.nstechnologies.fleet.api.dto.UpdateEmployeeRequest
import com.nstechnologies.fleet.domain.Employee
import com.nstechnologies.fleet.repository.CompanyRepository
import com.nstechnologies.fleet.repository.EmployeeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EmployeeService(
    private val employeeRepository: EmployeeRepository,
    private val companyRepository: CompanyRepository
) {
    @Transactional
    fun create(request: CreateEmployeeRequest): Employee {
        val company = companyRepository.findById(request.companyId)
            .orElseThrow { NotFoundException("Company ${request.companyId} was not found") }
        return employeeRepository.save(
            Employee(
                company = company,
                fullName = request.fullName.trim(),
                role = request.role,
                phone = request.phone.trim(),
                email = request.email.trim()
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(companyId: Long?): List<Employee> =
        companyId?.let { employeeRepository.findByCompanyId(it) } ?: employeeRepository.findAll()

    @Transactional
    fun update(id: Long, request: UpdateEmployeeRequest): Employee {
        val employee = employeeRepository.findById(id)
            .orElseThrow { NotFoundException("Employee $id was not found") }
        employee.fullName = request.fullName.trim()
        employee.role = request.role
        employee.phone = request.phone.trim()
        employee.email = request.email.trim()
        employee.active = request.active
        return employee
    }

    @Transactional
    fun delete(id: Long) {
        if (!employeeRepository.existsById(id)) {
            throw NotFoundException("Employee $id was not found")
        }
        employeeRepository.deleteById(id)
    }
}
