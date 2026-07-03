package com.buylater.domain.usecase

import com.buylater.data.repository.ProductRepository
import com.buylater.domain.model.ListSortRule
import com.buylater.domain.model.ShoppingList
import java.util.UUID
import javax.inject.Inject

class CreateListUseCase @Inject constructor(
    private val productRepository: ProductRepository,
) {
    suspend operator fun invoke(
        name: String,
        colorHex: String = "0xFF0A84FF",
        budgetCap: Double? = null,
        sortRule: ListSortRule = ListSortRule.CREATED_DESC,
        description: String? = null,
    ): ShoppingList {
        val list = ShoppingList(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            iconName = "list",
            colorHex = colorHex,
            budgetCap = budgetCap,
            sortRule = sortRule,
            description = description?.trim(),
        )
        productRepository.insertList(list)
        return list
    }
}
