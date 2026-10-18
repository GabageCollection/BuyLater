package com.buylater.core.util

import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppNow = staticCompositionLocalOf { Instant.now() }

@Singleton
class AppClock @Inject constructor() {
    private val current = MutableStateFlow(Instant.now())
    val now = current.asStateFlow()

    fun refresh(now: Instant = Instant.now()) {
        current.value = now
    }
}
