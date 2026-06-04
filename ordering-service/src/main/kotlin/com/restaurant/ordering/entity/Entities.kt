package com.restaurant.ordering.entity

import com.fasterxml.jackson.annotation.JsonIgnore
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.LocalDateTime

// ── Table ─────────────────────────────────────────────────────────────────────

enum class TableStatus { FREE, OCCUPIED }

@Entity
@Table(
    name = "restaurant_tables",
    uniqueConstraints = [UniqueConstraint(columnNames = ["restaurant_id", "table_number"])],
)
class RestaurantTable(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "restaurant_id", nullable = false)
    val restaurantId: Long = 1,
    @Column(name = "table_number", nullable = false)
    val tableNumber: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TableStatus = TableStatus.FREE,
)

// ── Order ─────────────────────────────────────────────────────────────────────

enum class OrderStatus { RECEIVED, SERVED }

@Entity
@Table(name = "orders")
class Order(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "restaurant_id", nullable = false)
    val restaurantId: Long = 1,
    @Column(nullable = false)
    val tableNumber: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: OrderStatus = OrderStatus.RECEIVED,
    @Column(nullable = false)
    val placedAt: LocalDateTime = LocalDateTime.now(),
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], fetch = FetchType.EAGER)
    val items: MutableList<OrderItem> = mutableListOf(),
)

// ── OrderItem ─────────────────────────────────────────────────────────────────

@Entity
@Table(name = "order_items")
class OrderItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    var order: Order? = null,
    @Column(nullable = false)
    val menuItemId: Long = 0,
    @Column(nullable = false)
    val menuItemName: String = "",
    @Column(nullable = false)
    val quantity: Int = 1,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: OrderStatus = OrderStatus.RECEIVED,
)

// ── Outbox ────────────────────────────────────────────────────────────────────
// Guarantees at-least-once delivery: order + outbox row are saved in ONE transaction.
// A scheduler reads PENDING rows and publishes them to RabbitMQ, then marks SENT.

enum class OutboxStatus { PENDING, SENT, FAILED }

@Entity
@Table(name = "outbox_events")
class OutboxEvent(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(nullable = false)
    val eventType: String = "",
    /** JSON-serialised event payload */
    @Column(nullable = false, columnDefinition = "TEXT")
    val payload: String = "",
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: OutboxStatus = OutboxStatus.PENDING,
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var processedAt: LocalDateTime? = null,
    /** Retry counter — after 3 attempts the event is marked FAILED */
    @Column(nullable = false)
    var attempts: Int = 0,
)
