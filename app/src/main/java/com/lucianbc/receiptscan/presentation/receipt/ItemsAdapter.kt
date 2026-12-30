package com.lucianbc.receiptscan.presentation.receipt

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.ReceiptItemLayoutBinding
import com.lucianbc.receiptscan.domain.receipts.Product
import com.lucianbc.receiptscan.util.show

class ItemsAdapter : ListAdapter<Product, ItemsAdapter.Holder>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ReceiptItemLayoutBinding
            .inflate(LayoutInflater.from(parent.context), parent, false)
            .let { Holder(it) }

    override fun onBindViewHolder(holder: Holder, position: Int) =
        getItem(position)
            .let { holder.product = it }


    class Holder(private val binding: ReceiptItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var product: Product? = null
            set(value) {
                field = value
                binding.itemName.text = value?.name
                binding.itemPrice.text = value?.price.show()
            }
    }

    class Diff : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product) =
            oldItem == newItem

        override fun areContentsTheSame(oldItem: Product, newItem: Product) =
            oldItem == newItem
    }
}