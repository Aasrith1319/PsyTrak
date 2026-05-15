package com.psytrak.app.ui.dashboard

import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.psytrak.app.databinding.FragmentDashboardBinding
import com.psytrak.app.model.RiskLevel
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.ui.dashboard.adapters.AppUsageAdapter
import com.psytrak.app.ui.dashboard.adapters.AppSessionAdapter
import com.psytrak.app.ui.dashboard.adapters.RecommendationAdapter
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.utils.applyClickAnimation
import com.psytrak.app.utils.fadeInUp
import com.psytrak.app.viewmodel.DashboardViewModel
import androidx.core.graphics.ColorUtils
import android.graphics.Color
import androidx.navigation.fragment.findNavController
import kotlin.math.max

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: DashboardViewModel
    private lateinit var appUsageAdapter: AppUsageAdapter
    private lateinit var sessionAdapter: AppSessionAdapter
    private lateinit var recommendationAdapter: RecommendationAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(this)[DashboardViewModel::class.java]

        setupRecyclerViews()
        observeData()
        animateCardsEntry()

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshData()
        }

        binding.cardBreathing.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.breathingFragment)
        }
        
        binding.cardJournal.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.journalFragment)
        }
        
        binding.cardResources.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.resourcesFragment)
        }

        // Daily Score / Wellness Score card → Analytics
        binding.cardWellnessScore.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.analyticsFragment)
        }

        // Daily Goal card → Analytics
        binding.cardDailyGoal.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.analyticsFragment)
        }

        // Score Breakdown card → Analytics
        binding.cardBreakdown.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.analyticsFragment)
        }

        binding.tvDate.text = DateUtils.fullDisplayDate(DateUtils.today())
        
        viewModel.userProfile.observe(viewLifecycleOwner) { profile: com.psytrak.app.model.UserProfile? ->
            binding.tvWelcome.text = "${getGreeting()}, ${profile?.name ?: "User"}"
        }
        
        viewModel.streak.observe(viewLifecycleOwner) { streak: Int ->
            binding.tvStreak.text = "🔥 $streak day streak"
        }
        
        binding.cardHabitTracker.setOnClickListener {
            findNavController().navigate(com.psytrak.app.R.id.habitFragment)
        }
    }

    private fun getGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour in 5..11 -> "Good Morning"
            hour in 12..16 -> "Good Afternoon"
            hour in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }

    private fun setupRecyclerViews() {
        appUsageAdapter = AppUsageAdapter()
        binding.rvTopApps.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = appUsageAdapter
            isNestedScrollingEnabled = false
        }

        recommendationAdapter = RecommendationAdapter()
        binding.rvRecommendations.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recommendationAdapter
            isNestedScrollingEnabled = false
        }

        sessionAdapter = AppSessionAdapter()
        binding.rvSessionTimeline.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
            isNestedScrollingEnabled = false
            addItemDecoration(
                androidx.recyclerview.widget.DividerItemDecoration(
                    requireContext(),
                    androidx.recyclerview.widget.DividerItemDecoration.VERTICAL
                )
            )
        }
    }

    private fun observeData() {
        viewModel.aiBriefing.observe(viewLifecycleOwner) { briefing ->
            binding.tvAiBriefing.text = briefing
        }

        viewModel.todayScore.observe(viewLifecycleOwner) { score ->
            score?.let { 
                updateScoreUI(it)
                updateScreenTimeStatus()
            }
        }

        viewModel.topApps.observe(viewLifecycleOwner) { apps ->
            appUsageAdapter.submitList(apps)
            binding.tvEmptyTopApps.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
            binding.rvTopApps.visibility = if (apps.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.dailySummary.observe(viewLifecycleOwner) { summary ->
            if (summary != null) {
                val totalAddictiveMins = summary.socialMediaMinutes + summary.entertainmentMinutes
                val hours = totalAddictiveMins / 60
                val mins = totalAddictiveMins % 60
                val timeStr = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
                
                val penalty = viewModel.todayScore.value?.addictionScore ?: 0
                binding.tvSocialMediaTime.text = "Social & Entertainment: $timeStr (Penalty: -$penalty pts)"

                // Other Apps
                binding.tvOtherAppsTime.text = "Other Apps: ${DateUtils.formatMinutes(summary.otherAppsMinutes)}"

                // Estimated Sleep (Simplified: 8h - late night activity)
                val sleepGoal = 8 * 60L 
                val estSleep = max(0L, sleepGoal - summary.lateNightActivityMinutes)
                binding.tvSleepTime.text = "Estimated Sleep: ${DateUtils.formatMinutes(estSleep)} (based on activity)"
                
                updateScreenTimeStatus()
            }
        }

        viewModel.recommendations.observe(viewLifecycleOwner) { recs ->
            recommendationAdapter.submitList(recs)
        }

        viewModel.sessions.observe(viewLifecycleOwner) { sessions ->
            sessionAdapter.submitList(sessions)
            binding.tvEmptyTimeline.visibility =
                if (sessions.isEmpty()) View.VISIBLE else View.GONE
            binding.rvSessionTimeline.visibility =
                if (sessions.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
            if (!loading) {
                binding.swipeRefresh.post { binding.swipeRefresh.isRefreshing = false }
            }
        }
    }

    private fun updateScoreUI(score: WellnessScore) {
        animateScoreCounter(score.score)
        
        val riskEnum = score.getRiskLevelEnum()
        val color = Color.parseColor(riskEnum.colorRes)
        
        binding.tvRiskLevel.text = riskEnum.label
        binding.tvRiskLevel.setTextColor(color)
        binding.progressWellness.setIndicatorColor(color)
        binding.progressWellness.progress = score.score

        // Removed updateDynamicTheme(score) to maintain dark background
        
        // Score Breakdown
        updateBreakdown(score)
    }

    private fun updateScreenTimeStatus() {
        val score = viewModel.todayScore.value ?: return
        val totalMins = viewModel.dailySummary.value?.totalScreenTimeMinutes ?: 0L
        val durationStr = DateUtils.formatMinutes(totalMins)

        val screenPenaltyText = when {
            score.screenTimePenalty == 0 -> "$durationStr (✅ Within goal)"
            score.screenTimePenalty < 15 -> "$durationStr (⚠️ Slightly over)"
            else -> "$durationStr (🔴 Way over limit)"
        }
        binding.tvScreenTimeStatus.text = screenPenaltyText
    }

    private fun updateBreakdown(score: WellnessScore) {
        binding.tvPenaltyScreen.text = "-${score.screenTimePenalty}/30"
        binding.progressScreen.setProgressCompat(score.screenTimePenalty, true)

        binding.tvPenaltyNight.text = "-${score.lateNightPenalty}/20"
        binding.progressNight.setProgressCompat(score.lateNightPenalty, true)

        binding.tvPenaltyAddiction.text = "-${score.addictionScore}/20"
        binding.progressAddiction.setProgressCompat(score.addictionScore, true)

        binding.tvPenaltyMood.text = "-${score.moodWeight}/20"
        binding.progressMood.setProgressCompat(score.moodWeight, true)

        binding.tvPenaltyAnomaly.text = "-${score.anomalyPenalty}/10"
        binding.progressAnomaly.setProgressCompat(score.anomalyPenalty, true)
    }

    private fun updateDynamicTheme(score: WellnessScore) {
        // Theme is now permanently dark, no background tinting needed
    }

    private fun animateScoreCounter(targetScore: Int) {
        val animator = ValueAnimator.ofInt(0, targetScore)
        animator.duration = 1200
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            val value = animation.animatedValue as Int
            _binding?.tvWellnessScore?.text = value.toString()
        }
        animator.start()
    }

    private fun animateCardsEntry() {
        binding.cardWellnessScore.fadeInUp(100)
        binding.cardBreakdown.fadeInUp(220)
        binding.cardDailyGoal.fadeInUp(160)
        
        binding.cardWellnessScore.applyClickAnimation()
        binding.cardBreakdown.applyClickAnimation()
        binding.cardDailyGoal.applyClickAnimation()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
