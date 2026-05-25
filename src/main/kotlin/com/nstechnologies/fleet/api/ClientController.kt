package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.ClientResponse
import com.nstechnologies.fleet.api.dto.CreateClientRequest
import com.nstechnologies.fleet.api.dto.CustomerDetailResponse
import com.nstechnologies.fleet.api.dto.UpdateClientRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.service.ClientService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.DeleteMapping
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
@RequestMapping("/api/clients")
class ClientController(private val clientService: ClientService) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateClientRequest): ResponseEntity<ClientResponse> {
        val client = clientService.create(request)
        return ResponseEntity.created(URI.create("/api/clients/${client.id}"))
            .body(client.toResponse())
    }

    @GetMapping
    fun list(@RequestParam(required = false) companyId: Long?): List<ClientResponse> =
        clientService.list(companyId).map { it.toResponse() }

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): ClientResponse = clientService.get(id).toResponse()

    @GetMapping("/search/{customerCode}")
    fun search(@PathVariable customerCode: String): CustomerDetailResponse =
        clientService.findByCustomerCode(customerCode)

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateClientRequest
    ): ClientResponse = clientService.update(id, request).toResponse()

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        clientService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
