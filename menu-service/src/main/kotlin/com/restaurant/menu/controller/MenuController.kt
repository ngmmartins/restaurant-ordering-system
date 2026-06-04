package com.restaurant.menu.controller

import com.restaurant.common.exception.NotFoundException
import com.restaurant.menu.service.MenuService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.concurrent.CompletableFuture

@RestController
@RequestMapping("/restaurant/{restaurantId}/menu")
@CrossOrigin(origins = ["*"])
class MenuController(
    private val menuService: MenuService,
) {
    /** GET /menu — list all available menu items */
    @GetMapping
    fun listMenu(
        @PathVariable restaurantId: Long,
    ): CompletableFuture<ResponseEntity<List<MenuItemResponse>>> =
        menuService.findAvailable(restaurantId).thenApply {
            ResponseEntity.ok(
                it.map { item ->
                    item.toResponse()
                },
            )
        }

    /** GET /menu/{id} — single item detail */
    @GetMapping("/{id}")
    fun getItem(
        @PathVariable restaurantId: Long,
        @PathVariable id: Long,
    ): CompletableFuture<ResponseEntity<MenuItemResponse>> =
        menuService.findById(restaurantId, id).thenApply { item ->
            item ?: throw NotFoundException("Menu item with id $id not found")
            ResponseEntity.ok(item.toResponse())
        }
}
