package com.tavola.domain.time

/** The current time in milliseconds since the epoch. It is injected so a test can fix it instead of depending on the device's clock. */
fun interface NowProvider {
    fun nowMillis(): Long
}
