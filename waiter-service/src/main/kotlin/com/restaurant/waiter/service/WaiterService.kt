package com.restaurant.waiter.service

import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.DishServedEvent
import com.restaurant.common.exception.BadRequestException
import com.restaurant.common.exception.NotFoundException
import com.restaurant.waiter.entity.Delivery
import com.restaurant.waiter.entity.DeliveryStatus
import com.restaurant.waiter.repository.DeliveryRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class WaiterService(
    private val deliveryRepo: DeliveryRepository,
    private val rabbitTemplate: RabbitTemplate
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun getPendingDeliveries(restaurantId: Long): List<Delivery> {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        return deliveryRepo.findByRestaurantIdAndStatus(restaurantId, DeliveryStatus.PENDING)
    }

    @Transactional
    fun markDelivered(
        restaurantId: Long,
        deliveryId: Long,
    ): Delivery {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        val delivery = deliveryRepo.findByIdAndRestaurantId(deliveryId, restaurantId)
            ?: throw NotFoundException("Delivery $deliveryId not found")

        if (delivery.status == DeliveryStatus.DELIVERED) return delivery

        delivery.status = DeliveryStatus.DELIVERED
        delivery.deliveredAt = LocalDateTime.now()
        deliveryRepo.save(delivery)

        publishDishServedAsync(delivery)
        return delivery
    }

    @Async
    fun publishDishServedAsync(delivery: Delivery) {
        try {
            val event = DishServedEvent(
                restaurantId = delivery.restaurantId,
                orderId     = delivery.orderId,
                tableNumber = delivery.tableNumber,
                orderItemId = delivery.orderItemId
            )
            rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE, RabbitMQConstants.RK_DISH_SERVED, event)
            log.info("DishServed published: orderId={}, orderItemId={}", delivery.orderId, delivery.orderItemId)
        } catch (ex: Exception) {
            log.error("Failed to publish DishServedEvent for delivery {}: {}", delivery.id, ex.message, ex)
        }
    }
}

