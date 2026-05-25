package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.domain.AuthSession
import com.nstechnologies.fleet.domain.Company
import com.nstechnologies.fleet.repository.AuthSessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64

data class CreatedSession(
    val token: String,
    val expiresAt: Instant
)

@Service
class AuthService(
    private val authSessionRepository: AuthSessionRepository
) {
    private val secureRandom = SecureRandom()

    @Transactional
    fun createSession(company: Company): CreatedSession {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        val expiresAt = Instant.now().plus(8, ChronoUnit.HOURS)
        authSessionRepository.save(
            AuthSession(
                company = company,
                tokenHash = hashToken(token),
                expiresAt = expiresAt
            )
        )
        return CreatedSession(token = token, expiresAt = expiresAt)
    }

    @Transactional(readOnly = true)
    fun requireValidToken(token: String): AuthSession {
        val session = authSessionRepository.findByTokenHash(hashToken(token))
            .orElseThrow { NotFoundException("Login session is invalid") }
        if (session.revokedAt != null || session.expiresAt.isBefore(Instant.now())) {
            throw ResourceConflictException("Login session has expired")
        }
        return session
    }

    @Transactional
    fun logout(token: String) {
        val session = authSessionRepository.findByTokenHash(hashToken(token)).orElse(null) ?: return
        session.revokedAt = Instant.now()
    }

    private fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
