package com.lagradost.quicknovel.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream4.compose.MultiSelectDialog
import com.lagradost.cloudstream4.compose.Screen
import com.lagradost.cloudstream4.compose.rounded
import com.lagradost.cloudstream4.rememberAppSettings
import com.lagradost.cloudstream4.state.ObserveEffect
import com.lagradost.cloudstream4.theme.CloudStreamPreviewTheme
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.MainActivity
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.opds.OpdsCatalogs
import com.lagradost.quicknovel.compose.BaseSearchBar
import com.lagradost.quicknovel.compose.isLandscape
import com.lagradost.quicknovel.ui.common.SearchResponseAction
import com.lagradost.quicknovel.ui.common.SearchResponseItem
import com.lagradost.quicknovel.ui.common.SortingMethodPair
import com.lagradost.quicknovel.ui.common.SortingMethodType
import com.lagradost.quicknovel.ui.common.ToolbarActionButton
import com.lagradost.quicknovel.ui.mainpage.SearchResponseDialog
import com.lagradost.quicknovel.util.Apis.Companion.apis
import com.lagradost.quicknovel.ui.download.SortDialog
import com.lagradost.quicknovel.util.SubtitleHelper
import com.mihon.material.padding
import com.mihon.presentation.settings.collectAsState
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet

object SearchScreen : Screen {
    @Composable
    override fun Content() {
        val store = rememberAppSettings()
        val viewModel = viewModel<HomeViewModel2> { HomeViewModel2(store) }
        val state by viewModel.state.collectAsStateWithLifecycle()
        val selectionState by store.provider.searchProvidersList.collectAsState()
        LaunchedEffect(selectionState) {
            viewModel.onAction(HomeAction.ConfigureApisNames(selectionState.toPersistentSet()))
        }

        val selectionLangState by store.provider.searchLangList.collectAsState()
        LaunchedEffect(selectionLangState) {
            viewModel.onAction(HomeAction.ConfigureApisLanguages(selectionLangState.toPersistentSet()))
        }

        ObserveEffect(viewModel.effect) { effect ->
            when (effect) {
                is HomeEffect.NavigateToMainPage -> MainActivity.openMainPage(
                    apiName = effect.api,
                    mainCategory = effect.filter.category,
                    orderBy = effect.filter.orderBy,
                    tag = effect.filter.tag,
                )

                is HomeEffect.NavigateToOpds -> MainActivity.openOpds(effect.api)
            }
        }

        SearchScreen(state, viewModel::onAction)
    }
}

