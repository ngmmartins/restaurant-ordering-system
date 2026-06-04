package com.restaurant.waiter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

enum class DeliveryStatus { PENDING, DELIVERED }

@Entity
@Table(name = "deliveries")
class Delivery(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "restaurant_id", nullable = false)
    val restaurantId: Long = 1,
    @Column(nullable = false)
    val orderId: Long = 0,
    @Column(nullable = false)
    val tableNumber: Int = 0,
    /** Idempotency key — matches OrderItem id in ordering-service */
    @Column(nullable = false, unique = true)
    val orderItemId: Long = 0,
    @Column(nullable = false)
    val menuItemName: String = "",
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: DeliveryStatus = DeliveryStatus.PENDING,
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var deliveredAt: LocalDateTime? = null,
)
