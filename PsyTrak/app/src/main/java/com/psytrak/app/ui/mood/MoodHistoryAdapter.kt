package com.psytrak.app.ui.mood

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemMoodHistoryBinding
import com.psytrak.app.model.MoodLog
import com.psytrak.app.utils.DateUtils

class MoodHistoryAdapter : ListAdapter<MoodLog, MoodHistoryAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemMoodHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(moodLog: MoodLog) {
            val moodType = moodLog.getMoodType()
            binding.tvMoodEmoji.text = moodType.emoji
            binding.tvMoodLabel.text = moodType.label
            binding.tvMoodDate.text = DateUtils.displayDate(moodLog.dateKey)

            if (moodLog.note.isNotBlank()) {
                binding.tvMoodNote.text = moodLog.note
                binding.tvMoodNote.visibility = View.VISIBLE
            } else {
                binding.tvMoodNote.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMoodHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MoodLog>() {
            override fun areItemsTheSame(oldItem: MoodLog, newItem: MoodLog) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: MoodLog, newItem: MoodLog) =
                oldItem == newItem
        }
    }
}
