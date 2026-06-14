package com.buylater.domain.model

data class Budget(
    val id: String,
    val name: String,
    val amount: Double,
    val type: BudgetType,
    val festivalTag: String?,
    val month: String?,
)

enum class BudgetType { FESTIVAL, MONTHLY }
