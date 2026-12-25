package com.lagradost.quicknovel

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Xml
import android.view.Menu
import android.view.View
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.MenuRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commit
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.preference.PreferenceManager
import com.anggrayudi.storage.StorageFile
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.nicehttp.Requests
import com.lagradost.nicehttp.ResponseParser
import com.lagradost.nicehttp.ignoreAllSSLErrors
import com.lagradost.quicknovel.APIRepository.Companion.providersActive
import com.lagradost.quicknovel.BookDownloader2.openQuickStream
import com.lagradost.quicknovel.BookDownloader2Helper.IMPORT_SOURCE
import com.lagradost.quicknovel.BookDownloader2Helper.checkWrite
import com.lagradost.quicknovel.BookDownloader2Helper.createQuickStream
import com.lagradost.quicknovel.BookDownloader2Helper.requestRW
import com.lagradost.quicknovel.CommonActivity.activity
import com.lagradost.quicknovel.CommonActivity.updateLocale
import com.lagradost.quicknovel.DataStore.getKey
import com.lagradost.quicknovel.DataStore.getKeys
import com.lagradost.quicknovel.NotificationHelper.requestNotifications
import com.lagradost.quicknovel.downloader.BookDownloadPackage
import com.lagradost.quicknovel.downloader.BookDownloader
import com.lagradost.quicknovel.downloader.BookState
import com.lagradost.quicknovel.mvvm.logError
import com.lagradost.quicknovel.mvvm.safe
import com.lagradost.quicknovel.network.CloudflareKiller
import com.lagradost.quicknovel.providers.RedditProvider
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import com.lagradost.quicknovel.ui.download.DownloadFragment
import com.lagradost.quicknovel.ui.result.ResultFragment2
import com.lagradost.quicknovel.ui.result.ResultViewModel2
import com.lagradost.quicknovel.update.GithubScreen
import com.lagradost.quicknovel.util.Apis
import com.lagradost.quicknovel.util.Apis.Companion.apis
import com.lagradost.quicknovel.util.Apis.Companion.getApiSettings
import com.lagradost.quicknovel.util.Apis.Companion.printProviders
import com.lagradost.quicknovel.util.Coroutines
import com.lagradost.quicknovel.util.Coroutines.main
import com.lagradost.quicknovel.util.ResultCached
import com.lagradost.quicknovel.util.UIHelper.colorFromAttribute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import okhttp3.OkHttpClient
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.reflect.KClass
import androidx.core.content.edit
import com.lagradost.cloudstream4.AppSettings

