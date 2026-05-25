package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.BackupFileResponse
import com.nstechnologies.fleet.api.dto.BackupResponse
import com.nstechnologies.fleet.api.dto.BackupStatusResponse
import java.sql.Timestamp
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/backups")
class BackupController(
    @Value("\${APP_DATA_DIR:}") private val appDataDir: String?,
    @Value("\${spring.datasource.url:}") private val datasourceUrl: String,
    private val jdbcTemplate: JdbcTemplate
) {
    @GetMapping("/status")
    fun status(): BackupStatusResponse {
        if (!datasourceUrl.contains("h2:file", ignoreCase = true)) {
            return BackupStatusResponse(
                mode = "cloud",
                lastBackupFile = null,
                lastBackupAt = null,
                message = "Cloud PostgreSQL backups should be managed by the hosting provider."
            )
        }
        val dir = backupDir()
        val latest = if (Files.exists(dir)) Files.list(dir).use { stream ->
            stream.filter { it.fileName.toString().endsWith(".zip") }
                .max(Comparator.comparing<Path, Instant> { Files.getLastModifiedTime(it).toInstant() })
                .orElse(null)
        } else null
        return BackupStatusResponse(
            mode = "local",
            lastBackupFile = latest?.fileName?.toString(),
            lastBackupAt = latest?.let { Files.getLastModifiedTime(it).toInstant() },
            message = "Local database backups are stored on this computer."
        )
    }

    @PostMapping
    fun create(): BackupResponse {
        if (!datasourceUrl.contains("h2:file", ignoreCase = true)) {
            return BackupResponse(
                fileName = "cloud-managed",
                createdAt = Instant.now(),
                message = "Cloud database backups are managed by PostgreSQL hosting."
            )
        }
        val dir = backupDir()
        Files.createDirectories(dir)
        val target = dir.resolve("fleet-logistics-${Instant.now().toString().replace(":", "-")}.zip")
        jdbcTemplate.execute("BACKUP TO '${target.toAbsolutePath().toString().replace("'", "''")}'")
        return BackupResponse(target.fileName.toString(), Instant.now(), "Backup created successfully.")
    }

    @GetMapping
    fun list(): List<BackupFileResponse> {
        val dir = backupDir()
        if (!Files.exists(dir)) return emptyList()
        return Files.list(dir).use { stream ->
            stream.filter { it.fileName.toString().endsWith(".zip") }
                .sorted(Comparator.comparing<Path, Instant> { Files.getLastModifiedTime(it).toInstant() }.reversed())
                .map {
                    BackupFileResponse(
                        fileName = it.fileName.toString(),
                        createdAt = Files.getLastModifiedTime(it).toInstant(),
                        sizeBytes = Files.size(it)
                    )
                }
                .toList()
        }
    }

    @PostMapping("/restore/{fileName}")
    fun restore(@PathVariable fileName: String): BackupResponse {
        if (!datasourceUrl.contains("h2:file", ignoreCase = true)) {
            return BackupResponse("cloud-managed", Instant.now(), "Cloud PostgreSQL restores should be managed by the hosting provider.")
        }
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw IllegalArgumentException("Invalid backup file")
        }
        val backup = backupDir().resolve(fileName)
        if (!Files.exists(backup) || !fileName.endsWith(".zip")) {
            throw IllegalArgumentException("Backup file was not found")
        }
        val beforeRestore = backupDir().resolve("before-restore-${Timestamp.from(Instant.now()).time}.zip")
        jdbcTemplate.execute("BACKUP TO '${beforeRestore.toAbsolutePath().toString().replace("'", "''")}'")
        jdbcTemplate.execute("DROP ALL OBJECTS")
        jdbcTemplate.execute("RESTORE FROM '${backup.toAbsolutePath().toString().replace("'", "''")}'")
        return BackupResponse(fileName, Instant.now(), "Backup restored. Please close and reopen the app.")
    }

    private fun dataDir(): Path = Path.of(appDataDir?.takeIf { it.isNotBlank() } ?: "data")
    private fun backupDir(): Path = dataDir().resolve("backups")
}
