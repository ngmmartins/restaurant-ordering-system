package com.restaurant.menu.repository

import com.restaurant.menu.entity.MenuItem
import org.springframework.data.jpa.repository.JpaRepository

interface MenuItemRepository : JpaRepository<MenuItem, Long> {
    fun findByRestaurantIdAndAvailableTrue(restaurantId: Long): List<MenuItem>
    fun findByIdAndRestaurantId(id: Long, restaurantId: Long): MenuItem?
}

