package com.tavola.core.testing.fake

import com.tavola.domain.time.NowProvider

/** A [NowProvider] for tests: it always says [millis], which a test moves to make time pass. */
class FixedNowProvider(var millis: Long = 0) : NowProvider {
    override fun nowMillis(): Long = millis
}
