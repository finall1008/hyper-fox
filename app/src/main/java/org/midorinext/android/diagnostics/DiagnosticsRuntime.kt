package org.midorinext.android.diagnostics

internal object DiagnosticsRuntime {
    fun startup(stage: String) = Unit
    fun visibility(visible: Boolean) = Unit
    fun tabs(count: Int) = Unit
    fun memoryPressure(level: Int) = Unit
}
