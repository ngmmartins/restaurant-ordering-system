package com.restaurant.menu.config

import com.restaurant.menu.entity.MenuCategory
import com.restaurant.menu.entity.MenuItem
import com.restaurant.menu.repository.MenuItemRepository
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import java.math.BigDecimal

@Configuration
@EnableAsync
class AppConfig {
    @Bean
    fun seedMenu(menuItemRepository: MenuItemRepository): CommandLineRunner =
        CommandLineRunner {
            if (menuItemRepository.count() == 0L) {
                val baseMenu =
                    listOf(
                        MenuItem(
                            name = "Caesar Salad",
                            description = "Romaine, croutons, parmesan, Caesar dressing",
                            price = BigDecimal("9.50"),
                            category = MenuCategory.STARTER,
                        ),
                        MenuItem(
                            name = "Margherita Pizza",
                            description = "San Marzano tomato, mozzarella, fresh basil",
                            price = BigDecimal("13.00"),
                            category = MenuCategory.MAIN,
                        ),
                        MenuItem(
                            name = "Pasta Carbonara",
                            description = "Spaghetti, guanciale, egg, pecorino, pepper",
                            price = BigDecimal("14.50"),
                            category = MenuCategory.MAIN,
                        ),
                        MenuItem(
                            name = "Beef Burger",
                            description = "200g beef patty, brioche bun, fries",
                            price = BigDecimal("16.00"),
                            category = MenuCategory.MAIN,
                        ),
                        MenuItem(
                            name = "Chocolate Fondant",
                            description = "Warm chocolate cake, vanilla ice cream",
                            price = BigDecimal("8.00"),
                            category = MenuCategory.DESSERT,
                        ),
                        MenuItem(
                            name = "Pastel de Nata",
                            description = "Portuguese egg custard tart pastry",
                            price = BigDecimal("1.50"),
                            category = MenuCategory.DESSERT,
                        ),
                )
                val menuByRestaurant =
                    (1L..3L).flatMap { restaurantId ->
                        baseMenu.map { item ->
                            MenuItem(
                                restaurantId = restaurantId,
                                name = item.name,
                                description = item.description,
                                price = item.price,
                                category = item.category,
                                available = item.available,
                            )
                        }
                    }
                menuItemRepository.saveAll(menuByRestaurant)
            }
        }
}
