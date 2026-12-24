package com.lagradost.quicknovel.ui.search

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.cloudstream4.state.ActionHandler
import com.lagradost.cloudstream4.state.DefaultEffectContainer
import com.lagradost.cloudstream4.state.DefaultStateContainer
import com.lagradost.cloudstream4.state.EffectContainer
import com.lagradost.cloudstream4.state.SingleActiveQuery
import com.lagradost.cloudstream4.state.StateContainer
import com.lagradost.quicknovel.APIRepository
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.opds.OpdsCatalogs
import com.lagradost.quicknovel.providers.OpdsProvider
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import com.lagradost.quicknovel.ui.common.SearchResponseAction
import com.lagradost.quicknovel.ui.common.SortingMethodType
import com.lagradost.quicknovel.ui.mainpage.FilterQuery
import com.lagradost.quicknovel.ui.search.HomeEffect.NavigateToMainPage
import com.lagradost.quicknovel.ui.search.HomeEffect.NavigateToOpds
import com.lagradost.quicknovel.util.Apis
import com.lagradost.quicknovel.util.cmap
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Immutable
data class HomeViewModelState(
    val allApis: ImmutableList<MainAPI> = Apis.apis.toImmutableList(),
    val mainPageApis: ImmutableList<MainAPI> = allApis.filter { api -> api.hasMainPage }
        .toImmutableList(),
    val shownMainPageApis: ImmutableList<MainAPI> = mainPageApis,
    val filterNames: ImmutableSet<String> = persistentSetOf(),
    val filterLanguages: ImmutableSet<String> = persistentSetOf(),
    val isConfigureShow: Boolean = false,
    val isSortShow: Boolean = false,
    val sortingMethod: SortingMethodType = SortingMethodType.Default,
    val isRow: Boolean = false,
    val searchRows: PersistentList<SearchRow> = persistentListOf(),
    val isLoading: Boolean = false,
    val isQueryOpen: Boolean = false,
    val openRow: SearchRow? = null,
    val isAddCatalogShow: Boolean = false,
    val addCatalogError: OpdsCatalogs.AddError? = null,
    val pendingCatalogDelete: String? = null,
)

@Immutable
data class SearchRow(
    val name: String,
    val items: ImmutableList<ImmutableSearchResponse> = persistentListOf(),
    val error: Throwable? = null,
)

@Immutable
sealed class HomeAction {
    data class Search(val query: String) : HomeAction()
    object ConfigureApis : HomeAction()
    object DismissConfigureApis : HomeAction()
    object ShowSorting : HomeAction()
    object DismissSorting : HomeAction()
    data class SetSortingMethod(val method: SortingMethodType) : HomeAction()
    data class SetDisplay(val isRow: Boolean) : HomeAction()
    data class Open(val item: MainAPI) : HomeAction()
    data class ConfigureApisNames(val names: ImmutableSet<String>) : HomeAction()
    data class ConfigureApisLanguages(val languages: ImmutableSet<String>) : HomeAction()
    object CloseQuery : HomeAction()
    data class ResultAction(val action: SearchResponseAction) : HomeAction()
    data class OpenRow(val row: SearchRow) : HomeAction()
    object CloseRow : HomeAction()
    object OpenAddCatalog : HomeAction()
    object DismissAddCatalog : HomeAction()
    data class AddCatalog(val name: String, val url: String) : HomeAction()
    data class AskDeleteCatalog(val name: String) : HomeAction()
    object DismissDeleteCatalog : HomeAction()
    data class DeleteCatalog(val name: String) : HomeAction()
}
@Immutable
sealed class HomeEffect {
    data class NavigateToMainPage(val api: String, val filter: FilterQuery) : HomeEffect()
    data class NavigateToOpds(val api: String) : HomeEffect()
}

