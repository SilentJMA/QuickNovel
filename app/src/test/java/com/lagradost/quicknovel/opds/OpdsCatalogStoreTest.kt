package com.lagradost.quicknovel.opds

import com.lagradost.quicknovel.DataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpdsCatalogStoreTest {
    @Test
    fun `catalogs survive the json round trip`() {
        val catalogs = OpdsCatalogList(
            listOf(
                OpdsCatalog(name = "My Shelf", url = "https://example.org/opds/"),
                OpdsCatalog(
                    name = "Project Gutenberg",
                    url = "https://www.gutenberg.org/ebooks.opds/",
                    searchTemplate = "https://www.gutenberg.org/ebooks/search.opds/?query={searchTerms}",
                    builtIn = true,
                ),
            )
        )

        val json = DataStore.mapper.writeValueAsString(catalogs)
        val restored = DataStore.mapper.readValue(json, OpdsCatalogList::class.java)

        assertEquals(catalogs, restored)
    }

    @Test
    fun `an empty store means no user catalogs`() {
        assertTrue(OpdsCatalogList().catalogs.isEmpty())
    }

    @Test
    fun `the shipped catalogs are the two public domain libraries`() {
        assertEquals(
            listOf("Project Gutenberg", "Wolne Lektury"),
            OpdsCatalogs.builtIns.map { it.name }
        )
        assertTrue(OpdsCatalogs.builtIns.all { it.builtIn })
        assertEquals("pl", OpdsCatalogs.find("Wolne Lektury")?.lang)
        assertNull(OpdsCatalogs.find("Wolne Lektury")?.searchTemplate)
    }

    @Test
    fun `refusals explain themselves`() {
        assertEquals(OpdsCatalogs.AddError.NoName, OpdsCatalogs.add("   ", "https://example.org/opds/"))
        assertEquals(OpdsCatalogs.AddError.BadUrl, OpdsCatalogs.add("Shelf", "example.org/opds/"))
    }

    @Test
    fun `a built in name cannot be taken over`() {
        assertEquals(
            OpdsCatalogs.AddError.NameTaken,
            OpdsCatalogs.add("project gutenberg", "https://example.org/opds/")
        )
    }
}
