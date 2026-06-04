package com.restaurant.kitchen.service

import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.DishReadyEvent
import com.restaurant.common.exception.BadRequestException
import com.restaurant.common.exception.NotFoundException
import com.restaurant.kitchen.entity.KitchenTicket
import com.restaurant.kitchen.entity.KitchenTicketItem
import com.restaurant.kitchen.entity.TicketItemStatus
import com.restaurant.kitchen.entity.TicketStatus
import com.restaurant.kitchen.repository.KitchenTicketItemRepository
import com.restaurant.kitchen.repository.KitchenTicketRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class KitchenService(
    private val ticketRepo: KitchenTicketRepository,
    private val itemRepo: KitchenTicketItemRepository,
    private val rabbitTemplate: RabbitTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun getOpenTickets(restaurantId: Long): List<KitchenTicket> {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        return ticketRepo.findByRestaurantIdAndStatusIn(restaurantId, listOf(TicketStatus.OPEN, TicketStatus.PARTIALLY_DONE))
    }

    fun getTicket(
        restaurantId: Long,
        ticketId: Long,
    ): KitchenTicket? {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        if (ticketId <= 0) throw BadRequestException("Ticket id must be positive")
        return ticketRepo.findByIdAndRestaurantId(ticketId, restaurantId)
    }

    /**
     * Cook marks an item as DONE.
     * Publishing the DishReady event is done asynchronously — the HTTP response
     * is returned immediately while the event is sent in a virtual thread.
     */
    @Transactional
    fun markItemReady(
        restaurantId: Long,
        ticketId: Long,
        itemId: Long,
    ): KitchenTicketItem {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        val ticket =
            ticketRepo.findByIdAndRestaurantId(ticketId, restaurantId)
                ?: throw NotFoundException("Ticket $ticketId not found")
        val item =
            ticket.items.firstOrNull { it.id == itemId }
                ?: throw NotFoundException("Item $itemId not found")

        item.status = TicketItemStatus.DONE
        itemRepo.save(item)

        // Update ticket status
        val allDone = ticket.items.all { it.status == TicketItemStatus.DONE }
        ticket.status = if (allDone) TicketStatus.DONE else TicketStatus.PARTIALLY_DONE
        ticketRepo.save(ticket)

        publishDishReadyAsync(ticket, item)
        return item
    }

    @Async
    fun publishDishReadyAsync(
        ticket: KitchenTicket,
        item: KitchenTicketItem,
    ) {
        try {
            val event =
                DishReadyEvent(
                    orderId = ticket.orderId,
                    restaurantId = ticket.restaurantId,
                    tableNumber = ticket.tableNumber,
                    orderItemId = item.orderItemId,
                    menuItemName = item.menuItemName,
                )
            rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE, RabbitMQConstants.RK_DISH_READY, event)
            log.info("DishReady published: orderId={}, item={}", ticket.orderId, item.menuItemName)
        } catch (ex: Exception) {
            log.error("Failed to publish DishReadyEvent for item {}: {}", item.id, ex.message, ex)
            // The cook can re-mark item if needed; for production add an outbox here too
        }
    }
}
