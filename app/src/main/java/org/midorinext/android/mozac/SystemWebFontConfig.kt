package org.midorinext.android.mozac

import android.graphics.fonts.SystemFonts
import java.io.File

internal data class InstalledMiSansFonts(
    val latinFamilies: List<String> = emptyList(),
    val simplifiedChineseFamilies: List<String> = emptyList(),
    val traditionalChineseFamilies: List<String> = emptyList(),
    val japaneseFamilies: List<String> = emptyList(),
    val koreanFamilies: List<String> = emptyList(),
    val extendedCjkFamilies: List<String> = emptyList(),
) {
    val hasPrimarySans: Boolean
        get() = simplifiedChineseFamilies.isNotEmpty() ||
            traditionalChineseFamilies.isNotEmpty() ||
            latinFamilies.isNotEmpty()
}

internal object SystemWebFontConfig {
    internal const val FPP_OVERRIDES_PREF = "privacy.fingerprintingProtection.overrides"
    internal const val FPP_ALLOW_SYSTEM_FONTS_OVERRIDE =
        "-FontVisibilityBaseSystem,-FontVisibilityLangPack,-FontVisibilityRestrictGenerics"

    private const val DEFAULT_SANS_WESTERN = "Roboto, Google Sans, Droid Sans"
    private const val DEFAULT_SANS_UNICODE = "Roboto, Google Sans, Droid Sans"
    private const val DEFAULT_SANS_ZH_CN =
        "Roboto, Google Sans, Droid Sans, Noto Sans SC, Noto Sans CJK SC, SEC CJK SC, Droid Sans Fallback"
    private const val DEFAULT_SANS_ZH_TC =
        "Roboto, Google Sans, Droid Sans, Noto Sans TC, Noto Sans SC, Noto Sans CJK TC, SEC CJK TC, Droid Sans Fallback"
    private const val DEFAULT_SANS_JA =
        "Roboto, Google Sans, Droid Sans, MotoyaLMaru, MotoyaLCedar, Noto Sans JP, Noto Sans CJK JP, SEC CJK JP, Droid Sans Japanese"
    private const val DEFAULT_SANS_KO =
        "Roboto, Google Sans, SmartGothic, NanumGothic, Noto Sans KR, Noto Sans CJK KR, One UI Sans KR VF, SamsungKorean_v2.0, SEC CJK KR, DroidSansFallback, Droid Sans Fallback"

    private val fallbackFontDirs = listOf("/product/fonts", "/system/fonts", "/system_ext/fonts")

    fun detectInstalledMiSans(): InstalledMiSansFonts {
        val fileNames = linkedSetOf<String>()
        runCatching {
            SystemFonts.getAvailableFonts().forEach { font ->
                font.file?.name?.let(fileNames::add)
            }
        }
        if (!detectInstalledMiSans(fileNames).hasPrimarySans) {
            fallbackFontDirs.forEach { dir ->
                runCatching {
                    File(dir).list()?.forEach(fileNames::add)
                }
            }
        }
        return detectInstalledMiSans(fileNames)
    }

    internal fun detectInstalledMiSans(fontFileNames: Iterable<String>): InstalledMiSansFonts {
        val normalized = fontFileNames.map { it.lowercase() }.toSet()

        val latin = buildList {
            if (normalized.any { it.startsWith("misanslatinvf.") }) add("MiSans Latin VF")
            if (normalized.any { it.startsWith("misanslatin-") || it == "misanslatin.ttf" || it == "misanslatin.otf" }) {
                add("MiSans Latin")
            }
        }
        val sc = buildList {
            if (normalized.any { it.startsWith("misansvf.") }) add("MiSans VF")
            if (normalized.any { it == "misans.ttf" || it == "misans.otf" || it.startsWith("misans-") }) {
                add("MiSans")
            }
        }
        val tc = buildList {
            if (normalized.any { it.startsWith("misanstcvf.") }) add("MiSans TC VF")
            if (normalized.any { it == "misanstc.ttf" || it == "misanstc.otf" || it.startsWith("misanstc-") }) {
                add("MiSans TC")
            }
        }
        val jp = buildList {
            if (normalized.any { it.startsWith("misansjapanesevf.") }) add("MiSans Japanese VF")
            if (normalized.any { it.startsWith("misansjpvf.") }) add("MiSans JP VF")
        }
        val kr = buildList {
            if (normalized.any { it.startsWith("misanskoreanvf.") }) add("MiSans Korean VF")
            if (normalized.any { it.startsWith("misanskrvf.") }) add("MiSans KR VF")
        }
        val l3 = buildList {
            if (normalized.any { it.startsWith("misansl3.") }) add("MiSans L3")
        }

        return InstalledMiSansFonts(
            latinFamilies = latin,
            simplifiedChineseFamilies = sc,
            traditionalChineseFamilies = tc,
            japaneseFamilies = jp,
            koreanFamilies = kr,
            extendedCjkFamilies = l3,
        )
    }

