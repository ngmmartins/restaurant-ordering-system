package com.restaurant.ordering.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.kotlinModule
import com.restaurant.ordering.entity.RestaurantTable
import com.restaurant.ordering.repository.RestaurantTableRepository
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory
import org.springframework.amqp.rabbit.connection.ConnectionFactory
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.retry.annotation.EnableRetry

@Configuration
@EnableRetry
class AppConfig {

    @Bean
    fun objectMapper(): ObjectMapper = ObjectMapper().apply {
        registerModule(JavaTimeModule())
        registerModule(kotlinModule())
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }

    @Bean
    fun jsonMessageConverter(): JacksonJsonMessageConverter =
        JacksonJsonMessageConverter()

    /** Configure the AMQP listener factory to use JSON and manual ack */
    @Bean
    fun rabbitListenerContainerFactory(
        connectionFactory: ConnectionFactory,
        converter: JacksonJsonMessageConverter
    ): SimpleRabbitListenerContainerFactory =
        SimpleRabbitListenerContainerFactory().apply {
            setConnectionFactory(connectionFactory)
            setMessageConverter(converter)
            // nack without requeue on fatal error → message goes to DLQ
            setDefaultRequeueRejected(false)
        }

    /** Pre-seed 10 tables for the first 3 restaurants on startup */
    @Bean
    fun seedTables(repo: RestaurantTableRepository): CommandLineRunner = CommandLineRunner {
        if (repo.count() == 0L) {
            (1L..3L).forEach { restaurantId ->
                (1..10).forEach { tableNumber ->
                    repo.save(RestaurantTable(restaurantId = restaurantId, tableNumber = tableNumber))
                }
            }
        }
    }
}