class MainActivity : AppCompatActivity() {
    companion object {
        const val NAV_HOST_VIEW_ID = 0x0f010001
        private const val NAV_HOST_TAG = "navHostFragment"

        private var _mainActivity: WeakReference<MainActivity>? = null
        private var mainActivity
            get() = _mainActivity?.get()
            private set(value) {
                _mainActivity = WeakReference(value)
            }

        fun loadPreviewPage(searchResponse: SearchResponse) {
            mainActivity?.loadPopup(searchResponse.url, searchResponse.apiName)
        }

        fun loadPreviewPage(searchResponse: ImmutableSearchResponse) {
            mainActivity?.loadPopup(searchResponse)
        }

        fun loadPreviewPage(cached: ResultCached) {
            mainActivity?.loadPopup(cached)
        }

        fun importEpub() {
            mainActivity?.openEpubPicker()
        }

        fun importEpubs() {
            mainActivity?.openEpubPickers()
        }

        var app = Requests(
            OkHttpClient()
                .newBuilder()
                .ignoreAllSSLErrors()
                .readTimeout(30L, TimeUnit.SECONDS)
                .build(),
            responseParser = object : ResponseParser {
                val mapper: ObjectMapper = jacksonObjectMapper().configure(
                    DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                    false
                )

                override fun <T : Any> parse(text: String, kClass: KClass<T>): T {
                    return mapper.readValue(text, kClass.java)
                }

                override fun <T : Any> parseSafe(text: String, kClass: KClass<T>): T? {
                    return try {
                        mapper.readValue(text, kClass.java)
                    } catch (e: Exception) {
                        null
                    }
                }

                override fun writeValueAsString(obj: Any): String {
                    return mapper.writeValueAsString(obj)
                }
            }
        ).apply {
            defaultHeaders = mapOf("user-agent" to USER_AGENT)
        }

        val appWithInterceptor by lazy {
            Requests(
                baseClient = app.baseClient.newBuilder()
                    .addInterceptor(CloudflareKiller())
                    .build(),
                responseParser = app.responseParser
            ).apply {
                defaultHeaders = app.defaultHeaders
            }
        }

        // === API ===
        lateinit var navOptions: NavOptions

        fun loadResult(url: String, apiName: String, startAction: Int = 0) {
            (activity as? AppCompatActivity)?.loadResult(url, apiName, startAction)
        }

        fun Activity?.navigate(@IdRes navigation: Int, arguments: Bundle? = null) {
            try {
                if (this is FragmentActivity) {
                    val navHostFragment =
                        supportFragmentManager.findFragmentById(NAV_HOST_VIEW_ID) as? NavHostFragment?
                    navHostFragment?.navController?.navigate(navigation, arguments)
                }
            } catch (t: Throwable) {
                logError(t)
            }
        }

        fun FragmentActivity.loadResult(url: String, apiName: String, startAction: Int = 0) {
            // SearchFragment.currentDialog?.dismiss()
            runOnUiThread {
                this.navigate(
                    R.id.global_to_navigation_results,
                    ResultFragment2.newInstance(url, apiName, startAction)
                )
                /*supportFragmentManager.beginTransaction()
                        .setCustomAnimations(
                            R.anim.enter_anim,
                            R.anim.exit_anim,
                            R.anim.pop_enter,
                            R.anim.pop_exit
                        )
                        .add(R.id.homeRoot, ResultFragment().newInstance(url, apiName, startAction))
                        .commit()*/
            }
        }

        fun Activity?.loadSearchResult(card: SearchResponse, startAction: Int = 0) {
            (this as AppCompatActivity?)?.loadResult(card.url, card.apiName, startAction)
        }

        fun AppCompatActivity.loadResultFromUrl(url: String?): Boolean {
            if (url == null) return false
            for (api in apis) {
                if (url.contains(api.mainUrl)) {
                    loadResult(url, api.name)
                    return true
                }
            }

            // kinda dirty ik
            RedditProvider.getName(url)?.let { name ->
                try {
                    Coroutines.main {
                        val uri = withContext(Dispatchers.IO) {
                            createQuickStream(
                                QuickStreamData(
                                    QuickStreamMetaData(
                                        "Not found",
                                        name,
                                        RedditProvider.name,
                                    ),
                                    null,
                                    mutableListOf(ChapterData("Single Post", url, null, null))
                                )
                            )
                        }
                        openQuickStream(uri)
                    }
                } catch (e: Exception) {
                    logError(e)
                }
                return true
            }
            return false
        }

        /*fun AppCompatActivity.backPressed(): Boolean {
            this.window?.navigationBarColor =
                this.colorFromAttribute(R.attr.primaryGrayBackground)

            val currentFragment = supportFragmentManager.fragments.last {
                it.isVisible
            }

            if (currentFragment is NavHostFragment) {
                val child = currentFragment.childFragmentManager.fragments.last {
                    it.isVisible
                }
                if (child is MainPageFragment) {
                    val navController = findNavController(R.id.nav_host_fragment)
                    navController.navigate(R.id.navigation_homepage, Bundle(), navOptions)
                    return true
                }
            }

            if (currentFragment != null && supportFragmentManager.fragments.size > 2) {
                if (supportFragmentManager.fragments.size == 3) {
                    //window?.navigationBarColor =
                    //    colorFromAttribute(R.attr.primaryBlackBackground)
                }
                //MainActivity.showNavbar()
                supportFragmentManager.beginTransaction()
                    .setCustomAnimations(
                        R.anim.enter_anim,
                        R.anim.exit_anim,
                        R.anim.pop_enter,
                        R.anim.pop_exit
                    )
                    .remove(currentFragment)
                    .commitAllowingStateLoss()
                supportFragmentManager
                return true
            }
            return false
        }*/

        /* fun semihideNavbar() {
             activity
             val w: Window? = activity?.window // in Activity's onCreate() for instance
             if (w != null) {
                 val uiVisibility =
                     View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                 w.decorView.systemUiVisibility = uiVisibility
                 w.navigationBarColor =
                     activity?.getResourceColor(android.R.attr.navigationBarColor, 0.7F)
             }
         }

         fun showNavbar() {
             val w: Window? = activity.window // in Activity's onCreate() for instance
             if (w != null) {
                 w.decorView.systemUiVisibility = 0
                 w.navigationBarColor = android.R.attr.navigationBarColor
             }
         }

         fun transNavbar(trans: Boolean) {
             val w: Window? = activity.window // in Activity's onCreate() for instance
             if (w != null) {
                 if (trans) {
                     w.setFlags(
                         WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS,
                         WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                     )
                 } else {
                     w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                 }
             }
         }*/
    }

