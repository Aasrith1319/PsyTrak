package com.psytrak.app.ui.dashboard.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.R
import com.psytrak.app.databinding.ItemHabitBinding
import com.psytrak.app.model.Habit

data class HabitItem(val habit: Habit, val isCompleted: Boolean)

class HabitAdapter(private val onHabitToggle: (HabitItem) -> Unit) :
    ListAdapter<HabitItem, HabitAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemHabitBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: HabitItem) {
            binding.tvHabitIcon.text = item.habit.icon
            binding.tvHabitName.text = item.habit.name

            if (item.isCompleted) {
                binding.ivCheck.setImageResource(R.drawable.ic_check_circle)
                binding.root.alpha = 0.6f
            } else {
                binding.ivCheck.setImageResource(R.drawable.ic_check_circle_outline)
                binding.root.alpha = 1.0f
            }

            binding.root.setOnClickListener {
                onHabitToggle(item)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHabitBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<HabitItem>() {
            override fun areItemsTheSame(oldItem: HabitItem, newItem: HabitItem) =
                oldItem.habit.id == newItem.habit.id
            override fun areContentsTheSame(oldItem: HabitItem, newItem: HabitItem) =
                oldItem == newItem
        }
    }
}
