package org.midorinext.android.diagnostics

import android.util.Log
import kotlinx.coroutines.Job
import mozilla.components.concept.base.crash.Breadcrumb
import mozilla.components.concept.base.crash.CrashReporting

internal object DiagnosticsCrashReporting : CrashReporting {
    override fun submitCaughtException(throwable: Throwable): Job {
        Log.e("HyperFoxCrash", "Caught exception", throwable)
        return Job().apply { complete() }
    }

    override fun recordCrashBreadcrumb(breadcrumb: Breadcrumb) = Unit
}
