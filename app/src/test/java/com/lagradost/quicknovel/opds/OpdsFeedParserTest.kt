package com.lagradost.quicknovel.opds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpdsFeedParserTest {
    /** Project Gutenberg's start page, a pure navigation feed. */
    private val gutenbergRoot = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom" xmlns:opds="http://opds-spec.org/2010/catalog">
        <title>Project Gutenberg</title>
        <link rel="self" type="application/atom+xml;profile=opds-catalog" href="/ebooks.opds/"/>
        <link rel="start" type="application/atom+xml;profile=opds-catalog" href="/ebooks.opds/"/>
        <entry>
        <id>https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads</id>
        <title>Popular</title>
        <content type="text">Most downloaded books</content>
        <link type="application/atom+xml;profile=opds-catalog" rel="subsection"
              href="/ebooks/search.opds/?sort_order=downloads"/>
        <link type="image/png" rel="http://opds-spec.org/image/thumbnail"
              href="https://www.gutenberg.org/cache/epub/1/pg1.cover.small.jpg"/>
        </entry>
        <entry>
        <id>https://www.gutenberg.org/ebooks/search.opds/?sort_order=release_date</id>
        <title>Latest</title>
        <link type="application/atom+xml;profile=opds-catalog" rel="subsection"
              href="/ebooks/search.opds/?sort_order=release_date"/>
        </entry>
        </feed>
    """.trimIndent()

    private val gutenbergBooks = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom" xmlns:opds="http://opds-spec.org/2010/catalog">
        <title>Popular Books</title>
        <link rel="self" href="/ebooks/search.opds/?sort_order=downloads"/>
        <link rel="next" href="/ebooks/search.opds/?sort_order=downloads&amp;start_index=26"/>
        <entry>
        <id>https://www.gutenberg.org/ebooks/1342.opds</id>
        <title>Pride and Prejudice</title>
        <content type="text">Jane Austen</content>
        <link type="application/atom+xml;profile=opds-catalog" rel="subsection" href="/ebooks/1342.opds"/>
        <link type="image/png" rel="http://opds-spec.org/image/thumbnail"
              href="data:image/png;base64,iVBORw0KGgo="/>
        </entry>
        </feed>
    """.trimIndent()

    /** A section of Wolne Lektury's catalogue: entries are only subsections. */
    private val wolneLekturyGenres = """
        <?xml version="1.0" encoding="utf-8"?>
        <feed xml:lang="pl" xmlns="http://www.w3.org/2005/Atom">
        <title>Wolne Lektury</title>
        <link href="https://wolnelektury.pl/opds/genre/" rel="self"/>
        <link href="/opds/" rel="start" type="application/atom+xml"/>
        <link href="http://wolnelektury.pl/static/opensearch.xml" rel="search"
              type="application/opensearchdescription+xml"/>
        <entry>
        <title>powieść grozy</title>
        <link href="https://wolnelektury.pl/opds/genre/powiesc-grozy/" rel="subsection"
              type="application/atom+xml"/>
        <link href="http://wolnelektury.pl/static/img/book.png" rel="http://opds-spec.org/thumbnail"
              type="image/png"/>
        <id>https://wolnelektury.pl/opds/genre/powiesc-grozy/</id>
        <summary type="text"/>
        </entry>
        </feed>
    """.trimIndent()

    /** A book of Wolne Lektury: EPUB plus an audio zip we do not want. */
    private val wolneLekturyBook = """
        <?xml version="1.0" encoding="utf-8"?>
        <feed xml:lang="pl" xmlns="http://www.w3.org/2005/Atom">
        <title>Wolne Lektury</title>
        <link href="https://wolnelektury.pl/opds/genre/powiesc-grozy/" rel="self"/>
        <entry>
        <title>Król zamczyska</title>
        <link href="https://wolnelektury.pl/katalog/lektura/krol-zamczyska/" rel="subsection"
              type="application/atom+xml"/>
        <author><name>Seweryn Goszczyński</name><uri>/katalog/autor/goszczynski/</uri></author>
        <id>https://wolnelektury.pl/katalog/lektura/krol-zamczyska/</id>
        <summary type="text">Powieść grozy</summary>
        <link href="http://wolnelektury.pl/media/book/epub/krol-zamczyska.epub" length="358239"
              rel="http://opds-spec.org/acquisition" type="application/epub+zip"/>
        <link href="http://wolnelektury.pl/katalog/zip/krol-zamczyska_mp3.zip" length="123559105"
              rel="http://opds-spec.org/acquisition" type="application/zip">
        <opds:indirectAcquisition xmlns:opds="http://opds-spec.org/2010/catalog" type="audio/mpeg"/>
        </link>
        <link href="http://wolnelektury.pl/static/img/book.png" rel="http://opds-spec.org/thumbnail"
              type="image/png"/>
        </entry>
        </feed>
    """.trimIndent()

    private val openSearchDescription = """
        <?xml version="1.0" encoding="UTF-8"?>
        <OpenSearchDescription xmlns="http://a9.com/-/spec/opensearch/1.1/">
        <ShortName>Wolne Lektury</ShortName>
        <Url type="text/html" template="https://wolnelektury.pl/szukaj/?q={searchTerms}"/>
        <Url type="application/atom+xml;profile=opds-catalog"
             template="https://wolnelektury.pl/opds/search/?q={searchTerms}&amp;author={author}"/>
        </OpenSearchDescription>
    """.trimIndent()

    @Test
    fun `navigation feed keeps sections and drops nothing`() {
        val feed = OpdsFeedParser.parse(gutenbergRoot, "https://www.gutenberg.org/ebooks.opds/")

        assertEquals("Project Gutenberg", feed.title)
        assertEquals(2, feed.entries.size)
        assertEquals(listOf("Popular", "Latest"), feed.entries.map { it.title })
        assertTrue(feed.entries.none { it.isDownloadable })
        assertEquals(
            "https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads",
            feed.entries.first().sectionUrl
        )
        assertEquals("Most downloaded books", feed.entries.first().summary)
        assertNull(feed.nextUrl)
    }

    @Test
    fun `book list resolves relative links and keeps paging`() {
        val feed = OpdsFeedParser.parse(
            gutenbergBooks,
            "https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads"
        )

        val entry = feed.entries.single()
        assertEquals("Pride and Prejudice", entry.title)
        assertFalse(entry.isDownloadable)
        assertEquals("https://www.gutenberg.org/ebooks/1342.opds", entry.sectionUrl)
        assertEquals(
            "https://www.gutenberg.org/ebooks/search.opds/?sort_order=downloads&start_index=26",
            feed.nextUrl
        )
        assertTrue(entry.coverUrl.orEmpty().startsWith("data:image/png;base64,"))
    }

    @Test
    fun `section feed exposes absolute subsection urls`() {
        val feed = OpdsFeedParser.parse(wolneLekturyGenres, "https://wolnelektury.pl/opds/genre/")

        val entry = feed.entries.single()
        assertEquals("powieść grozy", entry.title)
        assertEquals("https://wolnelektury.pl/opds/genre/powiesc-grozy/", entry.sectionUrl)
        assertEquals(
            "http://wolnelektury.pl/static/img/book.png",
            entry.coverUrl
        )
    }

    @Test
    fun `only epub acquisitions are kept`() {
        val feed = OpdsFeedParser.parse(
            wolneLekturyBook,
            "https://wolnelektury.pl/opds/genre/powiesc-grozy/"
        )

        val entry = feed.entries.single()
        assertTrue(entry.isDownloadable)
        assertEquals(1, entry.acquisitions.size)
        assertEquals(
            "http://wolnelektury.pl/media/book/epub/krol-zamczyska.epub",
            entry.acquisitions.single().url
        )
        assertEquals("Seweryn Goszczyński", entry.author)
        assertEquals("Powieść grozy", entry.summary)
    }

    @Test
    fun `open search template is read from the xml url`() {
        assertEquals(
            "https://wolnelektury.pl/opds/search/?q={searchTerms}&author={author}",
            OpdsFeedParser.parseSearchTemplate(openSearchDescription)
        )
    }

    @Test
    fun `search url fills the query and drops optional parameters`() {
        assertEquals(
            "https://wolnelektury.pl/opds/search/?q=quo+vadis",
            OpdsFeedParser.searchUrl(
                "https://wolnelektury.pl/opds/search/?q={searchTerms}&author={author}",
                "quo vadis",
            )
        )
        assertEquals(
            "https://www.gutenberg.org/ebooks/search.opds/?query=dickens",
            OpdsFeedParser.searchUrl(
                "https://www.gutenberg.org/ebooks/search.opds/?query={searchTerms}",
                "dickens",
            )
        )
    }

    @Test
    fun `search url keeps a template without a query string`() {
        assertEquals(
            "https://example.org/opds/search/dracula",
            OpdsFeedParser.searchUrl("https://example.org/opds/search/dracula", "dracula")
        )
    }

    @Test
    fun `urls that cannot be opened are dropped`() {
        assertNull(OpdsFeedParser.resolve("https://example.org/opds/", "urn:uuid:1234"))
        assertNull(OpdsFeedParser.resolve("https://example.org/opds/", "data:image/png;base64,AA=="))
        assertNull(OpdsFeedParser.resolve("https://example.org/opds/", "  "))
        assertEquals(
            "https://example.org/opds/books",
            OpdsFeedParser.resolve("https://example.org/opds/", "/opds/books")
        )
        assertEquals(
            "https://example.org/books",
            OpdsFeedParser.resolve("https://example.org/opds", "books")
        )
    }

    @Test
    fun `tapped entries stay reachable by id`() {
        val feed = OpdsFeedParser.parse(wolneLekturyBook, "https://wolnelektury.pl/opds/genre/powiesc-grozy/")
        val entry = feed.entries.single()

        assertEquals(entry, OpdsFeedParser.cached(entry.id))
        assertEquals(entry, OpdsFeedParser.cached("https://wolnelektury.pl/katalog/lektura/krol-zamczyska/"))
    }

    @Test
    fun `a book page that is a single entry is still read`() {
        val feed = OpdsFeedParser.parse(
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <entry xmlns="http://www.w3.org/2005/Atom">
            <title>Walden</title>
            <link rel="http://opds-spec.org/acquisition" type="application/epub+zip"
                  href="https://example.org/walden.epub"/>
            </entry>
            """.trimIndent(),
            "https://example.org/opds/walden"
        )

        assertEquals("Walden", feed.entries.single().title)
        assertEquals("https://example.org/walden.epub", feed.entries.single().acquisitions.single().url)
    }
}
