package com.psytrak.app.utils

import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Extension for providing a premium scale-down effect when touching a view.
 */
fun View.applyClickAnimation() {
    this.setOnTouchListener { v, event ->
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                v.animate()
                    .scaleX(0.95f)
                    .scaleY(0.95f)
                    .setDuration(100)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
        }
        false // Don't consume so click listener still works
    }
}

/**
 * Sequenced reveal animation for list items or containers.
 */
fun View.fadeInUp(delay: Long = 0) {
    this.alpha = 0f
    this.translationY = 50f
    this.animate()
        .alpha(1f)
        .translationY(0f)
        .setDuration(400)
        .setStartDelay(delay)
        .setInterpolator(DecelerateInterpolator())
        .start()
}
