package com.lucianbc.receiptscan.presentation.draft

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Observer
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentAnnotationsBinding
import com.lucianbc.receiptscan.presentation.service.swapImageBitmap

class ReceiptImageFragment
    : BaseFragment<DraftViewModel>(DraftViewModel::class.java) {
    private var _binding: FragmentAnnotationsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initParentViewModel()
        _binding = FragmentAnnotationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observe(viewModel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun observe(viewModel: DraftViewModel) {
        viewModel.receiptImage.observe(viewLifecycleOwner, Observer {
            binding.receiptView.swapImageBitmap(it)
        })
    }
}
