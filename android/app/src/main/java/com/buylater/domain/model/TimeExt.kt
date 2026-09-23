package com.buylater.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * `Instant` → 本地日期。
 *
 * ⚠️ 不要用 `LocalDate.ofInstant(instant, zone)`：它属于 Java 9+ API，
 * 在 Android 上要求 API 34，而本项目 minSdk = 26（且未开启 core library desugaring），
 * 低版本设备会在运行期抛 `NoSuchMethodError`。
 * `atZone(...).toLocalDate()` 自 API 26 起可用，是等价的替代。
 */
fun Instant.toLocalDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    atZone(zone).toLocalDate()
