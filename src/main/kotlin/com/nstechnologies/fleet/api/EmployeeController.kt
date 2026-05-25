package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CreateEmployeeRequest
import com.nstechnologies.fleet.api.dto.EmployeeResponse
import com.nstechnologies.fleet.api.dto.UpdateEmployeeRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.service.EmployeeService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import javax.validation.Valid

@RestController
@RequestMapping("/api/employees")
class EmployeeController(private val employeeService: EmployeeService) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateEmployeeRequest): ResponseEntity<EmployeeResponse> {
        val employee = employeeService.create(request)
        return ResponseEntity.created(URI.create("/api/employees/${employee.id}"))
            .body(employee.toResponse())
    }

    @GetMapping
    fun list(@RequestParam(required = false) companyId: Long?): List<EmployeeResponse> =
        employeeService.list(companyId).map { it.toResponse() }

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateEmployeeRequest
    ): EmployeeResponse = employeeService.update(id, request).toResponse()

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        employeeService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
