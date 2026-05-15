package com.psytrak.app.ui.journal

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.psytrak.app.R
import com.psytrak.app.databinding.FragmentJournalBinding
import com.psytrak.app.data.local.AppDatabase
import com.psytrak.app.data.remote.AiService
import com.psytrak.app.model.JournalEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JournalFragment : Fragment(R.layout.fragment_journal) {

    private var _binding: FragmentJournalBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var journalAdapter: JournalAdapter
    private lateinit var sharedPreferences: SharedPreferences

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentJournalBinding.bind(view)
        
        sharedPreferences = requireActivity().getSharedPreferences("psytrak_prefs", Context.MODE_PRIVATE)

        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        setupRecyclerView()
        loadJournalHistory()
        checkFirstTimeUser()

        binding.btnSaveJournal.setOnClickListener {
            val content = binding.etJournal.text.toString()
            if (content.isNotBlank()) {
                saveJournalEntryWithAI(content)
            } else {
                Toast.makeText(requireContext(), "Entry cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun checkFirstTimeUser() {
        val isFirstTime = sharedPreferences.getBoolean("is_first_journal", true)
        if (isFirstTime) {
            Toast.makeText(requireContext(), "Welcome to Empathic AI Journaling!", Toast.LENGTH_LONG).show()
            sharedPreferences.edit().putBoolean("is_first_journal", false).apply()
        }
    }

    private fun setupRecyclerView() {
        journalAdapter = JournalAdapter()
        binding.rvJournals.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = journalAdapter
        }
    }

    private fun loadJournalHistory() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        AppDatabase.getInstance(requireContext()).journalDao().getAllEntries(userId).observe(viewLifecycleOwner) { entries ->
            journalAdapter.submitList(entries)
        }
    }

    private fun saveJournalEntryWithAI(content: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateKey = sdf.format(Date())
        
        // Show loading state
        binding.btnSaveJournal.isEnabled = false
        binding.btnSaveJournal.text = "AI is thinking..."

        CoroutineScope(Dispatchers.IO).launch {
            // 1. Analyze with Gemini
            val analysis = AiService.analyzeJournalSentiment(content)

            // 2. Save to DB
            val entry = JournalEntry(
                userId = userId,
                dateKey = dateKey,
                timestamp = System.currentTimeMillis(),
                content = content,
                sentiment = analysis.sentiment
            )
            AppDatabase.getInstance(requireContext()).journalDao().insertEntry(entry)
            
            // 3. Update UI & Show AI Reply
            withContext(Dispatchers.Main) {
                binding.etJournal.text.clear()
                binding.btnSaveJournal.isEnabled = true
                binding.btnSaveJournal.text = "Save Entry"
                
                showAiResponseDialog(analysis.reply)
            }
        }
    }
    
    private fun showAiResponseDialog(reply: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("AI Therapist")
            .setMessage(reply)
            .setPositiveButton("Got it", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