@Composable
fun SearchScreen(state: HomeViewModelState, action: (HomeAction) -> Unit) {
    ShowDialog(state.filterLanguages, state.isConfigureShow, action)

    if (state.isAddCatalogShow) {
        AddCatalogDialog(
            error = state.addCatalogError,
            onDismiss = { action(HomeAction.DismissAddCatalog) },
            onConfirm = { name, url -> action(HomeAction.AddCatalog(name, url)) },
        )
    }

    state.pendingCatalogDelete?.let { name ->
        DeleteCatalogDialog(
            name = name,
            onDismiss = { action(HomeAction.DismissDeleteCatalog) },
            onConfirm = { action(HomeAction.DeleteCatalog(name)) },
        )
    }

    if (state.isSortShow) {
        SortDialog(
            items = providerSortingMethods,
            sortingMethod = state.sortingMethod,
            dismiss = {
                action(HomeAction.DismissSorting)
            },
            select = { method ->
                action(HomeAction.SetSortingMethod(method))
            }
        )
    }
    BackHandler(state.isQueryOpen) {
        action(HomeAction.CloseQuery)
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(snapAnimationSpec = null)
    val listState = rememberLazyGridState()


    val searchAction = remember<(SearchResponseAction) -> Unit>(action) {
        { item ->
            action(HomeAction.ResultAction(item))
        }
    }
    val dismissAction = remember(action) {
        {
            action(HomeAction.CloseRow)
        }
    }

    if (state.openRow != null) {
        SearchResponseDialog(state.openRow, action = searchAction, dismiss = dismissAction)
    }

    Scaffold(
        topBar = {
            BaseSearchBar(
                content = {
                    SearchActionRow(
                        isRow = state.isRow,
                        onAction = action
                    )
                },
                onQueryChange = { _ ->
                },
                onSearch = { query ->
                    action(HomeAction.Search(query))
                },
                trailingIcon = if (state.isLoading && state.isQueryOpen) {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    null
                },
                scrollBehavior = scrollBehavior,
                leadingIcon = {
                    if (state.isQueryOpen) {
                        IconButton(onClick = {
                            action(HomeAction.CloseQuery)
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_baseline_arrow_back_24),
                                contentDescription = stringResource(R.string.back_to_search),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.search_icon),
                            contentDescription = stringResource(R.string.search),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
            )
        }, modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        if (state.isQueryOpen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    // This fixes the double padding from the bottom nav bar
                    .padding(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        top = innerPadding.calculateTopPadding()
                    ),
            ) {
                items(state.searchRows, key = { item -> item.name }) { row ->
                    SearchRow(row, action)
                }
            }
        } else if (state.isRow) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    // This fixes the double padding from the bottom nav bar
                    .padding(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        top = innerPadding.calculateTopPadding()
                    ),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(state.shownMainPageApis, key = { item -> item.name }) { api ->
                    MainAPIRow(api = api, action = action)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isLandscape) 6 else 3),
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    // This fixes the double padding from the bottom nav bar
                    .padding(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        top = innerPadding.calculateTopPadding()
                    ),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.shownMainPageApis, key = { item -> item.name }) { api ->
                    MainAPIItem(api = api, action = action)
                }
            }
        }
    }
}

@Composable
fun ShowDialog(
    filterLanguages: ImmutableSet<String>, isDialogShown: Boolean, action: (HomeAction) -> Unit
) {
    if (!isDialogShown) return

    val machineTranslatedTag = stringResource(R.string.machine_translated_short)
    val entries = remember(filterLanguages, machineTranslatedTag) {
        apis.filter { api -> filterLanguages.contains(api.lang) }.associate {
            val label =
                if (filterLanguages.size > 1) {
                    "${SubtitleHelper.getFlagFromIso(it.lang) ?: "🌐"} ${it.name}"
                } else {
                    it.name
                }
            it.name to if (it.isMachineTranslated) "$label · $machineTranslatedTag" else label
        }.toPersistentMap()
    }

    val settings = rememberAppSettings()
    val apisSettings = settings.provider.searchProvidersList
    val keys = apisSettings.get().toPersistentSet()

    MultiSelectDialog(
        title = stringResource(R.string.search_providers),
        entries = entries,
        properties = DialogProperties(
            usePlatformDefaultWidth = true,
        ),
        confirmText = stringResource(R.string.ok),
        confirm = { selection: Set<String> ->
            apisSettings.set(selection)
            action(HomeAction.DismissConfigureApis)
        },
        dismissText = stringResource(R.string.cancel),
        dismiss = {
            action(HomeAction.DismissConfigureApis)
        },
        selectedKeys = keys,
    )
}

private val providerSortingMethods = persistentListOf(
    SortingMethodPair(R.string.default_sort, SortingMethodType.Default),
    SortingMethodPair(
        R.string.alpha_sort,
        SortingMethodType.Alphabetical,
        SortingMethodType.RevAlphabetical
    ),
)

@Composable
fun SearchActionRow(
    isRow: Boolean,
    onAction: (HomeAction) -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.padding.small),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)
    ) {
        ToolbarActionButton(
            label = R.string.filter,
            icon = R.drawable.ic_baseline_filter_list_24,
            onClick = { onAction(HomeAction.ConfigureApis) }
        )
        ToolbarActionButton(
            label = R.string.filter_dialog_sort_by,
            icon = R.drawable.ic_sort_24dp,
            onClick = { onAction(HomeAction.ShowSorting) }
        )
        ToolbarActionButton(
            label = R.string.display,
            icon = if (isRow) R.drawable.ic_baseline_grid_view_24 else R.drawable.ic_baseline_list_24,
            iconDescription = if (isRow) R.string.grid_view else R.string.list_view,
            onClick = { onAction(HomeAction.SetDisplay(!isRow)) }
        )
        ToolbarActionButton(
            label = R.string.opds_add_catalog,
            icon = R.drawable.ic_baseline_add_24,
            onClick = { onAction(HomeAction.OpenAddCatalog) }
        )
    }
}

