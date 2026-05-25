package com.nstechnologies.fleet.service

import com.nstechnologies.fleet.api.dto.CreateClientRequest
import com.nstechnologies.fleet.api.dto.CustomerDetailResponse
import com.nstechnologies.fleet.api.dto.UpdateClientRequest
import com.nstechnologies.fleet.api.dto.toResponse
import com.nstechnologies.fleet.domain.BookingStatus
import com.nstechnologies.fleet.domain.Client
import com.nstechnologies.fleet.repository.BookingRepository
import com.nstechnologies.fleet.repository.ClientRepository
import com.nstechnologies.fleet.repository.CompanyRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import kotlin.random.Random

@Service
class ClientService(
    private val clientRepository: ClientRepository,
    private val companyRepository: CompanyRepository,
    private val bookingRepository: BookingRepository
) {
    private val customerCodeCharacters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    @Transactional
    fun create(request: CreateClientRequest): Client {
        val company = companyRepository.findById(request.companyId)
            .orElseThrow { NotFoundException("Company ${request.companyId} was not found") }
        val email = request.email.trim()
        if (clientRepository.existsByCompanyIdAndEmailIgnoreCase(request.companyId, email)) {
            throw ResourceConflictException("Customer email '$email' already exists for this company")
        }
        return clientRepository.save(
            Client(
                company = company,
                name = request.name.trim(),
                contactName = request.contactName.trim(),
                phone = request.phone.trim(),
                email = email,
                billingAddress = request.billingAddress.trim(),
                customerCode = generateCustomerCode()
            )
        )
    }

    @Transactional(readOnly = true)
    fun list(companyId: Long?): List<Client> =
        companyId?.let { clientRepository.findByCompanyId(it) } ?: clientRepository.findAll()

    @Transactional(readOnly = true)
    fun get(id: Long): Client = clientRepository.findById(id)
        .orElseThrow { NotFoundException("Client $id was not found") }

    @Transactional(readOnly = true)
    fun findByCustomerCode(code: String): CustomerDetailResponse {
        val client = clientRepository.findByCustomerCodeIgnoreCase(code.trim())
            .orElseThrow { NotFoundException("Customer ${code.trim()} was not found") }
        val shipments = bookingRepository.findByClientId(requireNotNull(client.id))
        return CustomerDetailResponse(
            customer = client.toResponse(),
            pastShipments = shipments.filter { it.status == BookingStatus.DELIVERED || it.status == BookingStatus.CANCELLED }.map { it.toResponse() },
            upcomingShipments = shipments.filter { it.status == BookingStatus.BOOKED || it.status == BookingStatus.IN_TRANSIT }.map { it.toResponse() }
        )
    }

    @Transactional
    fun update(id: Long, request: UpdateClientRequest): Client {
        val client = get(id)
        val email = request.email.trim()
        val companyId = client.company?.id
        if (companyId != null && email != client.email && clientRepository.existsByCompanyIdAndEmailIgnoreCase(companyId, email)) {
            throw ResourceConflictException("Customer email '$email' already exists for this company")
        }
        client.name = request.name.trim()
        client.contactName = request.contactName.trim()
        client.phone = request.phone.trim()
        client.email = email
        client.billingAddress = request.billingAddress.trim()
        return client
    }

    @Transactional
    fun delete(id: Long) {
        if (!clientRepository.existsById(id)) {
            throw NotFoundException("Client $id was not found")
        }
        clientRepository.deleteById(id)
    }

    private fun generateCustomerCode(): String {
        repeat(30) {
            val code = (1..6)
                .map { customerCodeCharacters[Random.nextInt(customerCodeCharacters.length)] }
                .joinToString("")
            if (!clientRepository.existsByCustomerCodeIgnoreCase(code)) {
                return code
            }
        }
        throw ResourceConflictException("Could not generate a unique customer code")
    }
}
