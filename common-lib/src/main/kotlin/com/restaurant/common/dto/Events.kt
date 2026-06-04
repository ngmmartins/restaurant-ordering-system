package com.restaurant.common.dto

import com.fasterxml.jackson.annotation.JsonFormat
import java.time.LocalDateTime

/** Published by ordering-service when a guest places an order. */
data class OrderPlacedEvent(
    val orderId: Long,
    val restaurantId: Long,
    val tableNumber: Int,
    val items: List<OrderItemDto>,
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    val placedAt: LocalDateTime = LocalDateTime.now(),
)

/** Published by kitchen-service when a cook marks a dish as ready. */
data class DishReadyEvent(
    val orderId: Long,
    val restaurantId: Long,
    val tableNumber: Int,
    val orderItemId: Long,
    val menuItemName: String,
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    val readyAt: LocalDateTime = LocalDateTime.now(),
)

/** Published by waiter-service when a dish is delivered to the table. */
data class DishServedEvent(
    val restaurantId: Long,
    val orderId: Long,
    val tableNumber: Int,
    val orderItemId: Long,
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    val servedAt: LocalDateTime = LocalDateTime.now(),
)

data class OrderItemDto(
    val orderItemId: Long,
    val menuItemId: Long,
    val menuItemName: String,
    val quantity: Int,
)
