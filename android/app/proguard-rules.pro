# ---------- 通用 ----------
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# ---------- Kotlin ----------
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# ---------- kotlinx.serialization ----------
# JSON 备份（data/backup）依赖序列化元数据；即使当前为手写序列化，也保留规则防止后续切换反射序列化时崩溃
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.buylater.**$$serializer { *; }
-keepclassmembers class com.buylater.** {
    *** Companion;
}
-keepclasseswithmembers class com.buylater.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ---------- 备份与实体 ----------
# 备份读写直接访问这些类的字段/构造器，保留名称防止 JSON 键错位
-keep class com.buylater.data.backup.** { *; }
-keep class com.buylater.data.local.entity.** { *; }
-keep class com.buylater.data.local.SettingsSnapshot { *; }
-keep class com.buylater.data.local.FestivalDateSnapshot { *; }

# ---------- Room ----------
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# ---------- WorkManager ----------
# 保留 Worker 构造器，防止反射实例化失败
-keepclassmembers class * extends androidx.work.ListenableWorker {
    <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ---------- Hilt ----------
# Hilt 依赖自带 consumer rules，这里仅防御性保留生成类
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel { *; }
-dontwarn dagger.hilt.**

# ---------- Compose ----------
# Compose 编译器已注入所需规则；保留运行时反射用到的函数引用
-dontwarn androidx.compose.**