    internal fun buildGeckoPrefs(installed: InstalledMiSansFonts): Map<String, String> {
        if (!installed.hasPrimarySans) return emptyMap()

        val westernPrefix = (installed.latinFamilies + installed.simplifiedChineseFamilies).distinct()
        val zhCnPrefix = (
            installed.latinFamilies +
                installed.simplifiedChineseFamilies +
                installed.extendedCjkFamilies
            ).distinct()
        val zhTcPrefix = (
            installed.latinFamilies +
                installed.traditionalChineseFamilies +
                installed.simplifiedChineseFamilies +
                installed.extendedCjkFamilies
            ).distinct()
        val jaPrefix = (installed.latinFamilies + installed.japaneseFamilies).distinct()
        val koPrefix = (installed.latinFamilies + installed.koreanFamilies).distinct()

        return buildMap {
            if (westernPrefix.isNotEmpty()) {
                val western = joinFontList(westernPrefix, DEFAULT_SANS_WESTERN)
                val unicode = joinFontList(westernPrefix, DEFAULT_SANS_UNICODE)
                put("font.name-list.sans-serif.x-western", western)
                put("font.name-list.sans-serif.x-unicode", unicode)
                put("font.name-list.system-ui.x-western", western)
                put("font.name-list.system-ui.x-unicode", unicode)
            }
            if (zhCnPrefix.isNotEmpty()) {
                val zhCn = joinFontList(zhCnPrefix, DEFAULT_SANS_ZH_CN)
                put("font.name-list.sans-serif.zh-CN", zhCn)
                put("font.name-list.system-ui.zh-CN", zhCn)
            }
            if (zhTcPrefix.isNotEmpty()) {
                val zhTc = joinFontList(zhTcPrefix, DEFAULT_SANS_ZH_TC)
                put("font.name-list.sans-serif.zh-TW", zhTc)
                put("font.name-list.sans-serif.zh-HK", zhTc)
                put("font.name-list.system-ui.zh-TW", zhTc)
                put("font.name-list.system-ui.zh-HK", zhTc)
            }
            if (installed.japaneseFamilies.isNotEmpty()) {
                val ja = joinFontList(jaPrefix, DEFAULT_SANS_JA)
                put("font.name-list.sans-serif.ja", ja)
                put("font.name-list.system-ui.ja", ja)
            }
            if (installed.koreanFamilies.isNotEmpty()) {
                val ko = joinFontList(koPrefix, DEFAULT_SANS_KO)
                put("font.name-list.sans-serif.ko", ko)
                put("font.name-list.system-ui.ko", ko)
            }
            // Gecko FPP enables FontVisibilityLangPack by default on Android, which hides OEM
            // fonts such as MiSans VF behind the hardcoded AOSP base font allowlist.
            put(FPP_OVERRIDES_PREF, FPP_ALLOW_SYSTEM_FONTS_OVERRIDE)
        }
    }

    private fun joinFontList(prefix: List<String>, fallback: String): String {
        val fallbackItems = fallback.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val seen = linkedSetOf<String>()
        val result = mutableListOf<String>()
        for (name in prefix + fallbackItems) {
            if (seen.add(name.lowercase())) {
                result += name
            }
        }
        return result.joinToString(", ")
    }
}
