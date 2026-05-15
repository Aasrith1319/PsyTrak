package com.psytrak.app.ui.analytics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.psytrak.app.databinding.FragmentAnalyticsBinding
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.viewmodel.AnalyticsViewModel
import androidx.navigation.fragment.findNavController

class AnalyticsFragment : Fragment() {

    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: AnalyticsViewModel
    private lateinit var historyAdapter: ScoreHistoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(this)[AnalyticsViewModel::class.java]

        setupChart()
        setupRecyclerView()
        observeData()

        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = ScoreHistoryAdapter()
        binding.rvHistory.apply {
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
            adapter = historyAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupChart() {
        binding.lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(false)
            setDrawGridBackground(false)
            axisRight.isEnabled = false
            legend.isEnabled = true
            legend.textColor = Color.parseColor("#757575")
            animateX(800)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = Color.parseColor("#8B949E") // colorSecondaryText
            }

            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = 100f
                setDrawGridLines(true)
                gridColor = Color.parseColor("#21262D") // colorDivider
                textColor = Color.parseColor("#8B949E") // colorSecondaryText
            }
        }
    }

    private fun observeData() {
        viewModel.weeklyScores.observe(viewLifecycleOwner) { scores ->
            if (scores.isNotEmpty()) {
                updateChart(scores)
                updateDailyComparison(scores)
            }
        }

        viewModel.historyScores.observe(viewLifecycleOwner) { scores ->
            historyAdapter.submitList(scores)
        }

        viewModel.summary.observe(viewLifecycleOwner) { summary ->
            summary?.let {
                binding.tvWeeklyAvg.text = "%.0f".format(it.weeklyAvgScore)
                binding.tvTotalScreenTime.text = DateUtils.formatMinutes(it.totalScreenTimeToday)
                binding.tvSocialMediaTime.text = DateUtils.formatMinutes(it.socialMediaToday)
                binding.tvLateNightTime.text = DateUtils.formatMinutes(it.lateNightMinutes)
                binding.tvSleepTime.text = DateUtils.formatMinutes(it.estimatedSleep)
                binding.tvOtherAppsTime.text = DateUtils.formatMinutes(it.otherAppsToday)
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.burnoutPrediction.observe(viewLifecycleOwner) { prediction ->
            binding.tvBurnoutPrediction.text = prediction
        }
    }

    private fun updateDailyComparison(scores: List<WellnessScore>) {
        val sorted = scores.sortedByDescending { it.dateKey }
        val today = sorted.getOrNull(0)
        val yesterday = sorted.getOrNull(1)

        val todayScore = today?.score ?: 0
        val yesterdayScore = yesterday?.score ?: 0

        binding.tvTodayScoreCompare.text = todayScore.toString()
        binding.tvYesterdayScore.text = yesterdayScore.toString()

        val delta = todayScore - yesterdayScore
        when {
            delta > 0 -> {
                binding.tvScoreDelta.text = "↑ +$delta"
                binding.tvScoreDelta.setTextColor(Color.parseColor("#4CAF50"))
            }
            delta < 0 -> {
                binding.tvScoreDelta.text = "↓ $delta"
                binding.tvScoreDelta.setTextColor(Color.parseColor("#F44336"))
            }
            else -> {
                binding.tvScoreDelta.text = "→ 0"
                binding.tvScoreDelta.setTextColor(Color.parseColor("#FF9800"))
            }
        }
    }

    private fun updateChart(scores: List<WellnessScore>) {
        val sorted = scores.sortedBy { it.dateKey }
        val entries = sorted.mapIndexed { index, score ->
            Entry(index.toFloat(), score.score.toFloat())
        }
        val labels = sorted.map { DateUtils.displayDate(it.dateKey) }

        val dataSet = LineDataSet(entries, "Wellness Score").apply {
            color = Color.parseColor("#7C4DFF") // colorPrimary
            setCircleColor(Color.parseColor("#7C4DFF"))
            lineWidth = 2.5f
            circleRadius = 4f
            setDrawFilled(true)
            fillColor = Color.parseColor("#1A7C4DFF") // cardTintPurple
            fillAlpha = 100
            valueTextSize = 10f
            valueTextColor = Color.parseColor("#F0F6FC") // colorOnBackground
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        binding.lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.lineChart.data = LineData(dataSet)
        binding.lineChart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
