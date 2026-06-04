package com.restaurant.common.config

/**
 * Central RabbitMQ topology constants.
 * All services reference these to guarantee consistent naming.
 */
object RabbitMQConstants {
    // ── Exchanges ─────────────────────────────────────────────────────────────

    /** Main topic exchange — all restaurant events flow through here. */
    const val EXCHANGE = "restaurant.topic"

    /** Dead-letter exchange — receives nacked/expired messages. */
    const val DLX = "restaurant.dlx"

    // ── Routing keys ──────────────────────────────────────────────────────────
    const val RK_ORDER_PLACED = "order.placed"
    const val RK_DISH_READY = "dish.ready"
    const val RK_DISH_SERVED = "dish.served"

    // ── Live queues ───────────────────────────────────────────────────────────
    const val Q_ORDER_PLACED = "order.placed.queue"
    const val Q_DISH_READY = "dish.ready.queue"
    const val Q_DISH_SERVED = "dish.served.queue"

    // ── Dead-letter queues ────────────────────────────────────────────────────
    const val Q_ORDER_PLACED_DLQ = "order.placed.dlq"
    const val Q_DISH_READY_DLQ = "dish.ready.dlq"
    const val Q_DISH_SERVED_DLQ = "dish.served.dlq"
}
