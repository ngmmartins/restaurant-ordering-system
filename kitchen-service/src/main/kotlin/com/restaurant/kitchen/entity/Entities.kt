package com.restaurant.kitchen.entity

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

enum class TicketStatus { OPEN, PARTIALLY_DONE, DONE }

enum class TicketItemStatus { QUEUED, DONE }

@Entity
@Table(
    name = "kitchen_tickets",
    uniqueConstraints = [UniqueConstraint(columnNames = ["restaurant_id", "order_id"])],
)
class KitchenTicket(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "order_id", nullable = false)
    val orderId: Long = 0,
    @Column(name = "restaurant_id", nullable = false)
    val restaurantId: Long = 1,
    @Column(nullable = false)
    val tableNumber: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TicketStatus = TicketStatus.OPEN,
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    @OneToMany(mappedBy = "ticket", cascade = [CascadeType.ALL], fetch = FetchType.EAGER)
    val items: MutableList<KitchenTicketItem> = mutableListOf(),
)

@Entity
@Table(name = "kitchen_ticket_items")
class KitchenTicketItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    var ticket: KitchenTicket? = null,
    /** Matches the OrderItem id in ordering-service — used as idempotency key */
    @Column(nullable = false, unique = true)
    val orderItemId: Long = 0,
    @Column(nullable = false)
    val menuItemId: Long = 0,
    @Column(nullable = false)
    val menuItemName: String = "",
    @Column(nullable = false)
    val quantity: Int = 1,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TicketItemStatus = TicketItemStatus.QUEUED,
)
