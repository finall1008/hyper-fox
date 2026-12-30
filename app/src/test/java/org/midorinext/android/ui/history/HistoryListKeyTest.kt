package org.midorinext.android.ui.history

import mozilla.components.concept.storage.VisitInfo
import mozilla.components.concept.storage.VisitType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HistoryListKeyTest {
    @Test
    fun duplicateUrlVisitsProduceDistinctKeys() {
        val rows = listOf<HistoryRow?>(
            HistoryRow.DateHeader(LocalDate.of(2026, 12, 30)),
            HistoryRow.Entry(visit(url = "https://example.com/", visitTime = 1_700_000_002_000L)),
            HistoryRow.Entry(visit(url = "https://example.com/", visitTime = 1_700_000_001_000L)),
            HistoryRow.Entry(visit(url = "https://example.com/", visitTime = 1_700_000_001_000L)),
            HistoryRow.DateHeader(LocalDate.of(2026, 12, 30)),
            null,
            null,
        )

        val keys = rows.mapIndexed { index, row -> historyRowKey(index, row) }
        assertEquals(rows.size, keys.toSet().size)
    }

    private fun visit(url: String, visitTime: Long) = VisitInfo(
        url = url,
        title = "Example",
        visitTime = visitTime,
        visitType = VisitType.LINK,
        previewImageUrl = null,
        isRemote = false,
    )
}
