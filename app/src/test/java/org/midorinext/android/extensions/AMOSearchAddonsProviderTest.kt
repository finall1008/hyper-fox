package org.midorinext.android.extensions

import android.content.Context
import android.content.ContextWrapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mozilla.components.concept.fetch.Client
import mozilla.components.concept.fetch.MutableHeaders
import mozilla.components.concept.fetch.Request
import mozilla.components.concept.fetch.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AMOSearchAddonsProviderTest {
    private val capturedUrls = mutableListOf<String>()
    private var nextResponseBody: String = "{}"
    private var nextResponseStatus: Int = 200

    private val fakeClient = object : Client() {
        override fun fetch(request: Request): Response {
            capturedUrls += request.url
            return Response(
                url = request.url,
                status = nextResponseStatus,
                headers = MutableHeaders(),
                body = Response.Body(nextResponseBody.byteInputStream()),
            )
        }
    }

    private val unusedContext: Context = object : ContextWrapper(null) {}

    private val provider = AMOSearchAddonsProvider(
        context = unusedContext,
        client = fakeClient,
        serverURL = "https://services.addons.mozilla.org",
        maxCacheAgeInMinutes = 0,
        ioDispatcher = Dispatchers.Unconfined,
    )

    @Test
    fun buildAddonByIdUrlTargetsExactV5AddonEndpoint() {
        val url = provider.buildAddonByIdUrl("uBlock0@raymondhill.net", "zh-CN")
        assertEquals(
            "https://services.addons.mozilla.org/api/v5/addons/addon/uBlock0%40raymondhill.net/?lang=zh-CN",
            url,
        )
    }

    @Test
    fun buildSearchUrlSupportsAndroidAndAllFirefoxCatalogsWithoutPromotedFilter() {
        val androidUrl = provider.buildSearchUrl(
            query = "dark reader",
            page = 2,
            pageSize = 25,
            includeDesktopCompatible = false,
            language = "en",
        )
        assertTrue(androidUrl.contains("/api/v5/addons/search/?app=android&type=extension"))
        assertTrue(androidUrl.contains("q=dark+reader"))
        assertTrue(androidUrl.contains("sort=relevance"))
        assertTrue(androidUrl.contains("page=2"))
        assertTrue(androidUrl.contains("page_size=25"))
        assertFalse(androidUrl.contains("promoted=recommended"))

        val allFirefoxUrl = provider.buildSearchUrl(
            query = "immersive translate",
            page = 1,
            pageSize = 25,
            includeDesktopCompatible = true,
            language = "zh-CN",
        )
        assertTrue(allFirefoxUrl.contains("/api/v5/addons/search/?type=extension"))
        assertFalse(allFirefoxUrl.contains("app=android"))
        assertFalse(allFirefoxUrl.contains("promoted=recommended"))
    }

    @Test
    fun getAddonByIdParsesSingleAddonDetailJson() = runBlocking {
        nextResponseBody = SAMPLE_ADDON_DETAIL_JSON
        val addon = provider.getAddonByID("uBlock0@raymondhill.net", language = "en-us")

        assertEquals(
            "https://services.addons.mozilla.org/api/v5/addons/addon/uBlock0%40raymondhill.net/?lang=en-us",
            capturedUrls.single(),
        )
        assertNotNull(addon)
        assertEquals("uBlock0@raymondhill.net", addon!!.id)
        assertEquals("1.62.0", addon.version)
        assertEquals("https://addons.mozilla.org/firefox/downloads/file/123/ublock.xpi", addon.downloadUrl)
        assertEquals("uBlock Origin", addon.translatableName["en-us"])
        assertEquals("Raymond Hill", addon.author?.name)
        assertEquals(listOf("storage", "webRequest"), addon.permissions)
        assertEquals(listOf("technicalAndInteraction"), addon.requiredDataCollectionPermissions)
        assertEquals(4.8f, addon.rating?.average ?: 0f, 0.01f)
    }

    @Test
    fun searchAddonsWithDesktopModeFiltersNonXpiDownloads() = runBlocking {
        nextResponseBody = SAMPLE_SEARCH_RESPONSE_JSON
        val desktopResults = provider.searchAddons(
            query = "translate",
            includeDesktopCompatible = true,
            language = "en-us",
        )

        assertEquals(1, desktopResults.size)
        assertEquals("addon-xpi@example.org", desktopResults.first().id)

        val androidResults = provider.searchAddons(
            query = "translate",
            includeDesktopCompatible = false,
            language = "en-us",
        )
        assertEquals(2, androidResults.size)
    }

    private companion object {
        const val SAMPLE_ADDON_DETAIL_JSON = """
        {
          "guid": "uBlock0@raymondhill.net",
          "created": "2015-04-26T00:00:00Z",
          "default_locale": "en-US",
          "icon_url": "https://addons.mozilla.org/icon.png",
          "url": "https://addons.mozilla.org/addon/ublock-origin/",
          "ratings_url": "https://addons.mozilla.org/addon/ublock-origin/reviews/",
          "authors": [
            { "name": "Raymond Hill", "url": "https://addons.mozilla.org/user/gorhill/" }
          ],
          "ratings": { "average": 4.8, "text_count": 5000 },
          "name": { "en-US": "uBlock Origin", "_default": "en-US" },
          "summary": { "en-US": "Efficient wide-spectrum content blocker." },
          "description": { "en-US": "An efficient blocker." },
          "current_version": {
            "version": "1.62.0",
            "file": {
              "created": "2026-01-01T00:00:00Z",
              "url": "https://addons.mozilla.org/firefox/downloads/file/123/ublock.xpi",
              "permissions": ["storage", "webRequest"],
              "data_collection_permissions": ["none", "technicalAndInteraction"],
              "optional_data_collection_permissions": []
            }
          }
        }
        """

        const val SAMPLE_SEARCH_RESPONSE_JSON = """
        {
          "results": [
            {
              "guid": "addon-xpi@example.org",
              "default_locale": "en-US",
              "name": { "en-US": "Valid XPI Addon" },
              "summary": { "en-US": "Has XPI download" },
              "current_version": {
                "version": "2.0.0",
                "file": {
                  "url": "https://addons.mozilla.org/firefox/downloads/file/999/valid.xpi?src=api"
                }
              }
            },
            {
              "guid": "addon-no-xpi@example.org",
              "default_locale": "en-US",
              "name": { "en-US": "Missing XPI Addon" },
              "summary": { "en-US": "Non XPI file" },
              "current_version": {
                "version": "1.0.0",
                "file": {
                  "url": "https://addons.mozilla.org/firefox/downloads/file/998/readme.txt"
                }
              }
            }
          ]
        }
        """
    }
}
