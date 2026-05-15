package com.psytrak.app.ui.habit

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.psytrak.app.R
import com.psytrak.app.databinding.FragmentHabitBinding
import com.psytrak.app.data.local.AppDatabase
import com.psytrak.app.data.remote.AiService
import com.psytrak.app.model.Habit
import com.psytrak.app.model.HabitLog
import com.psytrak.app.ui.dashboard.adapters.HabitAdapter
import com.psytrak.app.ui.dashboard.adapters.HabitItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HabitFragment : Fragment(R.layout.fragment_habit) {

    private var _binding: FragmentHabitBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var habitAdapter: HabitAdapter
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHabitBinding.bind(view)

        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        setupRecyclerView()
        
        // Clean up any existing duplicates before loading
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            CoroutineScope(Dispatchers.IO).launch {
                AppDatabase.getInstance(requireContext()).habitDao().deleteDuplicates(userId)
            }
        }
        
        loadHabits()

        binding.btnAiSuggest.setOnClickListener {
            suggestHabitsWithAi()
        }

        binding.fabAddHabit.setOnClickListener {
            showAddHabitDialog()
        }
    }

    private fun setupRecyclerView() {
        habitAdapter = HabitAdapter { item ->
            toggleHabit(item)
        }
        binding.rvHabits.apply {
            layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 3)
            adapter = habitAdapter
        }
    }

    private fun loadHabits() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val dateKey = sdf.format(Date())
        val dao = AppDatabase.getInstance(requireContext()).habitDao()

        val habitsLive = dao.getAllHabits(userId)
        val logsLive = dao.getHabitLogsForDate(userId, dateKey)

        habitsLive.observe(viewLifecycleOwner) { habits ->
            val logs = logsLive.value ?: emptyList()
            updateHabitList(habits, logs)
        }

        logsLive.observe(viewLifecycleOwner) { logs ->
            val habits = habitsLive.value ?: emptyList()
            updateHabitList(habits, logs)
        }
    }

    private fun updateHabitList(habits: List<Habit>, logs: List<HabitLog>) {
        val items = habits.map { habit ->
            val log = logs.find { it.habitId == habit.id }
            HabitItem(habit, log?.completed == true)
        }
        habitAdapter.submitList(items)
    }

    private fun toggleHabit(item: HabitItem) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val dateKey = sdf.format(Date())
        
        CoroutineScope(Dispatchers.IO).launch {
            val dao = AppDatabase.getInstance(requireContext()).habitDao()
            val existingLog = dao.getHabitLog(userId, dateKey, item.habit.id)
            
            if (existingLog != null) {
                dao.insertHabitLog(existingLog.copy(completed = !existingLog.completed))
            } else {
                dao.insertHabitLog(HabitLog(
                    userId = userId,
                    habitId = item.habit.id,
                    dateKey = dateKey,
                    completed = true
                ))
            }
        }
    }

    private fun suggestHabitsWithAi() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        binding.btnAiSuggest.isEnabled = false
        binding.btnAiSuggest.text = "Thinking..."

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val suggestions = AiService.generateHabits()
                val dao = AppDatabase.getInstance(requireContext()).habitDao()
                
                var addedCount = 0
                for ((name, emoji) in suggestions) {
                    val count = dao.countByName(userId, name)
                    if (count == 0) {
                        dao.insertHabit(Habit(
                            userId = userId,
                            name = name,
                            icon = emoji,
                            createdAt = System.currentTimeMillis()
                        ))
                        addedCount++
                    }
                }
                
                withContext(Dispatchers.Main) {
                    binding.btnAiSuggest.isEnabled = true
                    binding.btnAiSuggest.text = "Suggest"
                    if (addedCount > 0) {
                        Toast.makeText(requireContext(), "AI created $addedCount new habits!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "AI suggested habits you already have.", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.btnAiSuggest.isEnabled = true
                    binding.btnAiSuggest.text = "Suggest"
                    Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showAddHabitDialog() {
        val input = EditText(requireContext())
        input.hint = "E.g., 💧 Drink Water"
        
        AlertDialog.Builder(requireContext())
            .setTitle("New Habit")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val text = input.text.toString()
                if (text.isNotBlank()) {
                    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return@setPositiveButton
                    val emoji = if (text.length > 2 && !Character.isLetterOrDigit(text[0])) text.take(2).trim() else "✨"
                    val name = if (emoji == "✨") text else text.drop(2).trim()
                    
                    CoroutineScope(Dispatchers.IO).launch {
                        val dao = AppDatabase.getInstance(requireContext()).habitDao()
                        val count = dao.countByName(userId, name)
                        if (count > 0) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(requireContext(), "\"$name\" already exists", Toast.LENGTH_SHORT).show()
                            }
                            return@launch
                        }
                        dao.insertHabit(
                            Habit(userId = userId, name = name, icon = emoji, createdAt = System.currentTimeMillis())
                        )
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
