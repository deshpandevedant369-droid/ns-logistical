package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.api.dto.CreateUserRequest
import com.nstechnologies.fleet.api.dto.UpdateUserRequest
import com.nstechnologies.fleet.api.dto.UserResponse
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.service.UserService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import javax.validation.Valid

@RestController
@RequestMapping("/api/users")
class UserController(private val userService: UserService) {
    @GetMapping
    fun list(@RequestParam companyId: Long): List<UserResponse> =
        userService.list(companyId).map { it.toResponse() }

    @PostMapping
    fun create(
        @RequestParam companyId: Long,
        @Valid @RequestBody request: CreateUserRequest
    ): UserResponse = userService.create(companyId, request).toResponse()

    @PutMapping("/{id}")
    fun update(
        @RequestParam companyId: Long,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest
    ): UserResponse = userService.update(companyId, id, request).toResponse()
}
