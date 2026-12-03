package com.example.smokingdetect

import kotlin.math.ceil

data class Display(val smoking: Boolean, val confidence: Float)

/** Positif jika smokingProb >= threshold. Keyakinan = p (merokok) atau 1 - p (tidak merokok). */
fun displayOf(smokingProb: Float, threshold: Float): Display =
    if (smokingProb >= threshold) Display(true, smokingProb) else Display(false, 1f - smokingProb)

/** Voting sliding window dengan cooldown. */
class VotingEngine(private val now: () -> Long) {
    data class Result(val positives: Int, val size: Int, val triggered: Boolean, val cooldownLeftSec: Int)

    private val window = ArrayDeque<Boolean>()
    private var cooldownUntil = 0L

    @Synchronized
    fun add(positive: Boolean, n: Int, k: Int, cooldownSec: Int): Result {
        window.addLast(positive)
        while (window.size > n) window.removeFirst()
        val positives = window.count { it }
        val t = now()
        var triggered = false
        if (t >= cooldownUntil && positives >= k) {
            triggered = true
            cooldownUntil = t + cooldownSec * 1000L
        }
        val left = if (t < cooldownUntil) ceil((cooldownUntil - t) / 1000.0).toInt() else 0
        return Result(positives, window.size, triggered, left)
    }

    @Synchronized
    fun reset() {
        window.clear()
        cooldownUntil = 0L
    }
}
