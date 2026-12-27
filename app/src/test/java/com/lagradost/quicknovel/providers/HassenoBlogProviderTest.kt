package com.lagradost.quicknovel.providers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HassenoBlogProviderTest {
    private val header =
        ",Title,Chapter,Date Updated,Tier,Update,Update Source,Type,Status,Download,Label,Download Link,b,c"

    private val csv = listOf(
        header,
        "326,\"(Um, Sorry) I’ve Been Reincarnated!\",157 (end),\"January 1, 2020\",Completed,,-,Web Novel (JP),Completed,https://drive.google.com/file/d/19eAngW7Ijqlzm0hdWGIQ7jkP7t__zV8W/view?usp=sharing,Drive Link,Drive Link,\"(Um, Sorry) I’ve Been Reincarnated!\",https://www.novelupdates.com/series/um-sorry-ive-been-reincarnated/",
        "1,\"Alpha, \"\"Quoted\"\" Tale\",12,\"March 3, 2021\",Basic,,-,Web Novel (CN),Ongoing,https://drive.google.com/file/d/AAA111/view?usp=sharing,Drive Link,Drive Link,Alpha,https://www.novelupdates.com/series/alpha/",
        "2,Patreon Only,5,\"January 2, 2020\",Plus,,-,Web Novel (KR),Completed,https://bit.ly/3cTK7p9,Drive Link,Drive Link,Patreon Only,",
        "3,No Link Book,1,\"January 1, 2020\",Completed,,-,Original,Completed,,,,\"No Link Book\",",
        "4,Second Free,88,\"May 5, 2022\",Completed,,-,Original,Hiatus,https://drive.google.com/file/d/BBB222/view,Drive Link,Drive Link,Second Free,https://www.novelupdates.com/series/second/",
        "5,Éclair Chronicles,3,\"June 6, 2022\",Basic,,-,Web Novel (CN),Ongoing,https://drive.google.com/file/d/CCC333/view,Drive Link,Drive Link,Éclair Chronicles,",
    ).joinToString("\n")

    @Test
    fun keepsOnlyDriveRowsAndReadsSheetColumns() {
        val books = HassenoBlogCatalog.parseBooks(csv)

        assertEquals(listOf("(Um, Sorry) I’ve Been Reincarnated!", "Alpha, \"Quoted\" Tale", "Second Free", "Éclair Chronicles"), books.map { it.title })
        val first = books.first()
        assertEquals("157 (end)", first.chapter)
        assertEquals("January 1, 2020", first.updated)
        assertEquals("Completed", first.tier)
        assertEquals("Web Novel (JP)", first.type)
        assertEquals("Completed", first.status)
        assertEquals("19eAngW7Ijqlzm0hdWGIQ7jkP7t__zV8W", first.driveId)
        assertEquals("https://drive.google.com/file/d/19eAngW7Ijqlzm0hdWGIQ7jkP7t__zV8W/view", first.viewUrl)
        assertEquals(
            "https://drive.usercontent.google.com/download?id=19eAngW7Ijqlzm0hdWGIQ7jkP7t__zV8W&export=download&confirm=t",
            first.downloadUrl
        )
        assertEquals("https://www.novelupdates.com/series/um-sorry-ive-been-reincarnated/", first.novelUpdatesUrl)
    }

    @Test
    fun parsesQuotedFieldsAndStripsBom() {
        val books = HassenoBlogCatalog.parseBooks("\uFEFF$csv")
        assertEquals("Alpha, \"Quoted\" Tale", books[1].title)
        assertEquals("Éclair Chronicles", books.last().title)
    }

    @Test
    fun extractsDriveIdsOnlyFromDriveLinks() {
        assertEquals("ABC_123-x", HassenoBlogCatalog.extractDriveId("https://drive.google.com/file/d/ABC_123-x/view?usp=sharing"))
        assertEquals("ABC_123-x", HassenoBlogCatalog.extractDriveId("https://drive.usercontent.google.com/download?id=ABC_123-x&export=download&confirm=t"))
        assertNull(HassenoBlogCatalog.extractDriveId("https://example.com/file/d/ABC_123-x/view"))
        assertNull(HassenoBlogCatalog.extractDriveId("https://bit.ly/3cTK7p9"))
        assertNull(HassenoBlogCatalog.extractDriveId(""))
    }

    @Test
    fun searchMatchesCaseInsensitiveAccentInsensitiveAndAllTokens() {
        val books = HassenoBlogCatalog.parseBooks(csv)

        assertEquals(listOf("Alpha, \"Quoted\" Tale"), HassenoBlogCatalog.search(books, "ALPHA quoted").map { it.title })
        assertEquals(listOf("Éclair Chronicles"), HassenoBlogCatalog.search(books, "eclair").map { it.title })
        assertEquals(listOf("Second Free"), HassenoBlogCatalog.search(books, "hiatus").map { it.title })
        assertTrue(HassenoBlogCatalog.search(books, "alpha missing").isEmpty())
        assertTrue(HassenoBlogCatalog.search(books, "   ").isEmpty())
    }

    @Test
    fun filtersByStatusAndTypeAndPagesCatalog() {
        val books = HassenoBlogCatalog.parseBooks(csv)

        assertEquals(listOf("Second Free"), HassenoBlogCatalog.filter(books, status = "Hiatus").map { it.title })
        assertEquals(listOf("Second Free"), HassenoBlogCatalog.filter(books, type = "Original").map { it.title })
        assertEquals(books, HassenoBlogCatalog.filter(books, status = "All", type = ""))

        val many = List(120) { index ->
            books.first().copy(title = "Book $index", driveId = "ID$index")
        }
        assertEquals(HassenoBlogCatalog.PAGE_SIZE, HassenoBlogCatalog.page(many, 1).size)
        assertEquals(50, HassenoBlogCatalog.page(many, 2).size)
        assertEquals("Book 100", HassenoBlogCatalog.page(many, 3).first().title)
        assertEquals(20, HassenoBlogCatalog.page(many, 3).size)
        assertTrue(HassenoBlogCatalog.page(many, 4).isEmpty())
        assertTrue(HassenoBlogCatalog.page(many, 0).isEmpty())
    }

    @Test
    fun describesBookWithMetadataAndNovelUpdatesLink() {
        val book = HassenoBlogCatalog.parseBooks(csv).first()
        val synopsis = HassenoBlogCatalog.describe(book).orEmpty()

        assertTrue(synopsis.contains("Chapters: 157 (end)"))
        assertTrue(synopsis.contains("Status: Completed"))
        assertTrue(synopsis.contains("Type: Web Novel (JP)"))
        assertTrue(synopsis.contains("<a href=\"https://www.novelupdates.com/series/um-sorry-ive-been-reincarnated/\">NovelUpdates</a>"))
    }

    @Test
    fun escapesHtmlInSynopsisMetadataAndLinks() {
        val book = HassenoBlogBook(
            title = "Book",
            chapter = "<b>12</b>",
            updated = "A & B",
            tier = "\"Plus\"",
            type = "Original",
            status = "Completed",
            novelUpdatesUrl = "https://example.com/?a=1&b=\"x\"",
            driveId = "ID",
        )
        val synopsis = HassenoBlogCatalog.describe(book).orEmpty()

        assertTrue(synopsis.contains("Chapters: &lt;b&gt;12&lt;/b&gt;"))
        assertTrue(synopsis.contains("Updated: A &amp; B"))
        assertTrue(synopsis.contains("Tier: &quot;Plus&quot;"))
        assertTrue(synopsis.contains("<a href=\"https://example.com/?a=1&amp;b=&quot;x&quot;\">NovelUpdates</a>"))
    }
}
