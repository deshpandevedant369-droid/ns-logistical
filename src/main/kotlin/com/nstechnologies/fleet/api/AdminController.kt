package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.AdminChangePasswordRequest
import com.nstechnologies.fleet.api.dto.AdminLoginRequest
import com.nstechnologies.fleet.api.dto.AdminLoginResponse
import com.nstechnologies.fleet.api.dto.CreateLicenseRequest
import com.nstechnologies.fleet.api.dto.LicenseResponse
import com.nstechnologies.fleet.api.dto.UpdateLicenseRequest
import com.nstechnologies.fleet.service.AdminAuthService
import com.nstechnologies.fleet.service.LicenseService
import org.springframework.beans.factory.annotation.Value
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import javax.validation.Valid

@RestController
@RequestMapping("/api/admin")
class AdminController(
    private val licenseService: LicenseService,
    private val adminAuthService: AdminAuthService,
    @Value("\${ns.admin.key:change-me}") private val adminKey: String
) {
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: AdminLoginRequest): AdminLoginResponse {
        val session = adminAuthService.login(request.email, request.password, request.otp)
        return AdminLoginResponse(session.token, session.expiresAt)
    }

    @PostMapping("/change-password")
    fun changePassword(
        @RequestHeader("Authorization", required = false) authorization: String?,
        @Valid @RequestBody request: AdminChangePasswordRequest
    ) {
        adminAuthService.requireAdminToken(authorization)
        adminAuthService.changePassword(request.currentPassword, request.newPassword)
    }

    @GetMapping("/licenses")
    fun licenses(
        @RequestHeader("Authorization", required = false) authorization: String?,
        @RequestHeader("X-NS-ADMIN-KEY", required = false) key: String?
    ): List<LicenseResponse> {
        requireAdmin(authorization, key)
        return licenseService.list()
    }

    @PostMapping("/licenses")
    fun createLicense(
        @RequestHeader("Authorization", required = false) authorization: String?,
        @RequestHeader("X-NS-ADMIN-KEY", required = false) key: String?,
        @Valid @RequestBody request: CreateLicenseRequest
    ): LicenseResponse {
        requireAdmin(authorization, key)
        return licenseService.create(request)
    }

    @PutMapping("/licenses/{id}")
    fun updateLicense(
        @RequestHeader("Authorization", required = false) authorization: String?,
        @RequestHeader("X-NS-ADMIN-KEY", required = false) key: String?,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateLicenseRequest
    ): LicenseResponse {
        requireAdmin(authorization, key)
        return licenseService.update(id, request)
    }

    private fun requireAdmin(authorization: String?, key: String?) {
        if (!key.isNullOrBlank() && key == adminKey) return
        adminAuthService.requireAdminToken(authorization)
    }
}
