package com.lucianbc.receiptscan.presentation.home.drafts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.DraftItemLayoutBinding
import com.lucianbc.receiptscan.domain.drafts.DraftListItem

typealias DraftItemClick = ((DraftListItem) -> Unit)

class DraftsAdapter(private val itemCallback: DraftItemClick) : ListAdapter<DraftListItem, DraftItemViewHolder>(
    Diff()
) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DraftItemViewHolder {
        val binding = DraftItemLayoutBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return DraftItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DraftItemViewHolder, position: Int) {
        val element = getItem(position)
        holder.item = element
        holder.view.setOnClickListener { itemCallback.invoke(element) }
    }

    class Diff : DiffUtil.ItemCallback<DraftListItem>() {
        override fun areContentsTheSame(oldItem: DraftListItem, newItem: DraftListItem): Boolean {
            return oldItem == newItem
        }

        override fun areItemsTheSame(oldItem: DraftListItem, newItem: DraftListItem): Boolean {
            return oldItem.creationTimestamp == newItem.creationTimestamp
        }
    }
}

class DraftItemViewHolder(private val binding: DraftItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
    val view: View get() = binding.root
    var item: DraftListItem? = null
        set(value) {
            field = value
            binding.draftItemTitle.text = "${value?.creationTimestamp}"
        }
}