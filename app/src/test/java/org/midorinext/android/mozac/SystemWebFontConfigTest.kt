package org.midorinext.android.mozac

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemWebFontConfigTest {
    @Test
    fun returnsEmptyPrefsWhenMiSansIsNotInstalled() {
        val installed = SystemWebFontConfig.detectInstalledMiSans(
            listOf("Roboto-Regular.ttf", "NotoSansCJK-Regular.ttc", "DroidSansMono.ttf"),
        )
        assertFalse(installed.hasPrimarySans)
        assertTrue(SystemWebFontConfig.buildGeckoPrefs(installed).isEmpty())
    }

    @Test
    fun buildsHyperOsMiSansFontListsAndRelaxesFppFontVisibility() {
        val installed = SystemWebFontConfig.detectInstalledMiSans(
            listOf(
                "MiSansVF.ttf",
                "MiSansLatinVF.ttf",
                "MiSansTCVF.ttf",
                "MiSansJapaneseVF.ttf",
                "MiSansKoreanVF.ttf",
                "MiSansL3.otf",
                "Roboto-Regular.ttf",
                "NotoSansCJK-Regular.ttc",
            ),
        )
        assertTrue(installed.hasPrimarySans)

        val prefs = SystemWebFontConfig.buildGeckoPrefs(installed)
        assertTrue(prefs["font.name-list.sans-serif.zh-CN"]!!.startsWith("MiSans Latin VF, MiSans VF, MiSans L3, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.zh-TW"]!!.startsWith("MiSans Latin VF, MiSans TC VF, MiSans VF, MiSans L3, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.zh-HK"]!!.startsWith("MiSans Latin VF, MiSans TC VF, MiSans VF, MiSans L3, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.x-western"]!!.startsWith("MiSans Latin VF, MiSans VF, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.x-unicode"]!!.startsWith("MiSans Latin VF, MiSans VF, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.ja"]!!.startsWith("MiSans Latin VF, MiSans Japanese VF, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.ko"]!!.startsWith("MiSans Latin VF, MiSans Korean VF, Roboto"))
        assertEquals(prefs["font.name-list.sans-serif.zh-CN"], prefs["font.name-list.system-ui.zh-CN"])
        assertEquals(
            SystemWebFontConfig.FPP_ALLOW_SYSTEM_FONTS_OVERRIDE,
            prefs[SystemWebFontConfig.FPP_OVERRIDES_PREF],
        )
    }

    @Test
    fun supportsLegacyStaticMiSansWithoutOptionalLocaleVariants() {
        val installed = SystemWebFontConfig.detectInstalledMiSans(
            listOf("MiSans-Regular.ttf", "MiSans-Bold.ttf", "NotoSansCJK-Regular.ttc"),
        )
        assertTrue(installed.hasPrimarySans)

        val prefs = SystemWebFontConfig.buildGeckoPrefs(installed)
        assertTrue(prefs["font.name-list.sans-serif.zh-CN"]!!.startsWith("MiSans, Roboto"))
        assertTrue(prefs["font.name-list.sans-serif.x-western"]!!.startsWith("MiSans, Roboto"))
        assertFalse(prefs.containsKey("font.name-list.sans-serif.ja"))
        assertFalse(prefs.containsKey("font.name-list.sans-serif.ko"))
    }
}
