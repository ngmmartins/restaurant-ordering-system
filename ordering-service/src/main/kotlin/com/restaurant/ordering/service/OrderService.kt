package com.restaurant.ordering.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.restaurant.common.dto.OrderItemDto
import com.restaurant.common.dto.OrderPlacedEvent
import com.restaurant.common.exception.BadRequestException
import com.restaurant.ordering.client.MenuClient
import com.restaurant.ordering.entity.Order
import com.restaurant.ordering.entity.OrderItem
import com.restaurant.ordering.entity.OutboxEvent
import com.restaurant.ordering.entity.RestaurantTable
import com.restaurant.ordering.entity.TableStatus
import com.restaurant.ordering.repository.OrderRepository
import com.restaurant.ordering.repository.OutboxEventRepository
import com.restaurant.ordering.repository.RestaurantTableRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderService(
    private val tableRepo: RestaurantTableRepository,
    private val orderRepo: OrderRepository,
    private val outboxRepo: OutboxEventRepository,
    private val objectMapper: ObjectMapper,
    private val menuClient: MenuClient,
) {
    /**
     * Places a new order.
     * The order + outbox event are saved atomically in a single transaction.
     * This is the Outbox Pattern — RabbitMQ publishing happens separately via the scheduler.
     */
    @Transactional
    fun placeOrder(
        restaurantId: Long,
        tableNumber: Int,
        items: List<OrderItemRequest>,
    ): Order {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        if (items.isEmpty()) throw BadRequestException("Order must contain at least one item")
        if (tableNumber <= 0) throw BadRequestException("Table number must be positive")
        val table =
            tableRepo.findByRestaurantIdAndTableNumber(restaurantId, tableNumber)
                ?: RestaurantTable(restaurantId = restaurantId, tableNumber = tableNumber, status = TableStatus.OCCUPIED)
                    .also { tableRepo.save(it) }

        table.status = TableStatus.OCCUPIED
        tableRepo.save(table)

        val order = Order(restaurantId = restaurantId, tableNumber = tableNumber)
        val savedOrder = orderRepo.save(order)

        val orderItems =
            items.map { req ->
                val menuItem = menuClient.getMenuItem(restaurantId, req.menuItemId)
                OrderItem(
                    order = savedOrder,
                    menuItemId = req.menuItemId,
                    menuItemName = menuItem.name,
                    quantity = req.quantity,
                )
            }
        savedOrder.items.addAll(orderItems)
        orderRepo.save(savedOrder)

        // ── Outbox: serialise event and store atomically with the order ────────
        // Reload order to get generated IDs for the items
        val reloadedOrder = orderRepo.findById(savedOrder.id).orElseThrow()
        val event =
            OrderPlacedEvent(
                orderId = reloadedOrder.id,
                restaurantId = restaurantId,
                tableNumber = tableNumber,
                items =
                    reloadedOrder.items.map { item ->
                        OrderItemDto(
                            orderItemId = item.id,
                            menuItemId = item.menuItemId,
                            menuItemName = item.menuItemName,
                            quantity = item.quantity,
                        )
                    },
            )
        outboxRepo.save(
            OutboxEvent(
                eventType = "OrderPlacedEvent",
                payload = objectMapper.writeValueAsString(event),
            ),
        )

        return reloadedOrder
    }

    @Transactional(readOnly = true)
    fun getOrder(
        restaurantId: Long,
        orderId: Long,
    ): Order? {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        if (orderId <= 0) throw BadRequestException("Order id must be positive")
        return orderRepo.findByIdAndRestaurantId(orderId, restaurantId)
    }

    @Transactional(readOnly = true)
    fun getOrdersByTable(
        restaurantId: Long,
        tableNumber: Int,
    ): List<Order> {
        if (restaurantId <= 0) throw BadRequestException("Restaurant id must be positive")
        if (tableNumber <= 0) throw BadRequestException("Table number must be positive")
        return orderRepo.findByRestaurantIdAndTableNumber(restaurantId, tableNumber)
    }
}

// ── Request DTO ────────────────────────────────────────────────────────────────

data class OrderItemRequest(
    val menuItemId: Long,
    val quantity: Int = 1,
)
