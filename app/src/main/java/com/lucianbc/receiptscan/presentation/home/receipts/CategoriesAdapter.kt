package com.lucianbc.receiptscan.presentation.home.receipts

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.HomeCategoryLayoutBinding
import com.lucianbc.receiptscan.domain.receipts.SpendingGroup
import com.lucianbc.receiptscan.presentation.displayName
import com.lucianbc.receiptscan.presentation.icon
import com.lucianbc.receiptscan.util.show

class CategoriesAdapter : ListAdapter<SpendingGroup, CategoriesAdapter.Holder>(Diff()) {
    fun getItemAt(position: Int) =
        getItem(position)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        HomeCategoryLayoutBinding
            .inflate(LayoutInflater.from(parent.context), parent, false)
            .let(::Holder)

    override fun onBindViewHolder(holder: Holder, position: Int) =
        getItem(position).run {
            holder.item = this
        }

    inner class Holder(private val binding: HomeCategoryLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var item: SpendingGroup? = null
            set(value) {
                field = value
                value?.let {
                    binding.categoryItemImage.setImageResource(it.icon)
                    binding.categoryItemName.text = it.displayName
                    binding.categoryItemCurrency.text = it.currency.show()
                    binding.categoryItemSum.text = it.total.show()
                }
            }
    }

    class Diff : DiffUtil.ItemCallback<SpendingGroup>() {
        override fun areItemsTheSame(oldItem: SpendingGroup, newItem: SpendingGroup): Boolean =
            oldItem == newItem

        override fun areContentsTheSame(oldItem: SpendingGroup, newItem: SpendingGroup): Boolean =
            oldItem == newItem
    }
}