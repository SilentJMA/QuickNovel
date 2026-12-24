package com.lagradost.quicknovel.opds

import androidx.compose.runtime.Immutable
import com.lagradost.quicknovel.BaseApplication.Companion.getKey
import com.lagradost.quicknovel.BaseApplication.Companion.setKey
import com.lagradost.quicknovel.OPDS_CATALOGS

/**
 * An OPDS catalog the user can browse. [searchTemplate] is an OpenSearch URL with
 * `{searchTerms}` in it; catalogs without one fall back to the one the feed declares.
 * */
@Immutable
data class OpdsCatalog(
    val name: String,
    val url: String,
    val lang: String = "en",
    val searchTemplate: String? = null,
    val builtIn: Boolean = false,
)

/** Jackson needs a concrete holder to keep the list typed on the way back in. */
data class OpdsCatalogList(val catalogs: List<OpdsCatalog> = emptyList())

object OpdsCatalogs {
    const val GUTENBERG = "Project Gutenberg"
    const val WOLNE_LEKTURY = "Wolne Lektury"

    val builtIns: List<OpdsCatalog> = listOf(
        OpdsCatalog(
            name = GUTENBERG,
            url = "https://www.gutenberg.org/ebooks.opds/",
            lang = "en",
            // Gutenberg's own OpenSearch description is not served, so the query is spelled out.
            searchTemplate = "https://www.gutenberg.org/ebooks/search.opds/?query={searchTerms}",
            builtIn = true,
        ),
        OpdsCatalog(
            name = WOLNE_LEKTURY,
            url = "https://wolnelektury.pl/opds/",
            lang = "pl",
            builtIn = true,
        ),
    )

    fun userCatalogs(): List<OpdsCatalog> =
        getKey<OpdsCatalogList>(OPDS_CATALOGS)?.catalogs.orEmpty()

    fun all(): List<OpdsCatalog> = builtIns + userCatalogs()

    fun find(name: String): OpdsCatalog? = all().firstOrNull { it.name == name }

    /** Returns null on success, or the reason the catalog was refused. */
    fun add(name: String, url: String): AddError? {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isEmpty()) return AddError.NoName
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) return AddError.BadUrl
        if (all().any { it.name.equals(cleanName, ignoreCase = true) }) return AddError.NameTaken
        val catalogs = userCatalogs() + OpdsCatalog(name = cleanName, url = cleanUrl)
        setKey(OPDS_CATALOGS, OpdsCatalogList(catalogs))
        return null
    }

    fun remove(name: String) {
        val catalogs = userCatalogs().filterNot { it.name == name }
        setKey(OPDS_CATALOGS, OpdsCatalogList(catalogs))
    }

    enum class AddError { NoName, BadUrl, NameTaken }
}
