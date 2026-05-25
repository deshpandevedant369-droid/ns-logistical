package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateUserRequest
import com.nstechnologies.fleet.api.dto.UpdateUserRequest
import com.nstechnologies.fleet.domain.AppUser
import com.nstechnologies.fleet.repository.AppUserRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(
    private val appUserRepository: AppUserRepository,
    private val companyRepository: CompanyRepository
) {
    private val passwordEncoder = BCryptPasswordEncoder()

    @Transactional(readOnly = true)
    fun list(companyId: Long): List<AppUser> = appUserRepository.findByCompanyId(companyId)

    @Transactional
    fun create(companyId: Long, request: CreateUserRequest): AppUser {
        val company = companyRepository.findById(companyId)
            .orElseThrow { NotFoundException("Company $companyId was not found") }
        if (appUserRepository.existsByCompanyIdAndEmailIgnoreCase(companyId, request.email.trim())) {
            throw ResourceConflictException("User email already exists for this company")
        }
        return appUserRepository.save(
            AppUser(
                company = company,
                fullName = request.fullName.trim(),
                email = request.email.trim(),
                password = passwordEncoder.encode(request.password),
                role = request.role
            )
        )
    }

    @Transactional
    fun update(companyId: Long, userId: Long, request: UpdateUserRequest): AppUser {
        val user = appUserRepository.findById(userId)
            .orElseThrow { NotFoundException("User $userId was not found") }
        if (user.company.id != companyId) {
            throw ResourceConflictException("User does not belong to this company")
        }
        user.fullName = request.fullName.trim()
        user.role = request.role
        user.active = request.active
        return user
    }
}
