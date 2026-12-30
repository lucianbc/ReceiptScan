package com.lucianbc.receiptscan.presentation.home.exports

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentExportBinding
import com.lucianbc.receiptscan.infrastructure.services.ExportService
import com.lucianbc.receiptscan.presentation.Event
import org.greenrobot.eventbus.EventBus
import javax.inject.Inject

class ExportFragment
    : BaseFragment<ExportViewModel>(ExportViewModel::class.java) {

    private var _binding: FragmentExportBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var eventBus: EventBus

    private val adapter = ExportsAdapter { i -> activity?.startActivity(i) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initViewModel()
        _binding = FragmentExportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.createExportBtn.setOnClickListener {
            eventBus.post(Event.ExportForm { s ->
                activity?.let {
                    ExportService.intent(activity!!, s).let(it::startService)
                }
                fragmentManager?.popBackStack()
            })
        }
        setupAdapter()
        observe(viewModel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupAdapter() {
        binding.exportsList.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = this@ExportFragment.adapter
        }
    }

    private fun observe(viewModel: ExportViewModel) {
        viewModel.exports.observe(viewLifecycleOwner, Observer(adapter::submitList))
    }
}
