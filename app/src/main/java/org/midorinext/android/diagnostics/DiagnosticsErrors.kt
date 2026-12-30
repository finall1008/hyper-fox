package org.midorinext.android.diagnostics

import android.util.Log
import kotlinx.coroutines.CancellationException

internal enum class DiagnosticOperation {
    AUTOFILL_FETCH,
    AUTOFILL_SAVE,
    PASSWORD_SELECT,
    PASSWORD_VALIDATE,
    PASSWORD_SAVE,
    SAVED_DATA_LOAD,
    SAVED_DATA_DELETE,
    SAVED_CARD_ADD,
    SAVED_ADDRESS_ADD,
    SYNC,
    DOWNLOAD,
}

internal object DiagnosticsErrors {
    fun capture(error: Throwable, operation: DiagnosticOperation) {
        if (error is CancellationException) return
        Log.w("HyperFoxDiagnostics", "Operation failed: ${operation.name}", error)
    }

    fun downloadFailed() {
        Log.w("HyperFoxDiagnostics", "Download failed")
    }
}
