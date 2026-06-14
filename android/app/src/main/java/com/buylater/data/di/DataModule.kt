package com.buylater.data.di

import android.content.Context
import androidx.room.Room
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.dao.BudgetDao
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.seedData
import com.buylater.data.repository.BudgetRepository
import com.buylater.data.repository.BudgetRepositoryImpl
import com.buylater.data.repository.ProductRepository
import com.buylater.data.repository.ProductRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "buylater.db"
        ).fallbackToDestructiveMigration()
            .build()
            .also { db ->
                CoroutineScope(Dispatchers.IO).launch {
                    seedData(db)
                }
            }
    }

    @Provides
    @Singleton
    fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()

    @Provides
    @Singleton
    fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()

    @Provides
    @Singleton
    fun provideProductRepository(impl: ProductRepositoryImpl): ProductRepository = impl

    @Provides
    @Singleton
    fun provideBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository = impl
}
