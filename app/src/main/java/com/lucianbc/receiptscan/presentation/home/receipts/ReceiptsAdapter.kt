package com.lucianbc.receiptscan.presentation.home.receipts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.ReceiptListItemLayoutBinding
import com.lucianbc.receiptscan.domain.receipts.ReceiptListItem

class ReceiptsAdapter(private val callback: (ReceiptListItem) -> Unit) :
    ListAdapter<ReceiptListItem, ReceiptsAdapter.Holder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ReceiptListItemLayoutBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val element = getItem(position)
        holder.item = element
    }

    class Diff : DiffUtil.ItemCallback<ReceiptListItem>() {
        override fun areItemsTheSame(oldItem: ReceiptListItem, newItem: ReceiptListItem) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ReceiptListItem, newItem: ReceiptListItem): Boolean {
            return oldItem == newItem
        }
    }


    inner class Holder(private val binding: ReceiptListItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var item: ReceiptListItem? = null
            set(value) {
                field = value
                value?.let {
                    binding.receiptMerchant.text = value.merchantName
                    binding.root.setOnClickListener { callback.invoke(value) }
                }
            }
    }
}