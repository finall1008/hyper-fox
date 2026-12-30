package org.midorinext.android

import android.os.Process
import android.os.SystemClock
import android.os.Trace
import android.util.Log

internal object StartupTiming {
    fun mark(stage: String) {
        Log.i("HyperFoxStartup", "$stage at ${SystemClock.uptimeMillis() - Process.getStartUptimeMillis()} ms")
        org.midorinext.android.diagnostics.DiagnosticsRuntime.startup(stage.substringBefore(' '))
    }

    inline fun <T> measure(stage: String, operation: () -> T): T {
        org.midorinext.android.diagnostics.DiagnosticsRuntime.startup(stage)
        val startedAt = SystemClock.uptimeMillis()
        Trace.beginSection("HyperFox.$stage")
        try {
            return operation()
        } finally {
            Trace.endSection()
            Log.i("HyperFoxStartup", "$stage took ${SystemClock.uptimeMillis() - startedAt} ms")
        }
    }
}
