package com.restaurant.waiter.listener

import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.DishReadyEvent
import com.restaurant.waiter.entity.Delivery
import com.restaurant.waiter.repository.DeliveryRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class DishReadyListener(private val deliveryRepo: DeliveryRepository) {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Creates a Delivery record when a dish is ready to be carried to the table.
     * Idempotent: if orderItemId already exists, skip.
     * On error: retries 3×, then nacks → dish.ready.dlq.
     */
    @RabbitListener(queues = [RabbitMQConstants.Q_DISH_READY])
    @Retryable(maxAttempts = 3, backoff = Backoff(delay = 1000, multiplier = 2.0))
    @Transactional
    fun onDishReady(event: DishReadyEvent) {
        log.info("DishReady received: orderId={}, item={}", event.orderId, event.menuItemName)

        if (deliveryRepo.findByOrderItemId(event.orderItemId) != null) {
            log.info("Idempotency: Delivery for orderItemId={} already exists, skipping", event.orderItemId)
            return
        }

        val delivery = Delivery(
            restaurantId = event.restaurantId,
            orderId      = event.orderId,
            tableNumber  = event.tableNumber,
            orderItemId  = event.orderItemId,
            menuItemName = event.menuItemName
        )
        deliveryRepo.save(delivery)
        log.info("Delivery created: id={} for order={}", delivery.id, event.orderId)
    }
}

