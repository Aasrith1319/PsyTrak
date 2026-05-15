package com.psytrak.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.psytrak.app.data.local.AppDatabase
import com.psytrak.app.data.remote.FirebaseRepository
import com.psytrak.app.databinding.FragmentProfileBinding
import com.psytrak.app.model.UserProfile
import com.psytrak.app.model.AchievementRepository
import com.psytrak.app.ui.auth.AuthActivity
import com.psytrak.app.utils.DateUtils
import com.psytrak.app.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var authViewModel: AuthViewModel
    private val firebaseRepo = FirebaseRepository()
    private var loadedCreatedAt: Long = System.currentTimeMillis()
    private lateinit var achievementAdapter: AchievementAdapter
    private var isExporting = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        authViewModel = ViewModelProvider(requireActivity())[AuthViewModel::class.java]

        setupAchievements()
        loadProfile()

        binding.sliderScreenTimeGoal.addOnChangeListener { _, value, _ ->
            binding.tvScreenGoalLabel.text = DateUtils.formatMinutes(value.toLong())
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfile()
        }

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            val msg = if (isChecked) "Notifications enabled" else "Notifications disabled"
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
        }

        binding.btnExportData.setOnClickListener {
            exportDataAsCsv()
        }

        binding.btnLogout.setOnClickListener {
            authViewModel.logout()
        }

        authViewModel.authState.observe(viewLifecycleOwner) { state ->
            if (state is AuthViewModel.AuthState.LoggedOut) {
                startActivity(Intent(requireActivity(), AuthActivity::class.java))
                requireActivity().finish()
            }
        }
    }

    private fun setupAchievements() {
        achievementAdapter = AchievementAdapter()
        binding.rvAchievements.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = achievementAdapter
        }

        // Mock loading achievements (in reality, depends on user streak/scores)
        val mockAchievements = AchievementRepository.getAchievements(streak = 3, avgScore = 85)
        achievementAdapter.submitList(mockAchievements)
        val unlocked = mockAchievements.count { it.isUnlocked }
        binding.tvAchievementCount.text = "$unlocked/${mockAchievements.size} unlocked"
    }

    private fun loadProfile() {
        val uid = firebaseRepo.currentUserId ?: return
        lifecycleScope.launch {
            firebaseRepo.getUserProfile(uid).onSuccess { profile ->
                profile?.let { p ->
                    loadedCreatedAt = p.createdAt
                    binding.etName.setText(p.name)
                    binding.tvUserEmail.text = p.email
                    binding.switchNotifications.isChecked = p.notificationsEnabled
                    binding.switchCloudSync.isChecked = p.cloudSyncEnabled
                    binding.sliderScreenTimeGoal.value = p.dailyScreenTimeGoalMinutes.toFloat()
                        .coerceIn(30f, 360f)
                    binding.tvScreenGoalLabel.text = DateUtils.formatMinutes(
                        p.dailyScreenTimeGoalMinutes.toLong()
                    )

                    // Set avatar initial
                    if (p.name.isNotBlank()) {
                        binding.tvAvatarInitial.text = p.name.first().uppercaseChar().toString()
                        binding.tvAvatarInitial.textSize = 32f
                    }

                    // Member since
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    binding.tvMemberSince.text = "Member since ${dateFormat.format(Date(p.createdAt))}"
                }
            }.onFailure {
                Toast.makeText(requireContext(), "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveProfile() {
        val uid = firebaseRepo.currentUserId ?: return
        val name = binding.etName.text.toString().trim()
        if (name.isEmpty()) {
            binding.etName.error = "Name required"
            return
        }

        binding.btnSaveProfile.isEnabled = false
        lifecycleScope.launch {
            val profile = UserProfile(
                uid = uid,
                name = name,
                email = binding.tvUserEmail.text.toString(),
                dailyScreenTimeGoalMinutes = binding.sliderScreenTimeGoal.value.toInt(),
                notificationsEnabled = binding.switchNotifications.isChecked,
                cloudSyncEnabled = binding.switchCloudSync.isChecked,
                createdAt = loadedCreatedAt
            )
            firebaseRepo.saveUserProfile(profile).onSuccess {
                Toast.makeText(requireContext(), "Profile saved! ✅", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(requireContext(), "Failed to save: ${it.message}", Toast.LENGTH_LONG).show()
            }
            binding.btnSaveProfile.isEnabled = true
        }
    }

    private fun exportDataAsCsv() {
        if (isExporting) return        // drop duplicate calls
        isExporting = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val db = AppDatabase.getInstance(requireContext())
                val uid = firebaseRepo.currentUserId ?: ""

                // Fetch data on IO thread
                val moodLogs = withContext(Dispatchers.IO) {
                    db.moodLogDao().getLast30Days(uid)
                }
                val fromDate = DateUtils.daysAgo(30)
                val avgScore = withContext(Dispatchers.IO) {
                    db.wellnessScoreDao().getAverageScore(uid, fromDate) ?: 0f
                }

                // Build CSV
                val sb = StringBuilder()
                sb.appendLine("PsyTrak Data Export - ${DateUtils.fullDisplayDate(DateUtils.today())}")
                sb.appendLine()
                sb.appendLine("Average Wellness Score (30 days),${String.format("%.1f", avgScore)}")
                sb.appendLine()
                sb.appendLine("Date,Mood,Note,Timestamp")
                moodLogs.forEach { log ->
                    val mood = log.getMoodType()
                    val note = log.note.replace(",", ";").replace("\n", " ")
                    sb.appendLine("${log.dateKey},${mood.label},\"$note\",${log.timestamp}")
                }

                // Write to file
                val exportDir = File(requireContext().cacheDir, "exports")
                exportDir.mkdirs()
                val file = File(exportDir, "psytrak_export_${DateUtils.today()}.csv")
                withContext(Dispatchers.IO) {
                    FileWriter(file).use { it.write(sb.toString()) }
                }

                // Share
                val uri = FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "PsyTrak Data Export")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Export PsyTrak Data"))

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isExporting = false
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
