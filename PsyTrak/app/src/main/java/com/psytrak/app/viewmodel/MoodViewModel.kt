package com.psytrak.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.psytrak.app.data.repository.MainRepository
import com.psytrak.app.model.MoodLog
import com.psytrak.app.model.MoodType
import com.psytrak.app.utils.DateUtils
import kotlinx.coroutines.launch

class MoodViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MainRepository(application)
    val userId get() = repo.currentUserId ?: ""

    val moodLogs: LiveData<List<MoodLog>> = repo.getMoodLogsLive(userId, DateUtils.daysAgo(30))

    private val _saveState = MutableLiveData<SaveState>()
    val saveState: LiveData<SaveState> = _saveState

    private val _todayMood = MutableLiveData<MoodLog?>()
    val todayMood: LiveData<MoodLog?> = _todayMood

    init {
        loadTodayMood()
    }

    private fun loadTodayMood() {
        viewModelScope.launch {
            _todayMood.value = repo.getMoodForDate(userId, DateUtils.today())
        }
    }

    fun saveMood(moodType: MoodType, note: String) {
        _saveState.value = SaveState.Loading
        viewModelScope.launch {
            try {
                val today = DateUtils.today()
                
                // Fix 3: Delete any existing mood for today first
                com.psytrak.app.data.local.AppDatabase.getInstance(getApplication()).moodLogDao().deleteForDate(userId, today)

                val moodLog = MoodLog(
                    id = 0,
                    userId = userId,
                    mood = moodType.name,
                    note = note,
                    dateKey = today,
                    timestamp = System.currentTimeMillis()
                )
                repo.saveMoodLog(moodLog)
                _todayMood.value = moodLog
                _saveState.value = SaveState.Success
            } catch (e: Exception) {
                _saveState.value = SaveState.Error(e.message ?: "Failed to save mood")
            }
        }
    }

    sealed class SaveState {
        object Loading : SaveState()
        object Success : SaveState()
        data class Error(val message: String) : SaveState()
    }
}
