package com.restaurant.kitchen.listener

import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.OrderPlacedEvent
import com.restaurant.kitchen.entity.KitchenTicket
import com.restaurant.kitchen.entity.KitchenTicketItem
import com.restaurant.kitchen.repository.KitchenTicketRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class OrderPlacedListener(
    private val ticketRepo: KitchenTicketRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Creates a KitchenTicket when an order is placed.
     * Idempotent: if a ticket for this orderId already exists it is skipped.
     * On error: Spring Retry retries 3× with exponential backoff.
     * After exhaustion: nack without requeue → message goes to order.placed.dlq.
     */
    @RabbitListener(queues = [RabbitMQConstants.Q_ORDER_PLACED])
    @Retryable(maxAttempts = 3, backoff = Backoff(delay = 1000, multiplier = 2.0))
    @Transactional
    fun onOrderPlaced(event: OrderPlacedEvent) {
        log.info(
            "OrderPlaced received: restaurantId={}, orderId={}, table={}",
            event.restaurantId,
            event.orderId,
            event.tableNumber,
        )

        if (ticketRepo.findByOrderIdAndRestaurantId(event.orderId, event.restaurantId) != null) {
            log.info("Idempotency: ticket for orderId={} already exists, skipping", event.orderId)
            return
        }

        val ticket =
            KitchenTicket(
                orderId = event.orderId,
                restaurantId = event.restaurantId,
                tableNumber = event.tableNumber,
            )
        event.items.forEach { dto ->
            ticket.items.add(
                KitchenTicketItem(
                    ticket = ticket,
                    orderItemId = dto.orderItemId,
                    menuItemId = dto.menuItemId,
                    menuItemName = dto.menuItemName,
                    quantity = dto.quantity,
                ),
            )
        }
        ticketRepo.save(ticket)
        log.info("KitchenTicket {} created for order {}", ticket.id, event.orderId)
    }
}
