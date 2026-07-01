package com.buylater.data.repository

import com.buylater.data.local.dao.ProductDao
import com.buylater.domain.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
) : ProductRepository {

    override fun getAllProducts(): Flow<List<Product>> = productDao.getAllProducts().map { entities -> entities.map { it.toDomain() } }

    override fun getProductById(id: String): Flow<Product?> = productDao.getProductById(id).map { it?.toDomain() }

    override fun searchProducts(query: String): Flow<List<Product>> = productDao.searchProducts(query).map { entities -> entities.map { it.toDomain() } }

    override suspend fun insertProduct(product: Product) = productDao.insertProduct(product.toEntity())

    override suspend fun updateProduct(product: Product) = productDao.updateProduct(product.toEntity())

    override suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product.toEntity())
}
