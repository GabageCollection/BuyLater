package com.buylater.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CustomFestivalEntry(
    val id: String,
    val name: String,
    val date: String,
    val color: Long,
) {
    fun toFestival() = ShoppingFestival(id, name, date, color)
}
