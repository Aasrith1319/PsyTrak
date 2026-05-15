package com.psytrak.app.ui.profile

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemAchievementBinding
import com.psytrak.app.model.Achievement

class AchievementAdapter(private var achievements: List<Achievement> = emptyList()) : 
    RecyclerView.Adapter<AchievementAdapter.ViewHolder>() {

    fun submitList(list: List<Achievement>) {
        achievements = list
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: ItemAchievementBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(achievement: Achievement) {
            binding.tvEmoji.text = achievement.emoji
            binding.tvTitle.text = achievement.title
            binding.tvDescription.text = achievement.description

            if (achievement.isUnlocked) {
                binding.cardAchievement.setCardBackgroundColor(Color.parseColor("#1C2333"))
                binding.tvEmoji.alpha = 1f
                binding.tvTitle.alpha = 1f
                binding.tvDescription.alpha = 1f
                binding.cardAchievement.strokeColor = Color.parseColor("#7C4DFF")
            } else {
                binding.cardAchievement.setCardBackgroundColor(Color.parseColor("#11151D"))
                binding.tvEmoji.alpha = 0.3f
                binding.tvTitle.alpha = 0.4f
                binding.tvDescription.alpha = 0.4f
                binding.cardAchievement.strokeColor = Color.parseColor("#21262D")
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(achievements[position])
    override fun getItemCount() = achievements.size
}
