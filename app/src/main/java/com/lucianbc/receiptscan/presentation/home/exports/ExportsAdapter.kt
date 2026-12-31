package com.lucianbc.receiptscan.presentation.home.exports

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lucianbc.receiptscan.databinding.ExportListItemLayoutBinding
import com.lucianbc.receiptscan.domain.export.Export
import com.lucianbc.receiptscan.domain.export.Status
import com.lucianbc.receiptscan.domain.extract.rules.show

class ExportsAdapter(private val activityStarter: (Intent) -> Unit)
    : ListAdapter<Export, ExportsAdapter.Holder>(Diff()) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ExportListItemLayoutBinding
            .inflate(LayoutInflater.from(parent.context), parent, false)
            .let(this::Holder)

    override fun onBindViewHolder(holder: Holder, position: Int) =
        getItem(position).let { holder.item = it }

    class Diff : DiffUtil.ItemCallback<Export>() {
        override fun areItemsTheSame(oldItem: Export, newItem: Export) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Export, newItem: Export) =
            oldItem == newItem
    }

    inner class Holder(private val binding: ExportListItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        var item: Export? = null
            set(value) {
                field = value
                value?.let {
                    binding.beginDateText.text = value.firstDate.show()
                    binding.endDateText.text = value.lastDate.show()
                    binding.statusText.text = value.status.name
                    if (value.status == Status.COMPLETE)
                        setupButtons(value, binding.root)
                    else
                        hideButtons()
                }
            }

        private fun setupButtons(value: Export, view: View) {
            binding.copyToClipboardBtn.visibility = View.VISIBLE
            binding.downloadBtn.visibility = View.VISIBLE
            binding.copyToClipboardBtn.setOnClickListener {
                val clipService = view.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("download url", value.downloadLink)
                clipService.setPrimaryClip(clip)
                Toast
                    .makeText(view.context, "Download link copied to clipboard", Toast.LENGTH_SHORT)
                    .show()
            }
            binding.downloadBtn.setOnClickListener {
                if (com.lucianbc.receiptscan.domain.export.ExportUrlValidator.isValidDownloadUrl(value.downloadLink)) {
                    val intent = Intent(Intent.ACTION_VIEW).setData(Uri.parse(value.downloadLink))
                    activityStarter(intent)
                } else {
                    Toast
                        .makeText(view.context, "Invalid download link", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }

        private fun hideButtons() {
            binding.copyToClipboardBtn.visibility = View.GONE
            binding.downloadBtn.visibility = View.GONE
        }
    }
}