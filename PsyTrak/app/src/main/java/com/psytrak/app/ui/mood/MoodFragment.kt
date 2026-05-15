package com.psytrak.app.ui.mood

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.psytrak.app.databinding.FragmentMoodBinding
import com.psytrak.app.model.MoodType
import com.psytrak.app.utils.applyClickAnimation
import com.psytrak.app.viewmodel.MoodViewModel

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MoodViewModel
    private lateinit var historyAdapter: MoodHistoryAdapter
    private var selectedMood: MoodType = MoodType.NEUTRAL

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(this)[MoodViewModel::class.java]

        setupMoodButtons()
        setupHistoryRecyclerView()
        observeData()

        binding.btnSaveMood.setOnClickListener {
            val note = binding.etNote.text.toString()
            viewModel.saveMood(selectedMood, note)
        }
    }

    private fun setupHistoryRecyclerView() {
        historyAdapter = MoodHistoryAdapter()
        binding.rvMoodHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupMoodButtons() {
        val moodButtons = mapOf(
            binding.btnHappy to MoodType.HAPPY,
            binding.btnNeutral to MoodType.NEUTRAL,
            binding.btnSad to MoodType.SAD,
            binding.btnStressed to MoodType.STRESSED,
            binding.btnAnxious to MoodType.ANXIOUS
        )

        moodButtons.forEach { (btn, mood) ->
            btn.applyClickAnimation()
            btn.setOnClickListener {
                selectedMood = mood
                updateMoodSelection(moodButtons.keys.toList(), btn)
                binding.tvSelectedMood.text = "${mood.emoji} ${mood.label}"
            }
        }
    }

    private fun updateMoodSelection(buttons: List<View>, selected: View) {
        buttons.forEach { it.isSelected = false }
        selected.isSelected = true
    }

    private fun observeData() {
        viewModel.todayMood.observe(viewLifecycleOwner) { moodLog ->
            moodLog?.let {
                val mood = it.getMoodType()
                binding.tvTodayMoodStatus.text = "Today: ${mood.emoji} ${mood.label}"
                binding.tvTodayMoodStatus.visibility = View.VISIBLE
                binding.btnSaveMood.isEnabled = false
                binding.btnSaveMood.text = "Mood logged ✓"
            }
        }

        // Observe mood history
        viewModel.moodLogs.observe(viewLifecycleOwner) { logs ->
            historyAdapter.submitList(logs.take(30))
        }

        viewModel.saveState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is MoodViewModel.SaveState.Loading -> {
                    binding.btnSaveMood.isEnabled = false
                    binding.progressBar.visibility = View.VISIBLE
                }
                is MoodViewModel.SaveState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSaveMood.isEnabled = false
                    binding.btnSaveMood.text = "Mood logged ✓"
                    Toast.makeText(requireContext(), "Mood saved! ✅", Toast.LENGTH_SHORT).show()
                    binding.etNote.text?.clear()
                }
                is MoodViewModel.SaveState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSaveMood.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
