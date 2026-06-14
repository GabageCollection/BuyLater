package com.buylater.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val type: String,    // "festival" 或 "monthly"
    val festivalTag: String?,
    val month: String?,
)
