package com.lucianbc.receiptscan.presentation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.CategoryItemLayoutBinding
import com.lucianbc.receiptscan.databinding.FragmentCategoryBinding
import com.lucianbc.receiptscan.domain.model.Category
import java.util.*

class CategoryFragment : Fragment() {

    private var _binding: FragmentCategoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var _adapter: CategoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _adapter = CategoryAdapter { selected ->
            val result = Bundle().apply {
                putString(RESULT_CATEGORY_NAME, selected.name)
            }
            parentFragmentManager.setFragmentResult(REQUEST_KEY, result)
            parentFragmentManager.popBackStack()
        }
        binding.categoriesList.apply {
            adapter = _adapter
            layoutManager = GridLayoutManager(activity, 2)
        }
        (binding.categoryToolbar.menu.getItem(0).actionView as SearchView)
            .apply(::initSearch)
        binding.categoryToolbar.apply {
            setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
            setNavigationOnClickListener {
                activity?.onBackPressed()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun initSearch(view: SearchView) {
        view.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false

            override fun onQueryTextChange(newText: String?): Boolean {
                _adapter.filter.filter(newText)
                return false
            }
        })
    }

    companion object {
        const val TAG = "CATEGORIES"
        const val REQUEST_KEY = "CATEGORY_PICKER_RESULT"
        const val RESULT_CATEGORY_NAME = "CATEGORY_NAME"
    }
}

private class CategoryAdapter(
    private val callback: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.Holder>(Diff()), Filterable {

    private var allItems = emptyList<Category>()

    init {
        submitList(Category.values().asList())
    }

    override fun submitList(list: List<Category>?) {
        list?.let { allItems = list }
        super.submitList(list)
    }

    private fun submitWithoutSave(list: List<Category>?) = super.submitList(list)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = CategoryItemLayoutBinding.inflate(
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

    override fun getFilter() = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            return FilterResults().apply {
                values = filterCategories(constraint, allItems)
            }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            submitWithoutSave(results?.values as List<Category>?)
        }
    }

    inner class Holder(private val binding: CategoryItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var item: Category? = null
            set(value) {
                field = value
                value?.let {
                    binding.root.setOnClickListener {
                        value.let(callback)
                    }
                    binding.categoryName.text = value.displayName
                    binding.categoryIc.setImageResource(value.icon)
                }
            }
    }

    class Diff : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem.name == newItem.name
        }
    }
}

internal fun filterCategories(constraint: CharSequence?, items: List<Category>): List<Category> {
    return if (constraint.isNullOrBlank()) {
        items
    } else {
        val query = constraint.toString().lowercase(Locale.ROOT).trim()
        items.filter { category -> category.displayName.lowercase(Locale.ROOT).contains(query) }
    }
}