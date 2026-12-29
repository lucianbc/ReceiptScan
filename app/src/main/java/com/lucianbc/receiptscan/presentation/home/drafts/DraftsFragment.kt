package com.lucianbc.receiptscan.presentation.home.drafts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.lucianbc.receiptscan.R
import com.lucianbc.receiptscan.base.BaseFragment
import com.lucianbc.receiptscan.databinding.FragmentDraftsBinding
import com.lucianbc.receiptscan.domain.drafts.DraftListItem
import com.lucianbc.receiptscan.presentation.draft.DraftReviewActivity

class DraftsFragment : BaseFragment<DraftsViewModel>(DraftsViewModel::class.java) {

    private var _binding: FragmentDraftsBinding? = null
    private val binding get() = _binding!!
    private lateinit var draftsAdapter: DraftsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initViewModel()
        _binding = setupBinding(inflater, container)
        return binding.root
    }

    private fun setupBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentDraftsBinding {
        val binding = DataBindingUtil.inflate<FragmentDraftsBinding>(
            inflater,
            R.layout.fragment_drafts,
            container,
            false
        )
        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = viewModel
        return binding
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupAdapter()
        observe(viewModel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupAdapter() {
        draftsAdapter = DraftsAdapter(goToDraft)
        binding.draftsList.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = draftsAdapter
        }
    }

    private fun observe(viewModel: DraftsViewModel) =
        viewModel.drafts.observe(viewLifecycleOwner, Observer { it?.submit() })

    private fun List<DraftListItem>.submit() = draftsAdapter.submitList(this)

    private val goToDraft: DraftItemClick = {
        val intent = DraftReviewActivity.navIntent(activity!!, it.id)
        startActivity(intent)
    }
}
