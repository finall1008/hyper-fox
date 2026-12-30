package org.midorinext.android.ui.browser

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.midorinext.android.newtab.NATIVE_HOME_URL
import org.midorinext.android.preferences.app.AppPreferencesSerializer
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.ui.browser.toolbar.useCompactTabStrip

class BrowserTabStripTest {
    @Test
    fun detectsTabletLayoutsAndCollapsesInPhoneSizedFreeformWindows() {
        assertTrue(isTabletBrowserLayout(smallestScreenWidthDp = 668, windowWidthDp = 1070f))
        assertTrue(isTabletBrowserLayout(smallestScreenWidthDp = 668, windowWidthDp = 668f))
        assertTrue(isTabletBrowserLayout(smallestScreenWidthDp = 668, windowWidthDp = 535f))
        assertFalse(isTabletBrowserLayout(smallestScreenWidthDp = 668, windowWidthDp = 390f))
        assertFalse(isTabletBrowserLayout(smallestScreenWidthDp = 411, windowWidthDp = 411f))
        assertFalse(isTabletBrowserLayout(smallestScreenWidthDp = 411, windowWidthDp = 915f))
    }

    @Test
    fun enablesTabStripByDefaultOnTabletsWhileRespectingExplicitUserChoice() {
        val defaultPrefs = AppPreferencesSerializer.defaultValue
        assertTrue(shouldShowTabStrip(defaultPrefs, isTablet = true))
        assertFalse(shouldShowTabStrip(defaultPrefs, isTablet = false))

        val explicitlyDisabled = defaultPrefs.toBuilder()
            .setShowTabStrip(false)
            .setTabStripPreferenceCustomized(true)
            .build()
        assertFalse(shouldShowTabStrip(explicitlyDisabled, isTablet = true))
        assertFalse(shouldShowTabStrip(explicitlyDisabled, isTablet = false))

        val explicitlyEnabled = defaultPrefs.toBuilder()
            .setShowTabStrip(true)
            .setTabStripPreferenceCustomized(true)
            .build()
        assertTrue(shouldShowTabStrip(explicitlyEnabled, isTablet = true))
        assertTrue(shouldShowTabStrip(explicitlyEnabled, isTablet = false))

        val legacyPhoneEnabled = defaultPrefs.toBuilder()
            .setShowTabStrip(true)
            .build()
        assertTrue(shouldShowTabStrip(legacyPhoneEnabled, isTablet = false))
    }

    @Test
    fun placesTabletTabStripAboveFloatingToolbarForBothPositions() {
        assertEquals(
            TabStripPlacement.ABOVE_FLOATING_TOOLBAR,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = true,
                toolbarPosition = ToolbarPosition.BOTTOM,
                isFullScreen = false,
                toolbarHasFocus = false,
            ),
        )
        assertEquals(
            TabStripPlacement.ABOVE_FLOATING_TOOLBAR,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = true,
                toolbarPosition = ToolbarPosition.TOP,
                isFullScreen = false,
                toolbarHasFocus = false,
            ),
        )
        assertEquals(
            TabStripPlacement.TOP_OVERLAY,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = false,
                toolbarPosition = ToolbarPosition.BOTTOM,
                isFullScreen = false,
                toolbarHasFocus = false,
            ),
        )
        assertEquals(
            TabStripPlacement.ABOVE_TOP_TOOLBAR,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = false,
                toolbarPosition = ToolbarPosition.TOP,
                isFullScreen = false,
                toolbarHasFocus = false,
            ),
        )
        assertEquals(
            TabStripPlacement.NONE,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = true,
                toolbarPosition = ToolbarPosition.BOTTOM,
                isFullScreen = true,
                toolbarHasFocus = false,
            ),
        )
        assertEquals(
            TabStripPlacement.NONE,
            resolveTabStripPlacement(
                showTabStrip = true,
                isTablet = true,
                toolbarPosition = ToolbarPosition.BOTTOM,
                isFullScreen = false,
                toolbarHasFocus = true,
            ),
        )
    }

    @Test
    fun computesCombinedHeightAndCompactStateForTabletDockedStrip() {
        val compactOnTablet = AppPreferencesSerializer.defaultValue.toBuilder()
            .setCompactTabStrip(true)
            .build()
        assertTrue(compactOnTablet.useCompactTabStrip(isTablet = true))
        assertFalse(compactOnTablet.useCompactTabStrip(isTablet = false))

        assertEquals(
            48.dp,
            totalFloatingToolbarHeight(compact = false, hasAttachedTabStrip = false, dockedToToolbar = false),
        )
        assertEquals(
            94.dp,
            totalFloatingToolbarHeight(compact = false, hasAttachedTabStrip = true, dockedToToolbar = true),
        )
        assertEquals(
            86.dp,
            totalFloatingToolbarHeight(compact = true, hasAttachedTabStrip = true, dockedToToolbar = true),
        )
    }

    @Test
    fun formatsDisplayTitleWithCleanHostFallbackForUntitledPages() {
        assertEquals(
            "New Tab",
            tabStripDisplayTitle(
                url = NATIVE_HOME_URL,
                title = "ignored",
                isPrivate = false,
                newTabLabel = "New Tab",
                privateNewTabLabel = "Private Tab",
            ),
        )
        assertEquals(
            "Private Tab",
            tabStripDisplayTitle(
                url = "about:privatebrowsing",
                title = "",
                isPrivate = true,
                newTabLabel = "New Tab",
                privateNewTabLabel = "Private Tab",
            ),
        )
        assertEquals(
            "HyperFox Repo",
            tabStripDisplayTitle(
                url = "https://github.com/finall/hyper-fox",
                title = "HyperFox Repo",
                isPrivate = false,
                newTabLabel = "New Tab",
                privateNewTabLabel = "Private Tab",
            ),
        )
        assertEquals(
            "github.com",
            tabStripDisplayTitle(
                url = "https://www.github.com/finall/hyper-fox",
                title = "",
                isPrivate = false,
                newTabLabel = "New Tab",
                privateNewTabLabel = "Private Tab",
            ),
        )
    }
}
