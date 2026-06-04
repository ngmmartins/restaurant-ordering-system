package com.restaurant.ordering.controller

import com.restaurant.common.exception.NotFoundException
import com.restaurant.ordering.service.OrderItemRequest
import com.restaurant.ordering.service.OrderService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

data class PlaceOrderRequest(
    val items: List<OrderItemRequest>,
)

@RestController
@CrossOrigin(origins = ["*"])
class OrderController(
    private val orderService: OrderService,
) {
    /** POST /restaurant/{restaurantId}/table/{tableNumber}/order — guest places a new order */
    @PostMapping("/restaurant/{restaurantId}/table/{tableNumber}/order")
    fun placeOrder(
        @PathVariable restaurantId: Long,
        @PathVariable tableNumber: Int,
        @RequestBody request: PlaceOrderRequest,
    ): ResponseEntity<OrderResponse> {
        val order = orderService.placeOrder(restaurantId, tableNumber, request.items)
        return ResponseEntity.ok(order.toResponse())
    }

    /** GET /restaurant/{restaurantId}/table/{tableNumber}/order — all orders for a table */
    @GetMapping("/restaurant/{restaurantId}/table/{tableNumber}/order")
    fun getTableOrders(
        @PathVariable restaurantId: Long,
        @PathVariable tableNumber: Int,
    ): ResponseEntity<List<OrderResponse>> =
        ResponseEntity.ok(
            orderService.getOrdersByTable(restaurantId, tableNumber).map {
                it.toResponse()
            },
        )

    /** GET /restaurant/{restaurantId}/order/{orderId} — order detail with per-item status (guest polls this) */
    @GetMapping("/restaurant/{restaurantId}/order/{orderId}")
    fun getOrder(
        @PathVariable restaurantId: Long,
        @PathVariable orderId: Long,
    ): ResponseEntity<OrderResponse> {
        val order =
            orderService.getOrder(restaurantId, orderId)
                ?: throw NotFoundException("Order with id $orderId not found")
        return ResponseEntity.ok(order.toResponse())
    }
}
