package com.lagradost.quicknovel.epub.export

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EpubExporterSurfaceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixture: ExportFixture by lazy { ExportFixture(folder.newFolder("surface")) }

    @Test
    fun suggestedNameCarriesTitleAndAuthor() {
        assertEquals(
            "$FIXTURE_TITLE - $FIXTURE_AUTHOR.epub",
            suggestedExportFileName(fixture.source()),
        )
    }

    @Test
    fun suggestedNameFallsBackToTheBookId() {
        val source = fixture.source().copy(title = " ", author = null)

        assertEquals("$FIXTURE_BOOK_ID.epub", suggestedExportFileName(source))
    }
}
