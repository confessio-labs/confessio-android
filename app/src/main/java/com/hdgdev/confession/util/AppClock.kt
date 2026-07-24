package com.hdgdev.confession.util

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface AppClock {
    val zoneId: ZoneId
    fun now(): Instant
    fun today(): LocalDate
}

class ConfessioClock(
    override val zoneId: ZoneId = ZoneId.of("Europe/Paris"),
    private val clock: Clock = Clock.system(zoneId)
) : AppClock {
    override fun now(): Instant = Instant.now(clock)
    override fun today(): LocalDate = LocalDate.now(clock)
}
