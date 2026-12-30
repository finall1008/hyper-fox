package org.midorinext.android.storage.history

import android.content.Context
import mozilla.components.browser.storage.sync.PlacesHistoryStorage
import org.midorinext.android.diagnostics.DiagnosticsCrashReporting
import org.midorinext.android.ext.isMidoriUrl
import org.midorinext.android.newtab.isNativeHomeUrl

open class HyperFoxPlacesHistoryStorage(
    context: Context,
) : PlacesHistoryStorage(
    context = context,
    crashReporter = DiagnosticsCrashReporting,
) {
    override fun canAddUri(uri: String): Boolean {
        if (isNativeHomeUrl(uri) || uri.isMidoriUrl() || uri.startsWith("about:blank")) {
            return false
        }
        return super.canAddUri(uri)
    }
}
