package com.psytrak.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.psytrak.app.data.local.AppDatabase
import com.psytrak.app.data.repository.MainRepository
import com.psytrak.app.model.WellnessScore
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.utils.UsageStatsHelper
import com.psytrak.app.data.remote.AiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AnalyticsSummary(
    val weeklyAvgScore: Float,
    val totalScreenTimeToday: Long,
    val socialMediaToday: Long,
    val otherAppsToday: Long,
    val estimatedSleep: Long,
    val lateNightMinutes: Long,
    val weeklyScores: List<WellnessScore>
)

class AnalyticsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MainRepository(application)
    private val db = AppDatabase.getInstance(application)
    val userId get() = repo.currentUserId ?: ""

    val weeklyScores: LiveData<List<WellnessScore>> by lazy { repo.getWeeklyScores(userId) }
    val historyScores: LiveData<List<WellnessScore>> by lazy { repo.getHistoryScores(userId) }

    private val _summary = MutableLiveData<AnalyticsSummary>()
    val summary: LiveData<AnalyticsSummary> = _summary

    private val _burnoutPrediction = MutableLiveData<String>()
    val burnoutPrediction: LiveData<String> = _burnoutPrediction

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    init {
        loadAnalytics()
    }

    fun loadAnalytics() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val dateKey = DateUtils.today()
                val fromDate = DateUtils.daysAgo(7)

                val todaySummary = withContext(Dispatchers.IO) {
                    UsageStatsHelper.getDailyUsageSummary(getApplication(), dateKey)
                }

                val avgScore = withContext(Dispatchers.IO) {
                    db.wellnessScoreDao().getAverageScore(userId, fromDate) ?: 0f
                }

                _summary.value = AnalyticsSummary(
                    weeklyAvgScore = avgScore,
                    totalScreenTimeToday = todaySummary.totalScreenTimeMinutes,
                    socialMediaToday = todaySummary.socialMediaMinutes,
                    otherAppsToday = todaySummary.otherAppsMinutes,
                    estimatedSleep = kotlin.math.max(0L, 480L - todaySummary.lateNightActivityMinutes),
                    lateNightMinutes = todaySummary.lateNightActivityMinutes,
                    weeklyScores = weeklyScores.value ?: emptyList()
                )

                // Fetch AI Burnout Prediction
                val scoresList = weeklyScores.value?.map { it.score } ?: emptyList()
                if (scoresList.isNotEmpty()) {
                    val prediction = AiService.predictBurnout(scoresList)
                    _burnoutPrediction.postValue(prediction)
                }
                
            } catch (e: Exception) {
                _summary.value = AnalyticsSummary(0f, 0L, 0L, 0L, 0L, 0L, emptyList())
            } finally {
                _isLoading.value = false
            }
        }
    }
}
