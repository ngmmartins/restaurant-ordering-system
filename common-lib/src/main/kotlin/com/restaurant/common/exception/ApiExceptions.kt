package com.restaurant.common.exception

sealed class ApiException(message: String) : RuntimeException(message)

class NotFoundException(message: String) : ApiException(message)

class BadRequestException(message: String) : ApiException(message)

