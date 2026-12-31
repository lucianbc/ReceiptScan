package com.lucianbc.receiptscan.presentation.home.receipts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentReceiptsBinding
import com.lucianbc.receiptscan.presentation.receipt.ReceiptActivity

class ReceiptsFragment :
    BaseFragment<ReceiptsViewModel>(ReceiptsViewModel::class.java) {

    private var _binding: FragmentReceiptsBinding? = null
    private val binding get() = _binding!!

    private val receiptsAdapter = ReceiptsAdapter {
        ReceiptActivity.navIntent(activity!!, it.id).apply(::startActivity)
    }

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
        setupAdapter()
        setupViews()
        observe(viewModel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentReceiptsBinding {
        val binding = DataBindingUtil.inflate<FragmentReceiptsBinding>(
            inflater,
            R.layout.fragment_receipts,
            container,
            false
        )

        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        return binding
    }

    private fun setupAdapter() {
        binding.receiptsList.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = receiptsAdapter
        }
    }

    private fun setupViews() {
        binding.currenciesCarousel.apply {
            initialize()
            onCurrencyChanged = viewModel::fetchForCurrency
        }
        binding.monthsCarousel.apply{
            initialize()
            onMonthChanged = viewModel::fetchForMonth
        }
        binding.categoriesCarousel.apply {
            initialize()
            onGroupChanged = viewModel::fetchForSpendingGroup
        }
    }

    private fun observe(viewModel: ReceiptsViewModel) {
        viewModel.receipts.observe(viewLifecycleOwner, Observer {
            receiptsAdapter.submitList(it)
        })
        viewModel.availableCurrencies.observe(viewLifecycleOwner, Observer {
            binding.currenciesCarousel.submitList(it)
        })
        viewModel.availableMonths.observe(viewLifecycleOwner, Observer {
            binding.monthsCarousel.submitList(it)
        })
        viewModel.categories.observe(viewLifecycleOwner, Observer {
            binding.categoriesCarousel.submitList(it)
        })
    }
}
