package com.restaurant.kitchen

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.retry.annotation.EnableRetry

@SpringBootApplication
@EnableRetry
class KitchenServiceApplication

fun main(args: Array<String>) {
    runApplication<KitchenServiceApplication>(*args)
}

