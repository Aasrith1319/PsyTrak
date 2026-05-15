package com.psytrak.app.ui.dashboard.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemAppUsageBinding
import com.psytrak.app.model.AppUsageStat
import com.psytrak.app.utils.DateUtils
import java.util.concurrent.TimeUnit

class AppUsageAdapter : ListAdapter<AppUsageStat, AppUsageAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemAppUsageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private fun formatTime(timestamp: Long): String {
            val sdf = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            return sdf.format(java.util.Date(timestamp))
        }

        fun bind(stat: AppUsageStat) {
            binding.tvAppName.text = stat.appName.ifEmpty { stat.packageName.substringAfterLast(".") }
            binding.tvUsageTime.text = DateUtils.formatMinutes(stat.totalTimeMinutes)
            binding.tvCategory.text = stat.category.name.replace("_", " ")

            val timeRangeText = if (stat.firstUsed > 0L && stat.lastUsed > 0L) {
                val spanMs = stat.lastUsed - stat.firstUsed
                val totalMs = stat.totalTimeMinutes * 60 * 1000L

                if (spanMs <= totalMs * 2) {
                    // span ≈ actual usage → single session, safe to show as range
                    "${formatTime(stat.firstUsed)} – ${formatTime(stat.lastUsed)}"
                } else {
                    // span >> actual usage → multiple sessions spread through the day
                    val spanHours = TimeUnit.MILLISECONDS.toHours(spanMs)
                    val spanMins  = TimeUnit.MILLISECONDS.toMinutes(spanMs) % 60
                    val spanLabel = if (spanHours > 0) "${spanHours}h ${spanMins}m" else "${spanMins}m"
                    "Spread across $spanLabel  (first: ${formatTime(stat.firstUsed)})"
                }
            } else {
                "Time window unknown"
            }
            binding.tvLaunchCount.text = timeRangeText
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppUsageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AppUsageStat>() {
            override fun areItemsTheSame(oldItem: AppUsageStat, newItem: AppUsageStat) =
                oldItem.packageName == newItem.packageName
            override fun areContentsTheSame(oldItem: AppUsageStat, newItem: AppUsageStat) =
                oldItem == newItem
        }
    }
}
