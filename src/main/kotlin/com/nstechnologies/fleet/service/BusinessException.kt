package com.nstechnologies.fleet.service

class NotFoundException(message: String) : RuntimeException(message)

class ResourceConflictException(message: String) : RuntimeException(message)

class InvalidStatusTransitionException(message: String) : RuntimeException(message)
