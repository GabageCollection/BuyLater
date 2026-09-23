package com.buylater.data.di

import android.content.Context
import com.buylater.data.local.AppDatabase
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

/**
 * 数据层 DI。偏好/存储类（SettingsPreferences、FilterPreferences、FestivalDateStore、
 * ReminderDeliveryStore）均为 @Singleton @Inject constructor，由 Hilt 直接构造，无需在此声明。
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.build(context)
    }

    @Provides
    @Singleton
    fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()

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
}
