package com.tavola.data.time

import com.tavola.domain.time.NowProvider
import javax.inject.Inject

/** The time according to the clock of the device. */
internal class SystemNowProvider @Inject constructor() : NowProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