@Composable
private fun MachineTranslationBadge(label: String, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.machine_translated)
    Text(
        text = label,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .rounded()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = MaterialTheme.padding.extraSmall, vertical = 2.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
fun MainAPIRow(
    api: MainAPI,
    action: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .rounded()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                onClick = { action(HomeAction.Open(api)) },
                onLongClick = { action(HomeAction.AskDeleteCatalog(api.name)) }
            )
            .padding(MaterialTheme.padding.small)
    ) {
        Image(
            painter = painterResource(api.iconId ?: R.drawable.fiber_new_24px),
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .rounded()
                .background(colorResource(api.iconBackgroundId))
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = MaterialTheme.padding.medium)
        ) {
            Text(
                text = api.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = SubtitleHelper.fromTwoLettersToLanguage(api.lang) ?: api.lang,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (api.isMachineTranslated) {
            MachineTranslationBadge(
                label = stringResource(R.string.machine_translated),
                modifier = Modifier.padding(start = MaterialTheme.padding.small)
            )
        }
    }
}

@Composable
fun MainAPIItem(
    api: MainAPI,
    modifier: Modifier = Modifier,
    action: (HomeAction) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp)
            .rounded()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                onClick = { action(HomeAction.Open(api)) },
                onLongClick = { action(HomeAction.AskDeleteCatalog(api.name)) }
            )
    ) {
        Image(
            painter = painterResource(api.iconId ?: R.drawable.fiber_new_24px),
            contentDescription = api.name,
            modifier = Modifier
                .padding(10.dp)
                .size(40.dp)
                .rounded()
                .background(colorResource(api.iconBackgroundId))
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = api.name,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (api.isMachineTranslated) {
                MachineTranslationBadge(
                    label = stringResource(R.string.machine_translated_short),
                    modifier = Modifier.padding(start = MaterialTheme.padding.extraSmall)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    CloudStreamPreviewTheme {
        SearchScreen(state = HomeViewModelState(), action = {})
    }
}

@Composable
private fun SearchRow(
    row: SearchRow,
    action: (HomeAction) -> Unit
) {
    val searchAction = remember<(SearchResponseAction) -> Unit>(action) {
        { item ->
            action(HomeAction.ResultAction(item))
        }
    }

    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clickable(onClick = {
                    action(HomeAction.OpenRow(row))
                })
        ) {
            Text(
                row.name,
                modifier = Modifier.padding(10.dp),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 20.sp
            )
            Icon(
                modifier = Modifier.padding(10.dp),
                painter = painterResource(R.drawable.ic_baseline_arrow_forward_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            items(items = row.items, key = { item -> item.randomUuid }) { response ->
                SearchResponseItem(
                    response = response,
                    action = searchAction,
                    showTitle = true,
                    modifier = Modifier.width(120.dp)
                )
            }
        }
    }
}

@Composable
private fun AddCatalogDialog(
    error: OpdsCatalogs.AddError?,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.opds_add_catalog)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.opds_catalog_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.opds_catalog_url)) },
                    singleLine = true,
                )
                if (error != null) {
                    Text(
                        text = stringResource(
                            when (error) {
                                OpdsCatalogs.AddError.NoName -> R.string.opds_error_name
                                OpdsCatalogs.AddError.BadUrl -> R.string.opds_error_url
                                OpdsCatalogs.AddError.NameTaken -> R.string.opds_error_taken
                            }
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, url) },
                enabled = name.isNotBlank() && url.isNotBlank(),
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun DeleteCatalogDialog(
    name: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.opds_remove_catalog)) },
        text = { Text(stringResource(R.string.opds_remove_catalog_message, name)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.remove))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
