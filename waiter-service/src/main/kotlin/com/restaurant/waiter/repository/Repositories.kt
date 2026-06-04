package com.restaurant.waiter.repository

import com.restaurant.waiter.entity.Delivery
import com.restaurant.waiter.entity.DeliveryStatus
import org.springframework.data.jpa.repository.JpaRepository

interface DeliveryRepository : JpaRepository<Delivery, Long> {
    fun findByRestaurantIdAndStatus(restaurantId: Long, status: DeliveryStatus): List<Delivery>
    fun findByIdAndRestaurantId(id: Long, restaurantId: Long): Delivery?
    fun findByOrderItemId(orderItemId: Long): Delivery?
}

