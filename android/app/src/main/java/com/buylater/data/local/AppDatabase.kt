package com.buylater.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.buylater.data.local.dao.ProductDao
import com.buylater.data.local.dao.ShoppingListDao
import com.buylater.data.local.entity.ProductEntity
import com.buylater.data.local.entity.ProductListCrossRef
import com.buylater.data.local.entity.ShoppingListEntity

@Database(
    entities = [
        ProductEntity::class,
        ShoppingListEntity::class,
        ProductListCrossRef::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun shoppingListDao(): ShoppingListDao

    companion object {
        const val DB_NAME = "buylater_v2.db"

        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME,
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        db.execSQL(DefaultList.INSERT_SQL)
                    }
                })
                .build()
        }
    }
}
