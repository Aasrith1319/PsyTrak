package com.psytrak.app.ui.analytics

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.psytrak.app.databinding.ItemScoreHistoryBinding
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.utils.applyClickAnimation

class ScoreHistoryAdapter : ListAdapter<WellnessScore, ScoreHistoryAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemScoreHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(score: WellnessScore) {
            binding.root.applyClickAnimation()
            binding.tvDate.text = DateUtils.displayDate(score.dateKey)
            binding.tvScore.text = "${score.score}/100"
            
            val riskEnum = score.getRiskLevelEnum()
            binding.tvRisk.text = riskEnum.label
            binding.tvRisk.setTextColor(Color.parseColor(riskEnum.colorRes))
            binding.tvScore.setTextColor(Color.parseColor(riskEnum.colorRes))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScoreHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<WellnessScore>() {
            override fun areItemsTheSame(oldItem: WellnessScore, newItem: WellnessScore) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: WellnessScore, newItem: WellnessScore) =
                oldItem == newItem
        }
    }
}
