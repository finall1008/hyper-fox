package org.midorinext.android.ui.tabs

import mozilla.components.browser.state.state.createTab
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloseAllTabsReplacementTest {
    @Test
    fun closingAllNormalTabsOpensReplacementTab() {
        val normal1 = createTab("https://example.org/1")
        val normal2 = createTab("https://example.org/2")

        assertTrue(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(normal1, normal2),
                closingTabIds = setOf(normal1.id, normal2.id),
                closingPrivate = false,
            ),
        )
    }

    @Test
    fun closingAllNormalTabsOpensReplacementTabEvenWhenPrivateTabsExist() {
        val normal = createTab("https://example.org/normal")
        val privateTab = createTab("https://example.org/private", private = true)

        assertTrue(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(normal, privateTab),
                closingTabIds = setOf(normal.id),
                closingPrivate = false,
            ),
        )
    }

    @Test
    fun closingOneOfMultipleNormalTabsDoesNotOpenReplacementTab() {
        val normal1 = createTab("https://example.org/1")
        val normal2 = createTab("https://example.org/2")

        assertFalse(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(normal1, normal2),
                closingTabIds = setOf(normal1.id),
                closingPrivate = false,
            ),
        )
    }

    @Test
    fun closingAllPrivateTabsOpensReplacementNormalTabWhenNoNormalTabsExist() {
        val private1 = createTab("https://example.org/p1", private = true)
        val private2 = createTab("https://example.org/p2", private = true)

        assertTrue(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(private1, private2),
                closingTabIds = setOf(private1.id, private2.id),
                closingPrivate = true,
            ),
        )
    }

    @Test
    fun closingPrivateTabsDoesNotOpenReplacementWhenNormalTabsRemain() {
        val normal = createTab("https://example.org/normal")
        val privateTab = createTab("https://example.org/private", private = true)

        assertFalse(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(normal, privateTab),
                closingTabIds = setOf(privateTab.id),
                closingPrivate = true,
            ),
        )
    }

    @Test
    fun closingOneOfMultiplePrivateTabsWithNoNormalTabsDoesNotOpenReplacement() {
        val private1 = createTab("https://example.org/p1", private = true)
        val private2 = createTab("https://example.org/p2", private = true)

        assertFalse(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(private1, private2),
                closingTabIds = setOf(private1.id),
                closingPrivate = true,
            ),
        )
    }

    @Test
    fun closingNothingNeverOpensReplacement() {
        val normal = createTab("https://example.org/normal")

        assertFalse(
            shouldOpenReplacementNormalTabAfterClosing(
                currentTabs = listOf(normal),
                closingTabIds = emptySet(),
                closingPrivate = false,
            ),
        )
    }
}
