plugins {
    id("com.android.application") version "8.13.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false
    id("com.google.devtools.ksp") version "2.2.20-2.0.4" apply false
    id("com.google.dagger.hilt.android") version "2.57.2" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20" apply false
    // kotlinx.serialization 编译器插件：没有它 @Serializable 不会生成 serializers，
    // 运行时调用会抛 SerializationException（JSON 备份与自定义购物节持久化都依赖它）
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.20" apply false
}
