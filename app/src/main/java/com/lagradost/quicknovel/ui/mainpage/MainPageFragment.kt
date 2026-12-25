package com.lagradost.quicknovel.ui.mainpage

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream4.BaseComposeFragment
import com.lagradost.cloudstream4.state.ObserveEffect
import com.lagradost.quicknovel.CommonActivity.showToast

class MainPageFragment : BaseComposeFragment() {
    companion object {
        fun newInstance(
            apiName: String,
            mainCategory: Int? = null,
            orderBy: Int? = null,
            tag: Int? = null
        ): Bundle =
            Bundle().apply {
                putString("apiName", apiName)

                if (mainCategory != null)
                    putInt("mainCategory", mainCategory)
                if (orderBy != null)
                    putInt("orderBy", orderBy)
                if (tag != null)
                    putInt("tag", tag)
            }

        fun newInstance(
            apiName: String,
            filter: FilterQuery,
        ): Bundle =
            Bundle().apply {
                putString("apiName", apiName)
                putInt("mainCategory", filter.category)
                putInt("orderBy", filter.orderBy)
                putInt("tag", filter.tag)
            }
    }

    @Composable
    override fun Content() {
        val viewModel: MainPageViewModel2 =
            viewModel(factory = MainPageViewModel2.provideFactory(requireArguments()))
        val state by viewModel.state.collectAsStateWithLifecycle()

        ObserveEffect(viewModel.effect) { effect ->
            when (effect) {
                is MainPageEffect.ErrorLoading -> showToast(effect.error.toString())
            }
        }

        MainPageScreen(state, viewModel::onAction)
    }
}
