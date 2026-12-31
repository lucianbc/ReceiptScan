package com.lucianbc.receiptscan.presentation.draft

import android.text.Editable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.EditableItemLayoutBinding
import com.lucianbc.receiptscan.domain.drafts.Product
import com.lucianbc.receiptscan.util.Callback

class ItemsAdapter : ListAdapter<Product, ItemsAdapter.Holder>(Diff()) {
    var onItemEdit: Callback<Product>? = null
    var onItemSwipe: Callback<Product>? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = EditableItemLayoutBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return Holder(binding, onItemEdit)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val element = getItem(position)
        holder.productEntity = element
    }

    fun bindSwipe(recyclerView: RecyclerView) {
        ItemTouchHelper(
            object: ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ) = false

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                    val position = viewHolder.adapterPosition
                    val product = getItem(position)
                    onItemSwipe?.invoke(product)
                }
            }
        ).attachToRecyclerView(recyclerView)
    }

    class Holder(
        private val binding: EditableItemLayoutBinding,
        private val onItemEdit: Callback<Product>?
    ): RecyclerView.ViewHolder(binding.root) {
        private val editable = Editable.Factory.getInstance()
        var productEntity: Product? = null
            set(value) {
                field = value
                binding.itemName.text = value?.let { editable.newEditable(it.name) }
                binding.itemPrice.text = value?.let { editable.newEditable(it.price.toString()) }
                binding.itemName.addTextChangedListener {
                    value?.apply {
                        name = it.toString()
                        onItemEdit?.invoke(this)
                    }
                }
                binding.itemPrice.addTextChangedListener {
                    it.toString().toFloatOrNull()?.let { np ->
                        value?.apply {
                            price = np
                            onItemEdit?.invoke(this)
                        }
                    }
                }
            }
    }

    class Diff : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem == newItem
        }
    }
}
