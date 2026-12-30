package org.midorinext.android.sync

import mozilla.appservices.fxaclient.FxaServer
import mozilla.components.concept.sync.SyncEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperFoxFxaConfigTest {
    @Test
    fun defaultConfigUsesFenixClientIdWebChannelRedirectAndReleaseServer() {
        val config = HyperFoxFxaConfig.buildServerConfig()
        assertEquals(FxaServer.Release, config.server)
        assertEquals("a2270f727f45f648", config.clientId)
        assertEquals(
            "urn:ietf:wg:oauth:2.0:oob:oauth-redirect-webchannel",
            config.redirectUri,
        )
        assertNull(config.tokenServerUrlOverride)
    }

    @Test
    fun customTokenServerUrlKeepsReleaseFxaAndOverridesTokenServer() {
        val config = HyperFoxFxaConfig.buildServerConfig("  https://sync.example.com/1.0/sync/1.5/  ")
        assertEquals(FxaServer.Release, config.server)
        assertEquals("https://sync.example.com/1.0/sync/1.5", config.tokenServerUrlOverride)
    }

    @Test
    fun customFxaServerUrlUsesCustomServer() {
        val config = HyperFoxFxaConfig.buildServerConfig("https://fxa.example.com/")
        assertEquals(FxaServer.Custom("https://fxa.example.com"), config.server)
        assertNull(config.tokenServerUrlOverride)
    }

    @Test
    fun pairingUrlValidationSupportsLegacySuppAndPairingV2Formats() {
        assertTrue(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://accounts.firefox.com/pair/supp#channel_id=abc&channel_key=xyz",
            ),
        )
        assertTrue(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://accounts.firefox.com/pair?utm_content=DTM_SYNC_PAIR_V2#channel_id=abc&channel_key=xyz&v=2",
            ),
        )
        assertTrue(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://accounts.firefox.com/pair#channel_id=abc&channel_key=xyz",
            ),
        )
        assertFalse(
            HyperFoxFxaConfig.isValidPairingUrl(
                "http://accounts.firefox.com/pair/supp#channel_id=abc&channel_key=xyz",
            ),
        )
        assertFalse(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://accounts.firefox.com/pair/supp#",
            ),
        )
        assertFalse(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://accounts.firefox.com/pair?utm_content=DTM_SYNC_PAIR_V2#only_foo=bar",
            ),
        )
        assertFalse(
            HyperFoxFxaConfig.isValidPairingUrl(
                "https://evil.example.com/pair/supp#channel_id=abc&channel_key=xyz",
            ),
        )
        assertTrue(
            HyperFoxFxaConfig.isValidPairingUrl(
                url = "https://fxa.example.com/pair?utm_content=DTM_SYNC_PAIR_V2#channel_id=abc&channel_key=xyz&v=2",
                customServerUrl = "https://fxa.example.com",
            ),
        )
    }

    @Test
    fun protectedFxaUrlsCoverAccountsHostRedirectsAndCustomFxaHost() {
        assertTrue(HyperFoxFxaConfig.isProtectedFxaUrl("https://accounts.firefox.com/oauth/"))
        assertTrue(HyperFoxFxaConfig.isProtectedFxaUrl(HyperFoxFxaConfig.REDIRECT_URL_WEBCHANNEL))
        assertTrue(HyperFoxFxaConfig.isProtectedFxaUrl(HyperFoxFxaConfig.REDIRECT_URL_OAUTH))
        assertTrue(
            HyperFoxFxaConfig.isProtectedFxaUrl(
                "https://fxa.example.com/authorization",
                customServerUrl = "https://fxa.example.com",
            ),
        )
        assertFalse(HyperFoxFxaConfig.isProtectedFxaUrl("https://example.org/login"))
    }

    @Test
    fun supportedSyncEnginesIncludeAllSixEngines() {
        assertEquals(
            setOf(
                SyncEngine.History,
                SyncEngine.Bookmarks,
                SyncEngine.Tabs,
                SyncEngine.Passwords,
                SyncEngine.CreditCards,
                SyncEngine.Addresses,
            ),
            HyperFoxFxaConfig.SUPPORTED_SYNC_ENGINES,
        )
    }
}
