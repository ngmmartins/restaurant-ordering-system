package com.restaurant.ordering.listener

import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.DishServedEvent
import com.restaurant.ordering.entity.OrderStatus
import com.restaurant.ordering.repository.OrderItemRepository
import com.restaurant.ordering.repository.OrderRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Component
class DishServedListener(
    private val orderRepo: OrderRepository,
    private val orderItemRepo: OrderItemRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Updates the OrderItem to SERVED when a waiter delivers a dish.
     * If all items in the order are SERVED, the order itself is marked SERVED.
     *
     * @RabbitListener with Spring Retry: 3 attempts with exponential backoff.
     * On exhaustion the message is nacked → DLQ (no message loss).
     */
    @RabbitListener(queues = [RabbitMQConstants.Q_DISH_SERVED])
    @Retryable(maxAttempts = 3, backoff = Backoff(delay = 1000, multiplier = 2.0))
    @Transactional
    fun onDishServed(event: DishServedEvent) {
        log.info(
            "DishServed received: restaurantId={}, orderId={}, orderItemId={}",
            event.restaurantId,
            event.orderId,
            event.orderItemId,
        )

        val item = orderItemRepo.findById(event.orderItemId).orElse(null)
        if (item == null) {
            log.warn("Idempotency: OrderItem {} not found, skipping", event.orderItemId)
            return
        }
        if (item.status == OrderStatus.SERVED) {
            log.info("Idempotency: OrderItem {} already SERVED, skipping", event.orderItemId)
            return
        }

        item.status = OrderStatus.SERVED
        orderItemRepo.save(item)

        // Promote the whole order to SERVED if every item is done
        val order = orderRepo.findByIdAndRestaurantId(event.orderId, event.restaurantId) ?: return
        val allServed = order.items.all { it.status == OrderStatus.SERVED }
        if (allServed) {
            order.status = OrderStatus.SERVED
            order.updatedAt = LocalDateTime.now()
            orderRepo.save(order)
            log.info("Order {} fully SERVED", order.id)
        }
    }
}
