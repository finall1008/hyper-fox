package org.midorinext.android.newtab

import org.junit.Assert.*
import org.junit.Test

class HomeWallpaperTest {
    @Test
    fun emptyAndRetiredSelectionsResolveToThePhotographicDefault() {
        listOf("", "forest", "dawn", "dunes", "silk", "unknown").forEach { id ->
            assertEquals(id, HomeWallpaper.DEFAULT, HomeWallpaper.fromId(id))
        }
        assertNotNull(HomeWallpaper.DEFAULT.image)
        assertEquals(HomeWallpaper.NONE, HomeWallpaper.fromId("none"))
    }

    @Test
    fun largeNatureAndSpaceCollectionsAndTravelContainDistinctAttributedPhotosWithThumbnails() {
        val photos = HomeWallpaper.entries.filter { it.image != null }
        listOf(HomeWallpaperCategory.NATURE, HomeWallpaperCategory.SPACE).forEach { category ->
            assertTrue(category.name, photos.count { it.category == category } > 20)
        }
        assertTrue(photos.any { it.category == HomeWallpaperCategory.TRAVEL })
        assertEquals(photos.size, photos.map { it.id }.toSet().size)
        assertEquals(photos.size, photos.map { it.image }.toSet().size)
        assertEquals(photos.size, photos.map { it.thumbnail }.toSet().size)
        assertEquals(photos.size, photos.map { it.sourceUrl }.toSet().size)
        photos.forEach { photo ->
            assertEquals(photo, HomeWallpaper.fromId(photo.id))
            assertNotNull(photo.image)
            assertNotNull(photo.thumbnail)
            assertNotEquals(photo.image, photo.thumbnail)
            assertTrue(photo.photographer.orEmpty().isNotBlank())
            assertTrue(photo.sourceUrl.orEmpty().startsWith("https://unsplash.com/photos/"))
        }
    }

    @Test
    fun customWallpaperSelectionAcceptsSafeIdsAndRejectsTraversal() {
        val validId = HomeWallpaperSelection.customIdForFileName("wp_12345_abcd1234.jpg")
        assertTrue(HomeWallpaperSelection.isCustomId(validId))
        val parsed = HomeWallpaperSelection.fromId(validId)
        assertTrue(parsed is HomeWallpaperSelection.Custom)
        assertEquals("wp_12345_abcd1234.jpg", (parsed as HomeWallpaperSelection.Custom).fileName)

        listOf(
            "custom:",
            "custom:..",
            "custom:../secret.jpg",
            "custom:nested/photo.jpg",
            "custom:bad name.jpg",
        ).forEach { unsafeId ->
            assertFalse(unsafeId, HomeWallpaperSelection.isCustomId(unsafeId))
            assertEquals(
                HomeWallpaperSelection.BuiltIn(HomeWallpaper.DEFAULT),
                HomeWallpaperSelection.fromId(unsafeId),
            )
        }
    }

    @Test
    fun customWallpaperScalingCapsLongEdgeWithoutUpscalingSmallImages() {
        assertEquals(2560 to 1920, HomeWallpaperRepository.computeScaledDimensions(4000, 3000, 2560))
        assertEquals(1440 to 2560, HomeWallpaperRepository.computeScaledDimensions(2160, 3840, 2560))
        assertEquals(1080 to 1920, HomeWallpaperRepository.computeScaledDimensions(1080, 1920, 2560))
        assertEquals(2, HomeWallpaperRepository.computeInSampleSize(6000, 4000, 2560))
        assertEquals(1, HomeWallpaperRepository.computeInSampleSize(2560, 1440, 2560))
    }
}
