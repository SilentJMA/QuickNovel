package com.lagradost.quicknovel.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.quicknovel.MainAPI
import com.lagradost.quicknovel.MainActivity.Companion.navigate
import com.lagradost.quicknovel.R
import com.lagradost.quicknovel.ui.mainpage.MainPageFragment

class HomeFragment : Fragment() {
    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(inflater.context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        setContent {
            val lifecycleOwner = LocalLifecycleOwner.current
            var apis by remember { mutableStateOf(viewModel.homeApis.value.orEmpty()) }

            DisposableEffect(lifecycleOwner, viewModel) {
                val observer = Observer<List<MainAPI>> { providers -> apis = providers }
                viewModel.homeApis.observe(lifecycleOwner, observer)
                onDispose { viewModel.homeApis.removeObserver(observer) }
            }

            CloudStreamThemeAppSettings {
                HomeScreen(apis = apis) { api ->
                    activity?.navigate(
                        R.id.global_to_navigation_mainpage,
                        MainPageFragment.newInstance(api.name)
                    )
                }
            }
        }
    }
}
