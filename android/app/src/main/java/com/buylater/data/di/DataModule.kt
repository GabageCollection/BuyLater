package com.buylater.data.di

import android.content.Context
import com.buylater.data.local.AppDatabase
import com.buylater.data.local.FestivalDateStore
import com.buylater.data.local.FilterPreferences
import com.buylater.data.local.SettingsPreferences
import com.buylater.data.local.dao.BudgetDao
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.domain.repository.FestivalRepository
import com.buylater.data.repository.FestivalRepositoryImpl
import com.buylater.domain.repository.ProductRepository
import com.buylater.data.repository.ProductRepositoryImpl
import com.buylater.domain.repository.ShoppingListRepository
import com.buylater.data.repository.ShoppingListRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()

    @Provides
    @Singleton
    fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()

    @Provides
    @Singleton
    fun provideShoppingListDao(db: AppDatabase): ShoppingListDao = db.shoppingListDao()

    @Provides
    @Singleton
    fun provideProductRepository(impl: ProductRepositoryImpl): ProductRepository = impl

    @Provides
    @Singleton
    fun provideShoppingListRepository(impl: ShoppingListRepositoryImpl): ShoppingListRepository = impl

    @Provides
    @Singleton
    fun provideFestivalRepository(impl: FestivalRepositoryImpl): FestivalRepository = impl

    @Provides
    @Singleton
    fun provideFestivalDateStore(@ApplicationContext context: Context): FestivalDateStore {
        return FestivalDateStore(context)
    }

    @Provides
    @Singleton
    fun provideFilterPreferences(@ApplicationContext context: Context): FilterPreferences {
        return FilterPreferences(context)
    }

    @Provides
    @Singleton
    fun provideSettingsPreferences(@ApplicationContext context: Context): SettingsPreferences {
        return SettingsPreferences(context)
    }
}
