package com.buylater.data.backup

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * JSON 文本 ↔ Map 结构的 org.json 桥接层（org.json 为 Android 平台自带）。
 *
 * 所有校验逻辑在纯 Kotlin 的 [BackupSerializer] 中，本层只做格式转换，
 * 因此单元测试覆盖 [BackupSerializer] 即可。
 */
object BackupJson {

    fun toJson(data: BackupData): String =
        JSONObject(BackupSerializer.toMap(data)).toString(2)

    /**
     * @throws BackupFormatException 不是合法 JSON 或内容校验失败时
     */
    fun fromJson(text: String): BackupData {
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw BackupFormatException("备份文件无效：不是合法的 JSON 文件")
        }
        return BackupSerializer.fromMap(jsonObjectToMap(root))
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val result = LinkedHashMap<String, Any?>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = unwrap(obj.get(key))
        }
        return result
    }

    private fun unwrap(value: Any?): Any? = when (value) {
        null, JSONObject.NULL -> null
        is JSONObject -> jsonObjectToMap(value)
        is JSONArray -> List(value.length()) { unwrap(value.get(it)) }
        else -> value
    }
}
