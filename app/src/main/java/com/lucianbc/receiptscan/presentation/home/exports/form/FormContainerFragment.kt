package com.lucianbc.receiptscan.presentation.home.exports.form

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import androidx.viewpager.widget.ViewPager
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentFormContainerBinding
import com.lucianbc.receiptscan.domain.export.ExportException

class FormContainerFragment :
    BaseFragment<FormViewModel>(FormViewModel::class.java) {

    private var _binding: FragmentFormContainerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initParentViewModel()
        _binding = setupBinding(inflater, container)
        return binding.root
    }

    private fun setupBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentFormContainerBinding {
        val binding = DataBindingUtil.inflate<FragmentFormContainerBinding>(
            inflater,
            R.layout.fragment_form_container,
            container,
            false
        )
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner
        return binding
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = OptionsAdapter(childFragmentManager)
        binding.exportOptionsPager.offscreenPageLimit = adapter.count
        binding.exportOptionsPager.adapter = adapter

        binding.exportOptionsPager.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
            override fun onPageScrollStateChanged(state: Int) {
            }

            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
            }

            override fun onPageSelected(position: Int) {
                viewModel.option.value =
                    if (position == adapter.count - 1) FormViewModel.Option.Check else FormViewModel.Option.Next
            }
        })

        binding.wormDotsIndicator.attachTo(binding.exportOptionsPager)

        binding.actionButton.setOnClickListener {
            if (viewModel.option.value == FormViewModel.Option.Next) {
                binding.exportOptionsPager.currentItem = binding.exportOptionsPager.currentItem + 1
            } else {
                try {
                    val session = viewModel.validateInput()
                    val result = Bundle().apply {
                        putParcelable(RESULT_SESSION, session)
                    }
                    parentFragmentManager.setFragmentResult(REQUEST_KEY, result)
                    parentFragmentManager.popBackStack()
                } catch (e: ExportException) {
                    context?.let { ctx ->
                        Toast.makeText(ctx, e.error.name, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        binding.closeFormBtn.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "EXPORT_FORM_CONTAINER"
        const val REQUEST_KEY = "EXPORT_FORM_RESULT"
        const val RESULT_SESSION = "SESSION"
    }
}
