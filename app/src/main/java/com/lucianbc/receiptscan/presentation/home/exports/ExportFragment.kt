package com.lucianbc.receiptscan.presentation.home.exports

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentExportBinding
import com.lucianbc.receiptscan.domain.export.Session
import com.lucianbc.receiptscan.infrastructure.services.ExportService
import com.lucianbc.receiptscan.presentation.Event
import com.lucianbc.receiptscan.presentation.home.exports.form.FormContainerFragment
import org.greenrobot.eventbus.EventBus
import javax.inject.Inject

class ExportFragment :
    BaseFragment<ExportViewModel>(ExportViewModel::class.java) {

    private var _binding: FragmentExportBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var eventBus: EventBus

    private val adapter = ExportsAdapter { intent ->
        activity?.let { act ->
            try {
                act.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(act, "No app available to open download link", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
        parentFragmentManager.setFragmentResultListener(
            FormContainerFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            bundle.getParcelable<Session>(FormContainerFragment.RESULT_SESSION)?.let { session ->
                activity?.let { act ->
                    ExportService.intent(act, session).let(act::startService)
                }
            }
        }
        binding.createExportBtn.setOnClickListener {
            eventBus.post(Event.ExportForm)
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
