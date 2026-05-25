package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CompanyOverviewResponse
import com.nstechnologies.fleet.api.dto.CompanyResponse
import com.nstechnologies.fleet.api.dto.CreateCompanyRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.service.CompanyService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import javax.validation.Valid

@RestController
@RequestMapping("/api/companies")
class CompanyController(private val companyService: CompanyService) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateCompanyRequest): ResponseEntity<CompanyResponse> {
        val company = companyService.create(request)
        return ResponseEntity.created(URI.create("/api/companies/${company.id}"))
            .body(company.toResponse())
    }

    @GetMapping
    fun list(): List<CompanyResponse> = companyService.list().map { it.toResponse() }

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): CompanyResponse = companyService.get(id).toResponse()

    @GetMapping("/{id}/overview")
    fun overview(@PathVariable id: Long): CompanyOverviewResponse = companyService.overview(id)
}
