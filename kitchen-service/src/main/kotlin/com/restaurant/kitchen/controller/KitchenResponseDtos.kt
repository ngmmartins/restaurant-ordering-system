package com.restaurant.kitchen.controller

import com.restaurant.kitchen.entity.KitchenTicket
import com.restaurant.kitchen.entity.KitchenTicketItem
import com.restaurant.kitchen.entity.TicketItemStatus
import com.restaurant.kitchen.entity.TicketStatus
import java.time.LocalDateTime

data class KitchenTicketItemResponse(
    val id: Long,
    val orderItemId: Long,
    val menuItemId: Long,
    val menuItemName: String,
    val quantity: Int,
    val status: TicketItemStatus,
)

data class KitchenTicketResponse(
    val id: Long,
    val orderId: Long,
    val restaurantId: Long,
    val tableNumber: Int,
    val status: TicketStatus,
    val createdAt: LocalDateTime,
    val items: List<KitchenTicketItemResponse>,
)

fun KitchenTicket.toResponse(): KitchenTicketResponse =
    KitchenTicketResponse(
        id = id,
        orderId = orderId,
        restaurantId = restaurantId,
        tableNumber = tableNumber,
        status = status,
        createdAt = createdAt,
        items = items.map { it.toResponse() },
    )

fun KitchenTicketItem.toResponse(): KitchenTicketItemResponse =
    KitchenTicketItemResponse(
        id = id,
        orderItemId = orderItemId,
        menuItemId = menuItemId,
        menuItemName = menuItemName,
        quantity = quantity,
        status = status,
    )