class HomeViewModel2(
    val appSettings: AppSettings,
) : ViewModel(),
    StateContainer<HomeViewModelState> by DefaultStateContainer(
        HomeViewModelState(
            sortingMethod = appSettings.provider.sortingMethod.get(),
            isRow = appSettings.provider.isRow.get()
        )
    ),
    ActionHandler<HomeAction>,
    EffectContainer<HomeEffect> by DefaultEffectContainer() {

    /*companion object {
        // Todo do this with injection of perf instead?
        fun provideFactory(selection: PreferenceData<Set<String>>) = viewModelFactory {
            initializer {
                val selection = selection.get()
                val state = HomeViewModelState()
                HomeViewModel2(
                    state.copy(shownMainPageApis = state.shownMainPageApis.filter { api ->
                        selection.contains(
                            api.name
                        )
                    }.toPersistentList())
                )
            }
        }
    }*/

    fun filterApis(
        apis: ImmutableList<MainAPI>,
        names: ImmutableSet<String>,
        languages: ImmutableSet<String>
    ): ImmutableList<MainAPI> {
        if (names.isEmpty() || languages.isEmpty()) return persistentListOf()

        val filtered = apis.filter { api ->
            languages.contains(api.lang) && names.contains(
                api.name
            )
        }

        val sorted = when (appSettings.provider.sortingMethod.get()) {
            SortingMethodType.Default -> filtered
            SortingMethodType.Alphabetical -> filtered.sortedBy { api -> api.name.lowercase() }
            SortingMethodType.RevAlphabetical -> filtered.sortedByDescending { api -> api.name.lowercase() }
            else -> filtered
        }

        return sorted.toPersistentList()
    }

    override fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.ConfigureApis -> {
                updateState {
                    copy(isConfigureShow = true)
                }
            }

            is HomeAction.Open -> {
                viewModelScope.launch {
                    postEffect {
                        if (action.item is OpdsProvider) {
                            NavigateToOpds(action.item.name)
                        } else {
                            NavigateToMainPage(action.item.name, FilterQuery())
                        }
                    }
                }
            }

            is HomeAction.Search -> {
                search(action.query)
            }

            HomeAction.DismissConfigureApis -> {
                updateState {
                    copy(isConfigureShow = false)
                }
            }

            is HomeAction.ConfigureApisNames -> {
                updateState {
                    copy(
                        filterNames = action.names,
                        shownMainPageApis = filterApis(
                            mainPageApis,
                            action.names,
                            filterLanguages
                        )
                    )
                }
            }

            is HomeAction.ConfigureApisLanguages -> {
                updateState {
                    copy(
                        filterLanguages = action.languages,
                        shownMainPageApis = filterApis(
                            mainPageApis,
                            filterNames,
                            action.languages
                        )
                    )
                }
            }

            HomeAction.ShowSorting -> {
                updateState {
                    copy(isSortShow = true)
                }
            }

            HomeAction.DismissSorting -> {
                updateState {
                    copy(isSortShow = false)
                }
            }

            is HomeAction.SetSortingMethod -> {
                appSettings.provider.sortingMethod.set(action.method)
                updateState {
                    copy(
                        sortingMethod = action.method,
                        isSortShow = false,
                        shownMainPageApis = filterApis(mainPageApis, filterNames, filterLanguages)
                    )
                }
            }

            is HomeAction.SetDisplay -> {
                appSettings.provider.isRow.set(action.isRow)
                updateState {
                    copy(
                        isRow = action.isRow,
                        shownMainPageApis = filterApis(mainPageApis, filterNames, filterLanguages)
                    )
                }
            }

            HomeAction.CloseQuery -> updateState {
                copy(isQueryOpen = false)
            }

            is HomeAction.ResultAction -> {
                resultAction(action.action)
            }

            HomeAction.CloseRow -> {
                updateState {
                    copy(openRow = null)
                }
            }

            is HomeAction.OpenRow -> {
                updateState {
                    copy(openRow = action.row)
                }
            }

            HomeAction.OpenAddCatalog -> {
                updateState {
                    copy(isAddCatalogShow = true, addCatalogError = null)
                }
            }

            HomeAction.DismissAddCatalog -> {
                updateState {
                    copy(isAddCatalogShow = false, addCatalogError = null)
                }
            }

            is HomeAction.AddCatalog -> {
                val error = OpdsCatalogs.add(action.name, action.url)
                if (error != null) {
                    updateState {
                        copy(addCatalogError = error)
                    }
                } else {
                    val enabled = appSettings.provider.searchProvidersList.get() + action.name.trim()
                    appSettings.provider.searchProvidersList.set(enabled)
                    updateState {
                        copy(isAddCatalogShow = false, addCatalogError = null)
                    }
                    reloadCatalogProviders()
                }
            }

            is HomeAction.AskDeleteCatalog -> {
                if (OpdsCatalogs.userCatalogs().any { it.name == action.name }) {
                    updateState {
                        copy(pendingCatalogDelete = action.name)
                    }
                }
            }

            HomeAction.DismissDeleteCatalog -> {
                updateState {
                    copy(pendingCatalogDelete = null)
                }
            }

            is HomeAction.DeleteCatalog -> {
                OpdsCatalogs.remove(action.name)
                val enabled = appSettings.provider.searchProvidersList.get() - action.name
                appSettings.provider.searchProvidersList.set(enabled)
                updateState {
                    copy(pendingCatalogDelete = null)
                }
                reloadCatalogProviders()
            }
        }
    }

    /** Rebuilds the source grid after a catalog was added or removed. */
    private fun reloadCatalogProviders() {
        Apis.reload()
        val all = Apis.apis.toImmutableList()
        val mainPage = all.filter { api -> api.hasMainPage }.toImmutableList()
        updateState {
            copy(
                allApis = all,
                mainPageApis = mainPage,
                shownMainPageApis = if (filterNames.isEmpty() || filterLanguages.isEmpty()) {
                    shownMainPageApis
                } else {
                    filterApis(mainPage, filterNames, filterLanguages)
                },
            )
        }
    }

    private fun resultAction(action: SearchResponseAction) {
        action.doAction()
    }

    val searchQuery = SingleActiveQuery(Dispatchers.IO)

    private fun search(query: String) = viewModelScope.launch {
        searchQuery.launch {
            val state = state.value
            val searchApis = filterApis(state.allApis, state.filterNames, state.filterLanguages)
            searchQuery(query, searchApis)
        }
    }

    private suspend fun searchQuery(query: String, apis: ImmutableList<MainAPI>) {
        updateState {
            copy(
                isQueryOpen = true,
                isLoading = true,
                searchRows = persistentListOf()
            )
        }
        apis.cmap { api ->
            APIRepository(api).searchResult(query).onSuccess { value ->
                val row = SearchRow(name = api.name, items = value.toImmutableList())
                updateState {
                    if (value.isEmpty()) {
                        copy(searchRows = searchRows.adding(row))
                    } else {
                        val hasResults = searchRows.count { it.items.isNotEmpty() }
                        copy(searchRows = searchRows.addingAt(hasResults, row))
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                val row = SearchRow(name = api.name, error = error)
                updateState {
                    copy(searchRows = searchRows.adding(row))
                }
            }
        }
        updateState {
            copy(isLoading = false)
        }
    }
}