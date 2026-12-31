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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.CurrencyItemLayoutBinding
import com.lucianbc.receiptscan.databinding.FragmentCurrencyBinding
import java.util.*

class CurrencyFragment(
    private val callback: (Currency) -> Unit
) : Fragment() {

    private var _binding: FragmentCurrencyBinding? = null
    private val binding get() = _binding!!
    private lateinit var currenciesAdapter: CurrencyAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCurrencyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currenciesAdapter = CurrencyAdapter {
            callback.invoke(it)
            fragmentManager?.popBackStack()
        }
        binding.currenciesList.apply {
            adapter = currenciesAdapter
            layoutManager = LinearLayoutManager(activity)
        }
        (binding.currencyToolbar.menu.getItem(0).actionView as SearchView).apply(::initSearch)
        binding.currencyToolbar.apply {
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
        view.setOnQueryTextListener(object: SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currenciesAdapter.filter.filter(newText)
                return false
            }
        })
    }

    companion object {
        const val TAG = "CURRENCIES"
    }
}

private class CurrencyAdapter(private val callback: ((Currency) -> Unit))
    : ListAdapter<Currency, CurrencyAdapter.Holder>(Diff()), Filterable {

    private var allItems = emptyList<Currency>()

    init {
        submitList(Currency.getAvailableCurrencies().toList())
    }

    override fun submitList(list: List<Currency>?) {
        list?.let { allItems = list }
        super.submitList(list)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = CurrencyItemLayoutBinding.inflate(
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

    inner class Holder(private val binding: CurrencyItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var item : Currency? = null
            set(value) {
                field = value
                binding.currencyCode.text = value?.currencyCode
                binding.currencyName.text = value?.displayName
                binding.root.setOnClickListener { value?.let { callback.invoke(value) } }
            }
    }

    class Diff : DiffUtil.ItemCallback<Currency>() {
        override fun areItemsTheSame(oldItem: Currency, newItem: Currency): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: Currency, newItem: Currency): Boolean {
            return oldItem.currencyCode == newItem.currencyCode
        }
    }

    private fun submitWithoutSave(list: List<Currency>?) = super.submitList(list)

    override fun getFilter() = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            return FilterResults().apply { values =
                filterCurrencies(constraint, allItems)
            }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            submitWithoutSave(results?.values as List<Currency>?)
        }
    }
}

private fun filterCurrencies(constraint: CharSequence?, items: List<Currency>): List<Currency> {
    return if (constraint == null || constraint.isEmpty())
        items
    else {
        val const = constraint.toString().toLowerCase().trim()
        items.filter { currency -> currency.currencyCode.toLowerCase().contains(const) }
    }
}