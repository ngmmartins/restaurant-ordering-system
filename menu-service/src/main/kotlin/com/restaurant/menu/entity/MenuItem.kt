package com.restaurant.menu.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

enum class MenuCategory { STARTER, MAIN, DESSERT }

@Entity
@Table(name = "menu_items")
class MenuItem(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "restaurant_id", nullable = false)
    val restaurantId: Long = 1,
    @Column(nullable = false)
    val name: String = "",
    @Column(nullable = false)
    val description: String = "",
    @Column(nullable = false, precision = 10, scale = 2)
    val price: BigDecimal = BigDecimal.ZERO,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val category: MenuCategory = MenuCategory.MAIN,
    @Column(nullable = false)
    val available: Boolean = true,
)
