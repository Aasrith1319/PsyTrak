package com.psytrak.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.psytrak.app.data.repository.MainRepository
import com.psytrak.app.model.AppSession
import com.psytrak.app.model.AppUsageStat
import com.psytrak.app.model.Recommendation
import com.psytrak.app.model.RecommendationCategory
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.utils.UsageStatsHelper
import com.psytrak.app.model.UserProfile
import com.psytrak.app.utils.WellnessEngine
import com.psytrak.app.data.remote.AiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.map

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private var refreshJob: Job? = null
    private val repo = MainRepository(application)
    val userId get() = repo.currentUserId ?: ""

    // Lazily initialized to ensure userId is resolved
    val todayScore: LiveData<WellnessScore?> by lazy { repo.getLatestWellnessScore(userId) }
    val weeklyScores: LiveData<List<WellnessScore>> by lazy { repo.getWeeklyScores(userId) }
    val topApps: LiveData<List<AppUsageStat>> by lazy { repo.getTopAppsLive(DateUtils.today()) }
    
    private val _userProfile = MutableLiveData<UserProfile?>()
    val userProfile: LiveData<UserProfile?> = _userProfile

    private val _recommendations = MutableLiveData<List<Recommendation>>()
    val recommendations: LiveData<List<Recommendation>> = _recommendations

    private val _dailySummary = MutableLiveData<com.psytrak.app.model.DailyUsageSummary>()
    val dailySummary: LiveData<com.psytrak.app.model.DailyUsageSummary> = _dailySummary

    val sessions: LiveData<List<AppSession>> by lazy {
        _dailySummary.map { summary -> summary?.sessions?.take(50) ?: emptyList() }
    }

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _streak = MutableLiveData(0)
    val streak: LiveData<Int> = _streak

    private val _aiBriefing = MutableLiveData<String>()
    val aiBriefing: LiveData<String> = _aiBriefing

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    init {
        loadUserProfile()
        refreshData()
        loadStreak()
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            repo.getProfile(userId).onSuccess {
                _userProfile.value = it
            }.onFailure {
                _userProfile.value = null
            }
        }
    }

    fun refreshData() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                val currentUserId = userId
                if (currentUserId.isEmpty()) return@launch
                val dateKey = DateUtils.today()

                // Fetch TODAY'S data on IO thread
                val score = withContext(Dispatchers.IO) {
                    repo.computeAndSaveScore(currentUserId, dateKey)
                }
                val summary = withContext(Dispatchers.IO) {
                    UsageStatsHelper.getDailyUsageSummary(getApplication(), dateKey)
                }
                _dailySummary.postValue(summary)

                // Use the user's custom goal for goal-aware recommendations
                val goalMinutes = _userProfile.value?.dailyScreenTimeGoalMinutes ?: 120
                generateRecommendations(score, summary, goalMinutes)

                // Fetch AI Briefing
                val briefing = AiService.generateDailyBriefing(
                    score = score.score,
                    screenTimeMins = summary.totalScreenTimeMinutes,
                    lateNightMins = summary.lateNightActivityMinutes
                )
                _aiBriefing.postValue(briefing)

                // Backfill history in background (Don't block the spinner)
                launch(Dispatchers.IO) {
                    repo.refreshHistoricalScores(currentUserId)
                }
            } catch (e: CancellationException) {
                throw e          // must rethrow — don't swallow cancellation
            } catch (e: Exception) {
                _error.postValue(e.message)
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun loadStreak() {
        viewModelScope.launch {
            _streak.value = withContext(Dispatchers.IO) {
                repo.getMoodStreak(userId)
            }
        }
    }

    private fun generateRecommendations(
        score: WellnessScore,
        summary: com.psytrak.app.model.DailyUsageSummary,
        screenTimeGoalMinutes: Int = 120
    ) {
        val textRecs = WellnessEngine.generateRecommendations(score, summary, screenTimeGoalMinutes)
        val recs = textRecs.mapIndexed { index, text ->
            Recommendation(
                id = "rec_$index",
                title = text.substringAfter(" ").substringBefore("."),
                description = text,
                priority = index,
                category = when {
                    text.contains("sleep", true) || text.contains("11 PM", true) -> RecommendationCategory.SLEEP
                    text.contains("social", true) -> RecommendationCategory.SOCIAL_MEDIA
                    text.contains("stressed", true) || text.contains("breathing", true) -> RecommendationCategory.MOOD
                    text.contains("screen", true) || text.contains("phone", true) -> RecommendationCategory.SCREEN_TIME
                    else -> RecommendationCategory.GENERAL
                }
            )
        }
        _recommendations.value = recs
    }

    fun hasUsagePermission() = repo.hasUsagePermission()
}

