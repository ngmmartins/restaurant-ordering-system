package com.restaurant.ordering.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.restaurant.common.config.RabbitMQConstants
import com.restaurant.common.dto.OrderPlacedEvent
import com.restaurant.ordering.entity.OutboxStatus
import com.restaurant.ordering.repository.OutboxEventRepository
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class OutboxRelayService(
    private val outboxRepo: OutboxEventRepository,
    private val rabbitTemplate: RabbitTemplate,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * Polls the outbox every 2 seconds.
     * For each PENDING event: publish → mark SENT.
     * On error: increment attempt counter; after 3 attempts mark FAILED.
     * This guarantees at-least-once delivery.
     */
    @Scheduled(fixedDelay = 2000)
    @Transactional
    fun relay() {
        val pending = outboxRepo.findPendingForProcessing()
        if (pending.isEmpty()) return

        for (event in pending) {
            try {
                val routingKey = routingKeyFor(event.eventType)
                // Deserialize JSON string back to object so RabbitMQ knows it's not a String type
                val eventObject =
                    when (event.eventType) {
                        "OrderPlacedEvent" -> objectMapper.readValue(event.payload, OrderPlacedEvent::class.java)
                        else -> throw IllegalArgumentException("Unknown event type: ${event.eventType}")
                    }
                rabbitTemplate.convertAndSend(RabbitMQConstants.EXCHANGE, routingKey, eventObject)
                event.status = OutboxStatus.SENT
                event.processedAt = LocalDateTime.now()
                log.info("Outbox: published {} (id={})", event.eventType, event.id)
            } catch (ex: Exception) {
                event.attempts++
                if (event.attempts >= 3) {
                    event.status = OutboxStatus.FAILED
                    log.error("Outbox: event id={} failed after 3 attempts — marked FAILED", event.id, ex)
                } else {
                    log.warn("Outbox: event id={} attempt {} failed, will retry", event.id, event.attempts, ex)
                }
            }
            outboxRepo.save(event)
        }
    }

    private fun routingKeyFor(eventType: String) =
        when (eventType) {
            "OrderPlacedEvent" -> RabbitMQConstants.RK_ORDER_PLACED
            else -> throw IllegalArgumentException("Unknown event type: $eventType")
        }
}
