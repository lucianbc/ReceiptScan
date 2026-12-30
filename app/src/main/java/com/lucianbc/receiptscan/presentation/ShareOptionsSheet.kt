package com.lucianbc.receiptscan.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.lucianbc.receiptscan.databinding.ShareOptionsLayoutBinding

class ShareOptionsSheet : BottomSheetDialogFragment() {
    private var _binding: ShareOptionsLayoutBinding? = null
    private val binding get() = _binding!!

    var onTextOnly: (() -> Unit)? = null
    var onImageOnly: (() -> Unit)? = null
    var onBoth: (() -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = ShareOptionsLayoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textOnlyOption.setOnClickListener {
            onTextOnly?.invoke()
            dismiss()
        }
        binding.imageOnlyOption.setOnClickListener {
            onImageOnly?.invoke()
            dismiss()
        }
        binding.bothOption.setOnClickListener {
            onBoth?.invoke()
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "SHARE_OPTIONS_FORM"
    }
}