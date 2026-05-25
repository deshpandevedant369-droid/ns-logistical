package com.nstechnologies.fleet.repository

import com.nstechnologies.fleet.domain.AuthSession
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface AuthSessionRepository : JpaRepository<AuthSession, Long> {
    fun findByTokenHash(tokenHash: String): Optional<AuthSession>
}
