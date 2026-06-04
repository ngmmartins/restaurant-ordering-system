package com.restaurant.ordering.client

import com.restaurant.common.exception.BadRequestException
import com.restaurant.common.exception.NotFoundException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body

data class MenuItemResponse(
    val id: Long,
    val name: String,
    val available: Boolean,
)

@Component
class MenuClient(
    @param:Value($$"${menu.service.url}") private val menuServiceUrl: String,
) {
    private val client =
        RestClient
            .builder()
            .baseUrl(menuServiceUrl)
            .build()

    /**
     * Fetches a menu item by ID.
     * Throws [NotFoundException] if not found (404) or unavailable.
     * Throws [BadRequestException] on other HTTP errors.
     */
    fun getMenuItem(
        restaurantId: Long,
        menuItemId: Long,
    ): MenuItemResponse =
        try {
            val item =
                client
                    .get()
                    .uri("/restaurant/{restaurantId}/menu/{id}", restaurantId, menuItemId)
                    .retrieve()
                    .body<MenuItemResponse>()
                    ?: throw NotFoundException("Menu item $menuItemId not found")

            if (!item.available) throw BadRequestException("Menu item '${item.name}' (id=$menuItemId) is not available")
            item
        } catch (ex: RestClientResponseException) {
            if (ex.statusCode.value() == 404) {
                throw NotFoundException("Menu item $menuItemId not found")
            } else {
                throw BadRequestException("Menu item $menuItemId cannot be used right now")
            }
        }
}
