package com.restaurant.ordering.repository

import com.restaurant.ordering.entity.Order
import com.restaurant.ordering.entity.OrderItem
import com.restaurant.ordering.entity.OutboxEvent
import com.restaurant.ordering.entity.RestaurantTable
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query

interface RestaurantTableRepository : JpaRepository<RestaurantTable, Long> {
    fun findByRestaurantIdAndTableNumber(
        restaurantId: Long,
        tableNumber: Int,
    ): RestaurantTable?
}

interface OrderRepository : JpaRepository<Order, Long> {
    fun findByRestaurantIdAndTableNumber(
        restaurantId: Long,
        tableNumber: Int,
    ): List<Order>

    fun findByIdAndRestaurantId(
        id: Long,
        restaurantId: Long,
    ): Order?
}

interface OrderItemRepository : JpaRepository<OrderItem, Long>

interface OutboxEventRepository : JpaRepository<OutboxEvent, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM OutboxEvent e WHERE e.status = 'PENDING' ORDER BY e.createdAt ASC")
    fun findPendingForProcessing(): List<OutboxEvent>
}
