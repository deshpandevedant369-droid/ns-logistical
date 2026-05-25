package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CompanyOverviewResponse
import com.nstechnologies.fleet.api.dto.CreateCompanyRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.Company
import com.nstechnologies.fleet.repository.BookingRepository
import com.nstechnologies.fleet.repository.ClientRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import com.nstechnologies.fleet.repository.DriverRepository
import com.nstechnologies.fleet.repository.EmployeeRepository
import com.nstechnologies.fleet.repository.TruckRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class CompanyService(
    private val companyRepository: CompanyRepository,
    private val employeeRepository: EmployeeRepository,
    private val truckRepository: TruckRepository,
    private val driverRepository: DriverRepository,
    private val clientRepository: ClientRepository,
    private val bookingRepository: BookingRepository
) {
    private val passwordEncoder = BCryptPasswordEncoder()

    @Transactional
    fun create(request: CreateCompanyRequest): Company {
        val loginId = request.loginId.trim()
        if (companyRepository.existsByLoginId(loginId)) {
            throw ResourceConflictException("Login ID '$loginId' is already in use")
        }
        return companyRepository.save(
            Company(
                name = request.name.trim(),
                contactName = request.contactName.trim(),
                phone = request.phone.trim(),
                email = request.email.trim(),
                address = request.address.trim(),
                gstNumber = request.gstNumber?.trim()?.takeIf { it.isNotBlank() },
                bankDetails = request.bankDetails?.trim()?.takeIf { it.isNotBlank() },
                paymentDetails = request.paymentDetails?.trim()?.takeIf { it.isNotBlank() },
                logoPath = request.logoPath?.trim()?.takeIf { it.isNotBlank() },
                loginId = loginId,
                password = passwordEncoder.encode(request.password)
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(): List<Company> = companyRepository.findAll()

    @Transactional(readOnly = true)
    fun get(id: Long): Company = companyRepository.findById(id)
        .orElseThrow { NotFoundException("Company $id was not found") }

    @Transactional(readOnly = true)
    fun login(loginId: String, password: String): Company {
        val company = companyRepository.findByLoginId(loginId.trim())
            .orElseThrow { NotFoundException("Invalid login ID or password") }
        val lockedUntil = company.lockedUntil
        if (lockedUntil != null && lockedUntil.isAfter(Instant.now())) {
            throw ResourceConflictException("Account is locked until $lockedUntil")
        }
        val storedPassword = company.password
            ?: throw NotFoundException("Invalid login ID or password")
        val passwordMatches = if (storedPassword.startsWith("\$2a\$") || storedPassword.startsWith("\$2b\$") || storedPassword.startsWith("\$2y\$")) {
            passwordEncoder.matches(password, storedPassword)
        } else {
            storedPassword == password
        }
        if (!passwordMatches) {
            company.failedLoginAttempts += 1
            if (company.failedLoginAttempts >= 5) {
                company.lockedUntil = Instant.now().plus(15, ChronoUnit.MINUTES)
            }
            throw NotFoundException("Invalid login ID or password")
        }
        company.failedLoginAttempts = 0
        company.lockedUntil = null
        if (storedPassword == password) {
            company.password = passwordEncoder.encode(password)
        }
        return company
    }

    @Transactional
    fun changePassword(companyId: Long, currentPassword: String, newPassword: String) {
        val company = get(companyId)
        val storedPassword = company.password ?: throw NotFoundException("Company password was not found")
        val passwordMatches = if (storedPassword.startsWith("\$2a\$") || storedPassword.startsWith("\$2b\$") || storedPassword.startsWith("\$2y\$")) {
            passwordEncoder.matches(currentPassword, storedPassword)
        } else {
            storedPassword == currentPassword
        }
        if (!passwordMatches) {
            throw ResourceConflictException("Current password is incorrect")
        }
        company.password = passwordEncoder.encode(newPassword)
    }

    @Transactional
    fun resetPassword(loginId: String, email: String, newPassword: String) {
        val company = companyRepository.findByLoginId(loginId.trim())
            .orElseThrow { NotFoundException("Company login was not found") }
        if (!company.email.equals(email.trim(), ignoreCase = true)) {
            throw ResourceConflictException("Email does not match this company login")
        }
        company.password = passwordEncoder.encode(newPassword)
        company.failedLoginAttempts = 0
        company.lockedUntil = null
    }

    @Transactional(readOnly = true)
    fun overview(id: Long): CompanyOverviewResponse {
        val company = get(id)
        return CompanyOverviewResponse(
            company = company.toResponse(),
            employees = employeeRepository.findByCompanyId(id).map { it.toResponse() },
            trucks = truckRepository.findByCompanyId(id).map { it.toResponse() },
            drivers = driverRepository.findByCompanyId(id).map { it.toResponse() },
            clients = clientRepository.findByCompanyId(id).map { it.toResponse() },
            deliveries = bookingRepository.findByCompanyId(id).map { it.toResponse() }
        )
    }
}
