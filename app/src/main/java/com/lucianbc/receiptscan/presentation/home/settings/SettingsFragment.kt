package com.lucianbc.receiptscan.presentation.home.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentSettingsBinding
import com.lucianbc.receiptscan.presentation.Event
import org.greenrobot.eventbus.EventBus
import javax.inject.Inject

class SettingsFragment
    : BaseFragment<SettingsViewModel>(SettingsViewModel::class.java) {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var eventBus: EventBus

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initViewModel()
        _binding = setupBinding(inflater, container)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActions()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBinding(
        inflater: LayoutInflater, container: ViewGroup?
    ): FragmentSettingsBinding =
        DataBindingUtil.inflate<FragmentSettingsBinding>(
            inflater,
            R.layout.fragment_settings,
            container,
            false
        ).apply {
            viewModel = this@SettingsFragment.viewModel
            lifecycleOwner = this@SettingsFragment
        }

    private fun setupActions() {
        binding.currencyForm.setOnClickListener { eventBus.post(Event.CurrencyTapped(viewModel::update)) }
        binding.categoryForm.setOnClickListener { eventBus.post(Event.CategoryTapped(viewModel::update)) }
        binding.sendReceiptForm.setOnClickListener {
            binding.switch1.toggle()
        }
    }
}

