package com.psytrak.app.ui.dashboard.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemRecommendationBinding
import com.psytrak.app.model.Recommendation
import com.psytrak.app.model.RecommendationCategory
import com.psytrak.app.utils.applyClickAnimation

class RecommendationAdapter : ListAdapter<Recommendation, RecommendationAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemRecommendationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(rec: Recommendation) {
            binding.root.applyClickAnimation()
            binding.tvRecommendationText.text = rec.description
            binding.tvCategory.text = rec.category.name.replace("_", " ")

            val bgColor = when (rec.category) {
                RecommendationCategory.SLEEP -> "#1A448AFF" // cardTintBlue
                RecommendationCategory.MOOD -> "#1A7C4DFF" // cardTintPurple
                RecommendationCategory.SOCIAL_MEDIA -> "#1AFFAB40" // cardTintOrange
                RecommendationCategory.SCREEN_TIME -> "#1AFF5252" // cardTintRed
                else -> "#1A00E676" // cardTintGreen
            }
            binding.cardRecommendation.setCardBackgroundColor(
                android.graphics.Color.parseColor(bgColor)
            )
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecommendationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Recommendation>() {
            override fun areItemsTheSame(oldItem: Recommendation, newItem: Recommendation) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Recommendation, newItem: Recommendation) =
                oldItem == newItem
        }
    }
}
