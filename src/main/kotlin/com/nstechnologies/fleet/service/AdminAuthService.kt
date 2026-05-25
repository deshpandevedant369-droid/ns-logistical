package com.nstechnologies.fleet.service

import java.security.MessageDigest
import java.security.SecureRandom
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service

data class AdminSession(
    val token: String,
    val expiresAt: Instant
)

@Service
class AdminAuthService(
    @Value("\${ns.admin.email:admin@ns.local}") private val adminEmail: String,
    @Value("\${ns.admin.password:change-admin-password}") private val adminPassword: String,
    @Value("\${ns.admin.otp:}") private val adminOtp: String,
    @Value("\${APP_DATA_DIR:}") private val appDataDir: String?
) {
    private val secureRandom = SecureRandom()
    private val passwordEncoder = BCryptPasswordEncoder()
    private val sessions = ConcurrentHashMap<String, Instant>()

    fun login(email: String, password: String, otp: String?): AdminSession {
        if (!email.equals(adminEmail, ignoreCase = true)) {
            throw ResourceConflictException("Invalid admin login")
        }
        val passwordMatches = passwordMatches(password, currentPasswordValue())
        if (!passwordMatches) {
            throw ResourceConflictException("Invalid admin login")
        }
        if (adminOtp.isNotBlank() && otp != adminOtp) {
            throw ResourceConflictException("Invalid admin OTP")
        }
        val tokenBytes = ByteArray(32)
        secureRandom.nextBytes(tokenBytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes)
        val expiresAt = Instant.now().plus(4, ChronoUnit.HOURS)
        sessions[hashToken(token)] = expiresAt
        return AdminSession(token, expiresAt)
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (!passwordMatches(currentPassword, currentPasswordValue())) {
            throw ResourceConflictException("Current admin password is incorrect")
        }
        if (newPassword.length < 8) {
            throw ResourceConflictException("New admin password must be at least 8 characters")
        }
        val file = passwordFile()
        Files.createDirectories(file.parent)
        Files.writeString(file, passwordEncoder.encode(newPassword))
    }

    fun requireAdminToken(authorization: String?) {
        val token = authorization?.removePrefix("Bearer ")?.trim()
            ?: throw ResourceConflictException("Admin login required")
        val expiresAt = sessions[hashToken(token)]
            ?: throw ResourceConflictException("Admin login required")
        if (expiresAt.isBefore(Instant.now())) {
            sessions.remove(hashToken(token))
            throw ResourceConflictException("Admin session expired")
        }
    }

    private fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun currentPasswordValue(): String {
        val file = passwordFile()
        return if (Files.exists(file)) Files.readString(file).trim() else adminPassword
    }

    private fun passwordMatches(rawPassword: String, storedPassword: String): Boolean =
        if (storedPassword.startsWith("\$2a\$") || storedPassword.startsWith("\$2b\$") || storedPassword.startsWith("\$2y\$")) {
            passwordEncoder.matches(rawPassword, storedPassword)
        } else {
            rawPassword == storedPassword
        }

    private fun passwordFile(): Path =
        Path.of(appDataDir?.takeIf { it.isNotBlank() } ?: "data").resolve("admin-password.hash")
}
