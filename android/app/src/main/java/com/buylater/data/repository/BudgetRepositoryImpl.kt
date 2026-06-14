package com.buylater.data.repository

import com.buylater.data.local.dao.BudgetDao
import com.buylater.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val budgetDao: BudgetDao,
) : BudgetRepository {

    override fun getAllBudgets(): Flow<List<BudgetEntity>> = budgetDao.getAllBudgets()

    override suspend fun insertBudget(budget: BudgetEntity) = budgetDao.insertBudget(budget)

    override suspend fun updateBudget(budget: BudgetEntity) = budgetDao.updateBudget(budget)

    override suspend fun deleteBudget(budget: BudgetEntity) = budgetDao.deleteBudget(budget)
}
