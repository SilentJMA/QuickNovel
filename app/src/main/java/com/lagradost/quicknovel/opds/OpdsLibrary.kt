package com.lagradost.quicknovel.opds

import com.lagradost.quicknovel.BaseApplication.Companion.getKey
import com.lagradost.quicknovel.BaseApplication.Companion.setKey
import com.lagradost.quicknovel.OPDS_SAVED_BOOKS

/**
 * An entry copied out of a feed so the library can still open it later. The feed is long
 * gone by then, and an entry id is not necessarily a feed itself — Wolne Lektury ids are
 * its HTML book pages — so the entry has to be kept, not looked up again.
 * */
data class OpdsSavedBook(
    val entry: OpdsEntry,
    val related: List<OpdsEntry> = emptyList(),
)

/** Jackson needs a concrete holder to keep the list typed on the way back in. */
data class OpdsSavedBookList(val books: List<OpdsSavedBook> = emptyList())

object OpdsLibrary {
    /** Only books the user downloaded land here, so a couple hundred is plenty. */
    private const val LIMIT = 200

    fun save(entry: OpdsEntry, related: List<OpdsEntry> = emptyList()) {
        setKey(OPDS_SAVED_BOOKS, OpdsSavedBookList(merge(stored(), OpdsSavedBook(entry, related))))
    }

    /**
     * The book saved under [url], which is normally the entry id. Ids that do not look like
     * links are prefixed with the catalog address by [com.lagradost.quicknovel.MainAPI.fixUrl],
     * so a suffix match covers those too.
     * */
    fun find(url: String): OpdsSavedBook? = match(stored(), url)

    /** Same lookup against a list, kept separate so it can be checked without the store. */
    fun match(books: List<OpdsSavedBook>, url: String): OpdsSavedBook? =
        books.firstOrNull { it.entry.id == url } ?: books.firstOrNull { url.endsWith(it.entry.id) }

    /** Newest stays last, and saving again updates the formats a book offers. */
    fun merge(books: List<OpdsSavedBook>, book: OpdsSavedBook): List<OpdsSavedBook> =
        (books.filterNot { it.entry.id == book.entry.id } + book).takeLast(LIMIT)

    private fun stored(): List<OpdsSavedBook> =
        getKey<OpdsSavedBookList>(OPDS_SAVED_BOOKS)?.books.orEmpty()
}