    private fun NavDestination.matchDestination(@IdRes destId: Int): Boolean =
        hierarchy.any { it.id == destId }

    private fun onNavDestinationSelected(
        @IdRes destinationId: Int,
        order: Int,
        navController: NavController,
    ): Boolean {
        val builder = NavOptions.Builder().setLaunchSingleTop(true).setRestoreState(true)
            .setEnterAnim(R.anim.enter_anim)
            .setExitAnim(R.anim.exit_anim)
            .setPopEnterAnim(R.anim.pop_enter)
            .setPopExitAnim(R.anim.pop_exit)
        if (order and Menu.CATEGORY_SECONDARY == 0) {
            builder.setPopUpTo(
                navController.graph.findStartDestination().id,
                inclusive = false,
                saveState = true
            )
        }
        val options = builder.build()
        return try {
            navController.navigate(destinationId, null, options)
            navController.currentDestination?.matchDestination(destinationId) == true
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    private val viewModel2 =
        mutableStateOf<ResultViewModel2?>(null, policy = referentialEqualityPolicy())

    fun loadPopup(
        result: ImmutableSearchResponse,
    ) {
        val api = Apis.getApiFromNameOrNull(result.apiName)
        viewModel2.value =
            ResultViewModel2(
                api = api,
                url = result.url,
                initializer = result,
                loadData = result.id == null,
                loadingResponse = result.id == null,
                appSettings = AppSettings(this)
            )
    }

    @Deprecated(message = "outdated")
    fun loadPopup(
        resultCached: ResultCached,
    ) {

    }

    @Deprecated(message = "outdated")
    fun loadPopup(card: DownloadFragment.DownloadDataLoaded) {

    }

    fun loadPopup(
        url: String,
        apiName: String,
    ) {
        val api = Apis.getApiFromNameOrNull(apiName) ?: return
        viewModel2.value = ResultViewModel2(api = api, url = url, initializer = null, appSettings = AppSettings(this))
    }

    fun importUri(uri: Uri) = safe {
        val ctx: Context = this

        safe {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val file = StorageFile.from(ctx, uri) ?: return@safe
        val name = file.name.substringBeforeLast(".")

        val id = BookDownloader2Helper.generateId(
            author = null,
            apiName = IMPORT_SOURCE,
            name = name
        )
        BookDownloader.download(
            context = ctx,
            response = ImmutableSearchResponse(
                name = name,
                apiName = IMPORT_SOURCE,
                author = null,
                url = uri.toString(),
                timeOfCached = System.currentTimeMillis(),
                lastChaptersRead = ImmutableSearchResponse.lastChaptersRead(name, id),
                chaptersRead = ImmutableSearchResponse.chaptersRead(id),
                id = id,
            ),
            bookPackage = BookDownloadPackage.Import(uri = uri)
        )

        /*

        val mimeType = file?.mimeType //ctx.contentResolver.getType(uri)
        println("Loaded epub file. Selected URI path: $uri - Name: $fileName with type $mimeType")

        ioSafe {
            try {
                if (mimeType == "application/pdf" || fileName?.endsWith(".pdf") == true) {
                    BookDownloader2.downloadPDFWorkThread(uri, ctx)
                } else {
                    BookDownloader2.downloadWorkThread(uri, ctx)
                }
            } catch (t: Throwable) {
                logError(t)
                showToast(t.message)
            }
        }*/
    }

    private val epubPathsPicker =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            uris.forEach { uri ->
                importUri(uri)
            }
        }

    //imports area -------------------------------
    private val epubPathPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            // It lies, it can be null if file manager quits.
            if (uri == null) return@registerForActivityResult
            importUri(uri)
        }

    private fun openEpubPicker() {
        safe {
            epubPathPicker.launch(
                arrayOf(
                    //"text/plain",
                    //"text/str",
                    //"application/octet-stream",
                    "application/pdf",
                    "application/epub+zip",
                )
            )
        }
    }

    private fun openEpubPickers() {
        safe {
            epubPathsPicker.launch(
                arrayOf(
                    //"text/plain",
                    //"text/str",
                    //"application/octet-stream",
                    "application/pdf",
                    "application/epub+zip",
                )
            )
        }
    }

    /* // MOON READER WONT RETURN THE DURATION, BUT THIS CAN BE USED FOR SOME USER FEEDBACK IN THE FUTURE??? SEE @moonreader
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
    }*/

    override fun onResume() {
        super.onResume()
        activity = this
        mainActivity = this
    }

    /*override fun onBackPressed() {
        if (backPressed()) return
        super.onBackPressed()
    }*/

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND) {
            val extraText = try { // I don't trust android
                intent.getStringExtra(Intent.EXTRA_TEXT)
            } catch (e: Exception) {
                null
            }
            val cd = intent.clipData
            val item = if (cd != null && cd.itemCount > 0) cd.getItemAt(0) else null
            val url = item?.text?.toString()

            // idk what I am doing, just hope any of these work
            if (item?.uri != null && loadResultFromUrl(item.uri?.toString())) {
                return
            }
            if (url != null && loadResultFromUrl(url)) {
                return
            }
            if (extraText != null && loadResultFromUrl(extraText)) {
                return
            }
        }
        val data: String? = intent.data?.toString()
        loadResultFromUrl(data)
    }

    override fun onNewIntent(intent: Intent) {
        handleIntent(intent)
        super.onNewIntent(intent)
    }


    private var currentDestinationId by mutableStateOf<Int?>(null)

    private val navBarDestinations = setOf(
        R.id.navigation_mainpage,
        R.id.navigation_homepage,
        R.id.navigation_history,
        R.id.navigation_download,
        R.id.navigation_updates,
        R.id.navigation_search,
        R.id.navigation_settings,
    )

    private fun updateNavBar(destination: NavDestination) {
        currentDestinationId = destination.id
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateLocale() // android fucks me by chaining lang when rotating the phone
    }

    private var navController: NavController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        mainActivity = this

        // Catalogs are stored, so the provider list has to pick them up before anything
        // resolves a provider by name, e.g. a downloaded book in the library.
        Apis.reload()

        BookState.setup(this)

        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)

        val settingsManager = PreferenceManager.getDefaultSharedPreferences(this)
        CommonActivity.loadThemes(this)
        CommonActivity.init(this)

        super.onCreate(savedInstanceState)

        val bottomNavItems = readBottomNavItems(this, R.menu.bottom_nav_menu)

        setContent {
            CloudStreamThemeAppSettings {
                MainShell(
                    navItems = bottomNavItems,
                    currentDestinationId = currentDestinationId,
                    navBarDestinationIds = navBarDestinations,
                    onDestinationSelected = { destinationId ->
                        navController?.let { controller ->
                            onNavDestinationSelected(destinationId, 0, controller)
                        }
                    },
                    navHost = {
                        AndroidView(
                            factory = { context -> createNavHostContainer(context) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )

                var nullableViewmodel by viewModel2
                nullableViewmodel?.let { viewModel ->
                    val viewModelState by viewModel.state.collectAsState()
                    MainActivityScreen.Content(
                        state = viewModelState,
                        onAction = viewModel::onAction,
                        onDismissRequest = {
                            nullableViewmodel = null
                        }
                    )
                }

                GithubScreen.Content()
            }
        }

        val apiNames = getApiSettings()
        providersActive = apiNames
        settingsManager.edit {
            putStringSet(getString(R.string.search_providers_list_key), providersActive)
        }
        /*
        val apiName = settingsManager.getString(getString(R.string.provider_list_key), apis[0].name)
        activeAPI = getApiFromName(apiName ?: apis[0].name)
        val edit = settingsManager.edit()
        edit.putString(getString(R.string.provider_list_key, activeAPI.name), activeAPI.name)
        edit.apply()*/

        thread { // IDK, WARMUP OR SMTH, THIS WILL JUST REDUCE THE INITIAL LOADING TIME FOR DOWNLOADS, NO REAL USAGE, SEE @WARMUP
            val keys = getKeys(DOWNLOAD_FOLDER)
            for (k in keys) {
                getKey<DownloadFragment.DownloadData>(k)
            }
        }

        if (!checkWrite()) {
            requestRW()
        }
        // Note that android can normally not request 2 permissions at once
        // But storage permissions are not required for android 13, but notifications are
        requestNotifications()

        printProviders()

        //loadResult("https://www.novelpassion.com/novel/battle-frenzy")
        //loadResult("https://www.royalroad.com/fiction/40182/only-villains-do-that", MainActivity.activeAPI.name)
        thread {
            test()
        }
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    window?.navigationBarColor = colorFromAttribute(R.attr.primaryGrayBackground)
                    updateLocale()

                    // If we don't disable we end up in a loop with default behavior calling
                    // this callback as well, so we disable it, run default behavior,
                    // then re-enable this callback so it can be used for next back press.
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        )
    }

    private fun createNavHostContainer(context: Context): FragmentContainerView =
        FragmentContainerView(context).apply {
            id = NAV_HOST_VIEW_ID

            val restored =
                supportFragmentManager.findFragmentById(NAV_HOST_VIEW_ID) as? NavHostFragment
            if (restored != null) {
                bindNavHost(restored)
                handleIntent(intent)
                return@apply
            }

            val navHostFragment = NavHostFragment.create(R.navigation.mobile_navigation)
            supportFragmentManager.commit {
                add(NAV_HOST_VIEW_ID, navHostFragment, NAV_HOST_TAG)
            }
            post {
                supportFragmentManager.executePendingTransactions()
                bindNavHost(navHostFragment)
                handleIntent(intent)
            }
        }

    private fun bindNavHost(navHostFragment: NavHostFragment) {
        if (navController != null) return
        val controller = navHostFragment.navController
        navController = controller

        controller.addOnDestinationChangedListener { _: NavController, navDestination: NavDestination, bundle: Bundle? ->
            // Intercept search and add a query
            updateNavBar(navDestination)
            /*if (navDestination.matchDestination(R.id.navigation_search) && !nextSearchQuery.isNullOrBlank()) {
                bundle?.apply {
                    this.putString(SearchFragment.SEARCH_QUERY, nextSearchQuery)
                }
            }

            if (isTvSettings()) {
                if (navDestination.matchDestination(R.id.navigation_home)) {
                    attachBackPressedCallback()
                } else detachBackPressedCallback()
            }*/
        }

        // Adding the listener does not replay the current destination, so a restored graph
        // would keep whatever tab the bar marked on its own.
        controller.currentDestination?.let { updateNavBar(it) }

        navOptions = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setEnterAnim(R.anim.nav_enter_anim)
            .setExitAnim(R.anim.nav_exit_anim)
            .setPopEnterAnim(R.anim.nav_pop_enter)
            .setPopExitAnim(R.anim.nav_pop_exit)
            .setPopUpTo(controller.graph.startDestinationId, false)
            .build()
    }

    fun test() {
        // val response = app.get("https://ranobes.net/up/a-bored-lich/936969-1.html")
        // println(response.text)
    }
}

