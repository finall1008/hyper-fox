package org.midorinext.android.ui.browser.mozaccompose

import android.graphics.SurfaceTexture
import android.view.TextureView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedSurfaceTextureListenerTest {

    private class RecordingListener : TextureView.SurfaceTextureListener {
        var availableCount = 0
        var sizeChangedCount = 0
        var destroyedCount = 0
        var updatedCount = 0

        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            availableCount++
        }

        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
            sizeChangedCount++
        }

        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            destroyedCount++
            return true
        }

        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
            updatedCount++
        }
    }

    @Test
    fun suppressesPerFrameSurfaceTextureUpdatedForSameTexture() {
        val delegate = RecordingListener()
        val guarded = GuardedSurfaceTextureListener(delegate)
        val textureA = SurfaceTexture(0)
        val textureB = SurfaceTexture(1)

        guarded.onSurfaceTextureAvailable(textureA, 1080, 2400)
        assertEquals(1, delegate.availableCount)

        repeat(120) {
            guarded.onSurfaceTextureUpdated(textureA)
        }
        assertEquals(0, delegate.updatedCount)

        guarded.onSurfaceTextureSizeChanged(textureA, 1080, 2200)
        assertEquals(1, delegate.sizeChangedCount)

        guarded.onSurfaceTextureUpdated(textureB)
        assertEquals(1, delegate.updatedCount)

        repeat(10) {
            guarded.onSurfaceTextureUpdated(textureB)
        }
        assertEquals(1, delegate.updatedCount)

        assertTrue(guarded.onSurfaceTextureDestroyed(textureB))
        assertEquals(1, delegate.destroyedCount)

        guarded.onSurfaceTextureUpdated(textureB)
        assertEquals(2, delegate.updatedCount)
    }
}
