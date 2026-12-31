package com.lucianbc.receiptscan.presentation.draft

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
        return Holder(binding) { product -> onItemEdit?.invoke(product) }
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val element = getItem(position)
        holder.productEntity = element
    }

    override fun onViewRecycled(holder: Holder) {
        super.onViewRecycled(holder)
        holder.productEntity = null
    }

    fun bindSwipe(recyclerView: RecyclerView) {
        ItemTouchHelper(
            object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ) = false

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                    val position = viewHolder.adapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        val product = getItem(position)
                        onItemSwipe?.invoke(product)
                    }
                }
            }
        ).attachToRecyclerView(recyclerView)
    }

    class Holder(
        private val binding: EditableItemLayoutBinding,
        private val onItemEdit: Callback<Product>?
    ) : RecyclerView.ViewHolder(binding.root) {
        private var isBinding = false

        init {
            binding.itemName.addTextChangedListener { editable ->
                if (isBinding) return@addTextChangedListener
                val current = productEntity ?: return@addTextChangedListener
                val updatedName = editable?.toString() ?: ""
                if (current.name != updatedName) {
                    current.name = updatedName
                    onItemEdit?.invoke(current)
                }
            }
            binding.itemPrice.addTextChangedListener { editable ->
                if (isBinding) return@addTextChangedListener
                val current = productEntity ?: return@addTextChangedListener
                val parsed = editable?.toString()?.toFloatOrNull()
                if (parsed != null && parsed.isFinite() && current.price != parsed) {
                    current.price = parsed
                    onItemEdit?.invoke(current)
                }
            }
        }

        var productEntity: Product? = null
            set(value) {
                field = value
                isBinding = true
                try {
                    val newName = value?.name ?: ""
                    if (binding.itemName.text?.toString() != newName) {
                        binding.itemName.setText(newName)
                    }
                    val newPrice = value?.price?.toString() ?: ""
                    if (binding.itemPrice.text?.toString() != newPrice) {
                        binding.itemPrice.setText(newPrice)
                    }
                } finally {
                    isBinding = false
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
