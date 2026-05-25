package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.ActivateLicenseRequest
import com.nstechnologies.fleet.api.dto.ChangePasswordRequest
import com.nstechnologies.fleet.api.dto.LicenseResponse
import com.nstechnologies.fleet.api.dto.LoginRequest
import com.nstechnologies.fleet.api.dto.LoginResponse
import com.nstechnologies.fleet.api.dto.ResetPasswordRequest
import com.nstechnologies.fleet.api.dto.ValidateLicenseRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.service.AuthService
import com.nstechnologies.fleet.service.CompanyService
import com.nstechnologies.fleet.service.LicenseService
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController
import javax.validation.Valid

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val companyService: CompanyService,
    private val authService: AuthService,
    private val licenseService: LicenseService,
    @Value("\${ns.license.required:false}") private val licenseRequired: Boolean
) {
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): LoginResponse {
        val company = companyService.login(request.loginId, request.password)
        val companyId = requireNotNull(company.id)
        val license = if (licenseRequired) {
            val licenseKey = request.licenseKey?.takeIf { it.isNotBlank() }
                ?: throw com.nstechnologies.fleet.service.ResourceConflictException("License key is required")
            licenseService.validate(
                ValidateLicenseRequest(
                    licenseKey = licenseKey,
                    deviceId = request.deviceId?.takeIf { it.isNotBlank() } ?: "unknown-device",
                    deviceName = request.deviceName?.takeIf { it.isNotBlank() } ?: "Unknown device"
                ),
                companyId = companyId
            ).license
        } else {
            request.licenseKey?.takeIf { it.isNotBlank() }?.let { licenseKey ->
                licenseService.validate(
                    ValidateLicenseRequest(
                        licenseKey = licenseKey,
                        deviceId = request.deviceId?.takeIf { it.isNotBlank() } ?: "unknown-device",
                        deviceName = request.deviceName?.takeIf { it.isNotBlank() } ?: "Unknown device"
                    ),
                    companyId = companyId
                ).license
            } ?: licenseService.currentLicenseForCompany(companyId)
        }
        val session = authService.createSession(company)
        return LoginResponse(
            company = company.toResponse(),
            token = session.token,
            expiresAt = session.expiresAt,
            license = license
        )
    }

    @PostMapping("/logout")
    fun logout(@RequestHeader("Authorization", required = false) authorization: String?): ResponseEntity<Void> {
        authorization?.removePrefix("Bearer ")?.takeIf { it.isNotBlank() }?.let { authService.logout(it) }
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/change-password")
    fun changePassword(
        @RequestHeader("Authorization") authorization: String,
        @Valid @RequestBody request: ChangePasswordRequest
    ): ResponseEntity<Void> {
        val session = authService.requireValidToken(authorization.removePrefix("Bearer "))
        companyService.changePassword(requireNotNull(session.company.id), request.currentPassword, request.newPassword)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/activate-license")
    fun activateLicense(
        @RequestHeader("Authorization") authorization: String,
        @Valid @RequestBody request: ActivateLicenseRequest
    ): LicenseResponse {
        val session = authService.requireValidToken(authorization.removePrefix("Bearer "))
        val companyId = requireNotNull(session.company.id)
        return licenseService.validate(
            ValidateLicenseRequest(
                licenseKey = request.licenseKey,
                deviceId = request.deviceId?.takeIf { it.isNotBlank() } ?: "unknown-device",
                deviceName = request.deviceName?.takeIf { it.isNotBlank() } ?: "Unknown device"
            ),
            companyId = companyId
        ).license ?: throw com.nstechnologies.fleet.service.ResourceConflictException("License activation failed")
    }

    @PostMapping("/reset-password")
    fun resetPassword(@Valid @RequestBody request: ResetPasswordRequest): ResponseEntity<Void> {
        companyService.resetPassword(request.loginId, request.email, request.newPassword)
        return ResponseEntity.noContent().build()
    }
}
