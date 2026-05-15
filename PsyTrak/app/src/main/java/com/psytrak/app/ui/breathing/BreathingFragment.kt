package com.psytrak.app.ui.breathing

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.psytrak.app.databinding.FragmentBreathingBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BreathingFragment : Fragment() {

    private var _binding: FragmentBreathingBinding? = null
    private val binding get() = _binding!!

    private var breathingJob: Job? = null
    private var isPlaying = false
    private var currentPhase = Phase.READY
    private var animatorSet: AnimatorSet? = null

    enum class Phase(val text: String, val durationMs: Long) {
        READY("Ready?", 2000),
        INHALE("Breathe In...", 4000),
        HOLD_1("Hold", 4000),
        EXHALE("Breathe Out...", 4000),
        HOLD_2("Hold", 4000)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBreathingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStartStop.setOnClickListener {
            if (isPlaying) stopBreathing() else startBreathing()
        }

        binding.btnBack.setOnClickListener {
            requireActivity().onBackPressed()
        }
    }

    private fun startBreathing() {
        isPlaying = true
        binding.btnStartStop.text = "Stop"
        
        breathingJob = lifecycleScope.launch {
            // Box Breathing pattern: Inhale (4s) -> Hold (4s) -> Exhale (4s) -> Hold (4s)
            while (isPlaying) {
                runPhase(Phase.INHALE)
                if (!isPlaying) break
                runPhase(Phase.HOLD_1)
                if (!isPlaying) break
                runPhase(Phase.EXHALE)
                if (!isPlaying) break
                runPhase(Phase.HOLD_2)
            }
        }
    }

    private fun stopBreathing() {
        isPlaying = false
        breathingJob?.cancel()
        animatorSet?.cancel()
        binding.btnStartStop.text = "Start Exercise"
        binding.tvInstruction.text = "Box Breathing (4-4-4-4)"
        
        // Reset circle
        binding.circleView.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(500)
            .start()
    }

    private suspend fun runPhase(phase: Phase) {
        currentPhase = phase
        binding.tvInstruction.text = phase.text

        animatorSet?.cancel()
        animatorSet = AnimatorSet()

        val scaleX = ObjectAnimator.ofFloat(binding.circleView, View.SCALE_X, 
            if (phase == Phase.INHALE) 2f else if (phase == Phase.EXHALE) 1f else binding.circleView.scaleX)
        
        val scaleY = ObjectAnimator.ofFloat(binding.circleView, View.SCALE_Y, 
            if (phase == Phase.INHALE) 2f else if (phase == Phase.EXHALE) 1f else binding.circleView.scaleY)

        val alpha = ObjectAnimator.ofFloat(binding.circleView, View.ALPHA,
            if (phase == Phase.INHALE) 1f else if (phase == Phase.EXHALE) 0.6f else binding.circleView.alpha)

        animatorSet?.apply {
            playTogether(scaleX, scaleY, alpha)
            duration = phase.durationMs
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        delay(phase.durationMs)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopBreathing()
        _binding = null
    }
}