private data class BottomNavItem(
    @IdRes val id: Int,
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
)

private fun readBottomNavItems(context: Context, @MenuRes menuRes: Int): List<BottomNavItem> {
    val itemAttributes = intArrayOf(android.R.attr.id, android.R.attr.icon, android.R.attr.title)
    val items = mutableListOf<BottomNavItem>()
    val parser = context.resources.getXml(menuRes)
    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
            val attributes = context.obtainStyledAttributes(
                Xml.asAttributeSet(parser),
                itemAttributes,
            )
            val id = attributes.getResourceId(0, View.NO_ID)
            val icon = attributes.getResourceId(1, 0)
            val title = attributes.getResourceId(2, 0)
            attributes.recycle()
            if (id != View.NO_ID && icon != 0 && title != 0) {
                items.add(BottomNavItem(id = id, icon = icon, title = title))
            }
        }
        parser.next()
    }
    parser.close()
    return items
}

@Composable
private fun MainShell(
    navItems: List<BottomNavItem>,
    currentDestinationId: Int?,
    navBarDestinationIds: Set<Int>,
    onDestinationSelected: (Int) -> Unit,
    navHost: @Composable () -> Unit,
) {
    val isNavBarVisible =
        currentDestinationId == null || navBarDestinationIds.contains(currentDestinationId)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isNavBarVisible) {
                NavigationBar {
                    navItems.forEach { item ->
                        NavigationBarItem(
                            selected = item.id == currentDestinationId,
                            onClick = { onDestinationSelected(item.id) },
                            icon = {
                                Icon(
                                    painter = painterResource(item.icon),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(text = stringResource(item.title)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            navHost()
        }
    }
}
