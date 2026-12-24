package com.lagradost.quicknovel.ui.opds

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.fragment.findNavController
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings
import com.lagradost.cloudstream4.state.ObserveEffect
import com.lagradost.quicknovel.CommonActivity.showToast
import com.lagradost.quicknovel.R

class OpdsFragment : Fragment() {
    companion object {
        fun newInstance(apiName: String): Bundle = Bundle().apply {
            putString("apiName", apiName)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(inflater.context).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        setContent {
            val viewModel: OpdsViewModel = viewModel(
                factory = OpdsViewModel.provideFactory(requireArguments())
            )

            CloudStreamThemeAppSettings {
                val state by viewModel.state.collectAsStateWithLifecycle()

                ObserveEffect(viewModel.effect) { effect ->
                    when (effect) {
                        is OpdsEffect.Downloading -> showToast(
                            getString(R.string.opds_downloading, effect.name)
                        )

                        is OpdsEffect.Failed -> showToast(effect.error.toString())

                        OpdsEffect.NoSearch -> showToast(getString(R.string.opds_no_search))
                    }
                }

                OpdsScreen(
                    state = state,
                    action = viewModel::onAction,
                    onNavigateUp = { findNavController().navigateUp() },
                )
            }
        }
    }
}
