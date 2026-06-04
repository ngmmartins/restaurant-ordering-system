package com.restaurant.common.config

import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.DirectExchange
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.context.annotation.Bean

/**
 * Declares the full RabbitMQ topology once, auto-imported by every service.
 *
 * Topology overview:
 *
 *   [restaurant.topic exchange]
 *       order.placed  ──► order.placed.queue   (consumer: kitchen-service)
 *       dish.ready    ──► dish.ready.queue     (consumer: waiter-service)
 *       dish.served   ──► dish.served.queue    (consumer: ordering-service)
 *
 *   On failure (3 retries exhausted) → nack → [restaurant.dlx]
 *       order.placed.dlq / dish.ready.dlq / dish.served.dlq
 *
 * All queues and exchanges are durable — messages survive broker restarts.
 */
@AutoConfiguration
@ConditionalOnClass(RabbitTemplate::class)
class RabbitMQTopologyConfig {
    // ── Exchanges ─────────────────────────────────────────────────────────────

    @Bean
    fun restaurantExchange(): TopicExchange = TopicExchange(RabbitMQConstants.EXCHANGE, true, false)

    @Bean
    fun deadLetterExchange(): DirectExchange = DirectExchange(RabbitMQConstants.DLX, true, false)

    // ── Live queues (with DLX reference) ──────────────────────────────────────

    @Bean
    fun orderPlacedQueue(): Queue =
        QueueBuilder
            .durable(RabbitMQConstants.Q_ORDER_PLACED)
            .withArgument("x-dead-letter-exchange", RabbitMQConstants.DLX)
            .withArgument("x-dead-letter-routing-key", RabbitMQConstants.Q_ORDER_PLACED_DLQ)
            .build()

    @Bean
    fun dishReadyQueue(): Queue =
        QueueBuilder
            .durable(RabbitMQConstants.Q_DISH_READY)
            .withArgument("x-dead-letter-exchange", RabbitMQConstants.DLX)
            .withArgument("x-dead-letter-routing-key", RabbitMQConstants.Q_DISH_READY_DLQ)
            .build()

    @Bean
    fun dishServedQueue(): Queue =
        QueueBuilder
            .durable(RabbitMQConstants.Q_DISH_SERVED)
            .withArgument("x-dead-letter-exchange", RabbitMQConstants.DLX)
            .withArgument("x-dead-letter-routing-key", RabbitMQConstants.Q_DISH_SERVED_DLQ)
            .build()

    // ── Dead-letter queues ─────────────────────────────────────────────────────

    @Bean fun orderPlacedDlq(): Queue = QueueBuilder.durable(RabbitMQConstants.Q_ORDER_PLACED_DLQ).build()

    @Bean fun dishReadyDlq(): Queue = QueueBuilder.durable(RabbitMQConstants.Q_DISH_READY_DLQ).build()

    @Bean fun dishServedDlq(): Queue = QueueBuilder.durable(RabbitMQConstants.Q_DISH_SERVED_DLQ).build()

    // ── Bindings: live queues → topic exchange ─────────────────────────────────

    @Bean
    fun orderPlacedBinding(
        orderPlacedQueue: Queue,
        restaurantExchange: TopicExchange,
    ): Binding = BindingBuilder.bind(orderPlacedQueue).to(restaurantExchange).with(RabbitMQConstants.RK_ORDER_PLACED)

    @Bean
    fun dishReadyBinding(
        dishReadyQueue: Queue,
        restaurantExchange: TopicExchange,
    ): Binding = BindingBuilder.bind(dishReadyQueue).to(restaurantExchange).with(RabbitMQConstants.RK_DISH_READY)

    @Bean
    fun dishServedBinding(
        dishServedQueue: Queue,
        restaurantExchange: TopicExchange,
    ): Binding = BindingBuilder.bind(dishServedQueue).to(restaurantExchange).with(RabbitMQConstants.RK_DISH_SERVED)

    // ── Bindings: DLQs → DLX ──────────────────────────────────────────────────

    @Bean
    fun orderPlacedDlqBinding(
        orderPlacedDlq: Queue,
        deadLetterExchange: DirectExchange,
    ): Binding = BindingBuilder.bind(orderPlacedDlq).to(deadLetterExchange).with(RabbitMQConstants.Q_ORDER_PLACED_DLQ)

    @Bean
    fun dishReadyDlqBinding(
        dishReadyDlq: Queue,
        deadLetterExchange: DirectExchange,
    ): Binding = BindingBuilder.bind(dishReadyDlq).to(deadLetterExchange).with(RabbitMQConstants.Q_DISH_READY_DLQ)

    @Bean
    fun dishServedDlqBinding(
        dishServedDlq: Queue,
        deadLetterExchange: DirectExchange,
    ): Binding = BindingBuilder.bind(dishServedDlq).to(deadLetterExchange).with(RabbitMQConstants.Q_DISH_SERVED_DLQ)
}
