package com.psytrak.app.ui.journal

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemJournalBinding
import com.psytrak.app.model.JournalEntry

class JournalAdapter : ListAdapter<JournalEntry, JournalAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemJournalBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: JournalEntry) {
            binding.tvDate.text = entry.dateKey
            binding.tvContent.text = entry.content

            val colorHex = when (entry.sentiment) {
                "POSITIVE" -> "#00E676" // Green
                "NEGATIVE" -> "#FF5252" // Red
                else -> "#FFAB40" // Orange (Neutral)
            }
            binding.ivSentiment.imageTintList = ColorStateList.valueOf(Color.parseColor(colorHex))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemJournalBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<JournalEntry>() {
            override fun areItemsTheSame(oldItem: JournalEntry, newItem: JournalEntry) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: JournalEntry, newItem: JournalEntry) =
                oldItem == newItem
        }
    }
}
