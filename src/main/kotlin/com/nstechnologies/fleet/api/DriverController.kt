package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CreateDriverRequest
import com.nstechnologies.fleet.api.dto.DriverResponse
import com.nstechnologies.fleet.api.dto.UpdateDriverAvailabilityRequest
import com.nstechnologies.fleet.api.dto.UpdateDriverRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.DriverAvailability
import com.nstechnologies.fleet.service.DriverService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import javax.validation.Valid

@RestController
@RequestMapping("/api/drivers")
class DriverController(private val driverService: DriverService) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateDriverRequest): ResponseEntity<DriverResponse> {
        val driver = driverService.create(request)
        return ResponseEntity.created(URI.create("/api/drivers/${driver.id}"))
            .body(driver.toResponse())
    }

    @GetMapping
    fun list(
        @RequestParam(required = false) companyId: Long?,
        @RequestParam(required = false) availability: DriverAvailability?
    ): List<DriverResponse> =
        driverService.list(companyId, availability).map { it.toResponse() }

    @PatchMapping("/{id}/availability")
    fun updateAvailability(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateDriverAvailabilityRequest
    ): DriverResponse = driverService.updateAvailability(id, request.availability).toResponse()

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateDriverRequest
    ): DriverResponse = driverService.update(id, request).toResponse()

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        driverService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
