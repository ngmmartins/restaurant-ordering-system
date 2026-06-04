package com.restaurant.menu.service

import com.restaurant.common.exception.BadRequestException
import com.restaurant.menu.entity.MenuItem
import com.restaurant.menu.repository.MenuItemRepository
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.util.concurrent.CompletableFuture

@Service
class MenuService(
    private val repo: MenuItemRepository,
) {
    @Async
    fun findAvailable(restaurantId: Long): CompletableFuture<List<MenuItem>> {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        return CompletableFuture.completedFuture(repo.findByRestaurantIdAndAvailableTrue(restaurantId))
    }

    @Async
    fun findById(
        restaurantId: Long,
        id: Long,
    ): CompletableFuture<MenuItem?> {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        return CompletableFuture.completedFuture(repo.findByIdAndRestaurantId(id, restaurantId))
    }
}
