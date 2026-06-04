package com.restaurant.menu.controller

import com.restaurant.menu.entity.MenuCategory
import com.restaurant.menu.entity.MenuItem
import java.math.BigDecimal

data class MenuItemResponse(
    val id: Long,
    val restaurantId: Long,
    val name: String,
    val description: String,
    val price: BigDecimal,
    val category: MenuCategory,
    val available: Boolean,
)

fun MenuItem.toResponse(): MenuItemResponse =
    MenuItemResponse(
        id = id,
        restaurantId = restaurantId,
        name = name,
        description = description,
        price = price,
        category = category,
        available = available,
    )

