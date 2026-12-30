package org.midorinext.android.adblock

import org.junit.Assert.assertEquals
import org.junit.Test

class AdBlockConfigurationTest {
    @Test
    fun siteOverrideWinsOverDefaultLevel() {
        val config = AdBlockConfiguration(
            level = BlockingLevel.TRACKERS_AND_ADS,
            siteLevels = mapOf("example.org" to BlockingLevel.OFF),
        )
        assertEquals(BlockingLevel.OFF, config.levelFor("https://example.org/page"))
        assertEquals(BlockingLevel.TRACKERS_AND_ADS, config.levelFor("https://other.org/page"))
    }
}
