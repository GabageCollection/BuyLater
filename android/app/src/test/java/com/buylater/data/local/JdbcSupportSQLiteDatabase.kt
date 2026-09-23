package com.buylater.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.PreparedStatement

/**
 * 把 sqlite-jdbc 连接包装成 [SupportSQLiteDatabase]，让 JVM 单测可以直接执行
 * **生产的** `Migration` 对象，而不是在测试里抄一份迁移 SQL
 * （抄写版会随生产 SQL 漂移，测试却依然通过）。
 *
 * 用动态代理实现：本项目的迁移只用到 `execSQL`，其余方法一律抛异常，
 * 避免误以为"某个查询也被支持"。
 */
object JdbcSupportDatabase {

    fun wrap(conn: Connection): SupportSQLiteDatabase =
        Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args!![0] as String
                    val bindArgs = args.getOrNull(1) as? Array<*>
                    if (bindArgs.isNullOrEmpty()) {
                        conn.createStatement().use { it.execute(sql) }
                    } else {
                        conn.prepareStatement(sql).use { st ->
                            bindArgs.forEachIndexed { index, arg -> bind(st, index + 1, arg) }
                            st.execute()
                        }
                    }
                    null
                }
                "close" -> null // 连接由调用方管理
                "toString" -> "JdbcSupportDatabase"
                "hashCode" -> System.identityHashCode(conn)
                "equals" -> false
                else -> throw UnsupportedOperationException("JVM 迁移测试不支持 SupportSQLiteDatabase.${method.name}()")
            }
        } as SupportSQLiteDatabase

    private fun bind(st: PreparedStatement, index: Int, arg: Any?) {
        when (arg) {
            null -> st.setObject(index, null)
            is String -> st.setString(index, arg)
            is Int -> st.setInt(index, arg)
            is Long -> st.setLong(index, arg)
            is Double -> st.setDouble(index, arg)
            is Float -> st.setFloat(index, arg)
            is Boolean -> st.setBoolean(index, arg)
            is ByteArray -> st.setBytes(index, arg)
            else -> st.setObject(index, arg)
        }
    }
}
