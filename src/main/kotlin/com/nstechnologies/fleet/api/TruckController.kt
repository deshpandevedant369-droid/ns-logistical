package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CreateTruckRequest
import com.nstechnologies.fleet.api.dto.TruckResponse
import com.nstechnologies.fleet.api.dto.UpdateTruckRequest
import com.nstechnologies.fleet.api.dto.UpdateTruckStatusRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.TruckStatus
import com.nstechnologies.fleet.service.TruckService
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
@RequestMapping("/api/trucks")
class TruckController(private val truckService: TruckService) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateTruckRequest): ResponseEntity<TruckResponse> {
        val truck = truckService.create(request)
        return ResponseEntity.created(URI.create("/api/trucks/${truck.id}"))
            .body(truck.toResponse())
    }

    @GetMapping
    fun list(
        @RequestParam(required = false) companyId: Long?,
        @RequestParam(required = false) status: TruckStatus?
    ): List<TruckResponse> =
        truckService.list(companyId, status).map { it.toResponse() }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateTruckStatusRequest
    ): TruckResponse = truckService.updateStatus(id, request.status).toResponse()

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateTruckRequest
    ): TruckResponse = truckService.update(id, request).toResponse()

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        truckService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
