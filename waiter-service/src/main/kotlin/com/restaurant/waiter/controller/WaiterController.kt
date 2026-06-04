package com.restaurant.waiter.controller

import com.restaurant.waiter.service.WaiterService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@CrossOrigin(origins = ["*"])
class WaiterController(
    private val waiterService: WaiterService,
) {
    /** GET /restaurant/{restaurantId}/delivery/pending — dishes waiting to be carried to the table */
    @GetMapping("/restaurant/{restaurantId}/delivery/pending")
    fun getPending(
        @PathVariable restaurantId: Long,
    ): ResponseEntity<List<DeliveryResponse>> = ResponseEntity.ok(waiterService.getPendingDeliveries(restaurantId).map { it.toResponse() })

    /** PUT /restaurant/{restaurantId}/delivery/{id}/serve — waiter marks dish as delivered */
    @PutMapping("/restaurant/{restaurantId}/delivery/{id}/serve")
    fun serve(
        @PathVariable restaurantId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<DeliveryResponse> = ResponseEntity.ok(waiterService.markDelivered(restaurantId, id).toResponse())
}
