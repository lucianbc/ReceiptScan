package com.lucianbc.receiptscan.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dagger.android.support.DaggerFragment
import javax.inject.Inject

abstract class BaseFragment<VM : ViewModel> (
    private val vm: Class<VM>
) : DaggerFragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    protected lateinit var viewModel: VM

    protected fun initViewModel() {
        viewModel = ViewModelProvider(this, viewModelFactory).get(vm)
    }

    protected fun initParentViewModel() {
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(vm)
    }
}