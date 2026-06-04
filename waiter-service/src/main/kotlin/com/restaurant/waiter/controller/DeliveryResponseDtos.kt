package com.restaurant.waiter.controller

import com.restaurant.waiter.entity.Delivery
import com.restaurant.waiter.entity.DeliveryStatus
import java.time.LocalDateTime

data class DeliveryResponse(
    val id: Long,
    val restaurantId: Long,
    val orderId: Long,
    val tableNumber: Int,
    val orderItemId: Long,
    val menuItemName: String,
    val status: DeliveryStatus,
    val createdAt: LocalDateTime,
    val deliveredAt: LocalDateTime?,
)

fun Delivery.toResponse(): DeliveryResponse =
    DeliveryResponse(
        id = id,
        restaurantId = restaurantId,
        orderId = orderId,
        tableNumber = tableNumber,
        orderItemId = orderItemId,
        menuItemName = menuItemName,
        status = status,
        createdAt = createdAt,
        deliveredAt = deliveredAt,
    )

