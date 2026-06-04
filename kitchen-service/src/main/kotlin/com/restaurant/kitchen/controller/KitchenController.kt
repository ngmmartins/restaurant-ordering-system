package com.restaurant.kitchen.controller

import com.restaurant.common.exception.NotFoundException
import com.restaurant.kitchen.service.KitchenService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CrossOrigin
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@CrossOrigin(origins = ["*"])
class KitchenController(
    private val kitchenService: KitchenService,
) {
    /** GET /restaurant/{restaurantId}/ticket — open tickets for the kitchen display */
    @GetMapping("/restaurant/{restaurantId}/ticket")
    fun getOpenTickets(
        @PathVariable restaurantId: Long,
    ): ResponseEntity<List<KitchenTicketResponse>> = ResponseEntity.ok(kitchenService.getOpenTickets(restaurantId).map { it.toResponse() })

    /** GET /restaurant/{restaurantId}/ticket/{id} — single ticket detail */
    @GetMapping("/restaurant/{restaurantId}/ticket/{id}")
    fun getTicket(
        @PathVariable restaurantId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<KitchenTicketResponse> {
        val ticket =
            kitchenService.getTicket(restaurantId, id)
                ?: throw NotFoundException("Kitchen ticket with id $id not found")
        return ResponseEntity.ok(ticket.toResponse())
    }

    /** PUT /restaurant/{restaurantId}/ticket/{ticketId}/item/{itemId}/ready — cook marks a dish as done */
    @PutMapping("/restaurant/{restaurantId}/ticket/{ticketId}/item/{itemId}/ready")
    fun markReady(
        @PathVariable restaurantId: Long,
        @PathVariable ticketId: Long,
        @PathVariable itemId: Long,
    ): ResponseEntity<KitchenTicketItemResponse> =
        ResponseEntity.ok(kitchenService.markItemReady(restaurantId, ticketId, itemId).toResponse())
}
