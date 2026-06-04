package com.restaurant.ordering.controller

import com.restaurant.ordering.entity.Order
import com.restaurant.ordering.entity.OrderItem
import com.restaurant.ordering.entity.OrderStatus
import java.time.LocalDateTime

data class OrderItemResponse(
    val id: Long,
    val menuItemId: Long,
    val menuItemName: String,
    val quantity: Int,
    val status: OrderStatus,
)

data class OrderResponse(
    val id: Long,
    val restaurantId: Long,
    val tableNumber: Int,
    val status: OrderStatus,
    val placedAt: LocalDateTime,
    val updatedAt: LocalDateTime,
    val items: List<OrderItemResponse>,
)

fun Order.toResponse(): OrderResponse =
    OrderResponse(
        id = id,
        restaurantId = restaurantId,
        tableNumber = tableNumber,
        status = status,
        placedAt = placedAt,
        updatedAt = updatedAt,
        items = items.map { it.toResponse() },
    )

private fun OrderItem.toResponse(): OrderItemResponse =
    OrderItemResponse(
        id = id,
        menuItemId = menuItemId,
        menuItemName = menuItemName,
        quantity = quantity,
        status = status,
    )

