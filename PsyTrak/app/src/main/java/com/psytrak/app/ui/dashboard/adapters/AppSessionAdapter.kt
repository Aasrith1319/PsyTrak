package com.psytrak.app.ui.dashboard.adapters

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemAppSessionBinding
import com.psytrak.app.model.AppCategory
import com.psytrak.app.model.AppSession
import java.text.SimpleDateFormat
import java.util.*

class AppSessionAdapter :
    ListAdapter<AppSession, AppSessionAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemAppSessionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

        fun bind(session: AppSession) {
            // 1. Time range
            binding.tvSessionTime.text =
                "${timeFmt.format(Date(session.sessionStart))} – ${timeFmt.format(Date(session.sessionEnd))}"

            // 2. App name
            binding.tvAppName.text =
                session.appName.ifEmpty { session.packageName.substringAfterLast(".") }

            // 3. Duration
            binding.tvDuration.text = formatDuration(session.durationMinutes)

            // 4. Category label
            binding.tvCategory.text = session.category.name.replace("_", " ")

            // 5. Category dot color
            val dotColor = categoryColor(session.category)
            val bg = binding.categoryDot.background
            if (bg is GradientDrawable) {
                bg.setColor(dotColor)
            } else {
                val dot = GradientDrawable()
                dot.shape = GradientDrawable.OVAL
                dot.setColor(dotColor)
                binding.categoryDot.background = dot
            }
        }

        private fun formatDuration(minutes: Long): String {
            val h = minutes / 60
            val m = minutes % 60
            return if (h > 0) "${h}h ${m}m" else "${m}m"
        }

        private fun categoryColor(cat: AppCategory): Int = when (cat) {
            AppCategory.SOCIAL_MEDIA    -> 0xFF7F77DD.toInt()  // purple
            AppCategory.ENTERTAINMENT   -> 0xFFD85A30.toInt()  // coral
            AppCategory.PRODUCTIVITY    -> 0xFF1D9E75.toInt()  // teal
            AppCategory.COMMUNICATION   -> 0xFF378ADD.toInt()  // blue
            AppCategory.HEALTH          -> 0xFF4CAF50.toInt()  // green
            AppCategory.OTHER           -> 0xFF888780.toInt()  // gray
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppSessionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AppSession>() {
            override fun areItemsTheSame(oldItem: AppSession, newItem: AppSession) =
                oldItem.packageName == newItem.packageName &&
                    oldItem.sessionStart == newItem.sessionStart

            override fun areContentsTheSame(oldItem: AppSession, newItem: AppSession) =
                oldItem == newItem
        }
    }
}
