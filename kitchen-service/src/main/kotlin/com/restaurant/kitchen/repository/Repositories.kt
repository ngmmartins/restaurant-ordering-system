package com.restaurant.kitchen.repository

import com.restaurant.kitchen.entity.KitchenTicket
import com.restaurant.kitchen.entity.KitchenTicketItem
import com.restaurant.kitchen.entity.TicketStatus
import org.springframework.data.jpa.repository.JpaRepository

interface KitchenTicketRepository : JpaRepository<KitchenTicket, Long> {
    fun findByRestaurantIdAndStatusIn(
        restaurantId: Long,
        statuses: List<TicketStatus>,
    ): List<KitchenTicket>

    fun findByOrderIdAndRestaurantId(
        orderId: Long,
        restaurantId: Long,
    ): KitchenTicket?

    fun findByIdAndRestaurantId(
        id: Long,
        restaurantId: Long,
    ): KitchenTicket?
}

interface KitchenTicketItemRepository : JpaRepository<KitchenTicketItem, Long>
