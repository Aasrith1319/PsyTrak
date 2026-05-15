package com.psytrak.app.data.remote

import com.google.ai.client.generativeai.GenerativeModel
import com.psytrak.app.BuildConfig
import com.google.ai.client.generativeai.type.BlockThreshold
import com.google.ai.client.generativeai.type.HarmCategory
import com.google.ai.client.generativeai.type.SafetySetting
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AiService {

    private val generativeModel by lazy {
        val config = generationConfig {
            temperature      = 0.7f
            topK             = 40
            topP             = 0.95f
            maxOutputTokens  = 1024       // hard cap — prevents runaway output
            responseMimeType = "text/plain"
        }

        val safetySettings = listOf(
            SafetySetting(
                HarmCategory.HARASSMENT,
                BlockThreshold.MEDIUM_AND_ABOVE
            ),
            SafetySetting(
                HarmCategory.HATE_SPEECH,
                BlockThreshold.MEDIUM_AND_ABOVE
            ),
            SafetySetting(
                HarmCategory.SEXUALLY_EXPLICIT,
                BlockThreshold.MEDIUM_AND_ABOVE
            ),
            SafetySetting(
                HarmCategory.DANGEROUS_CONTENT,
                BlockThreshold.ONLY_HIGH
                // ONLY_HIGH for dangerous content so CBT replies
                // for distressed users are not over-blocked
            )
        )

        GenerativeModel(
            modelName       = "gemini-2.5-flash",
            apiKey          = BuildConfig.GEMINI_API_KEY,
            generationConfig = config,
            safetySettings  = safetySettings
        )
    }

    suspend fun analyzeJournalSentiment(content: String): JournalAnalysis {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    You are an empathetic digital therapist. Read the following journal entry and determine its overall sentiment (must be exactly POSITIVE, NEGATIVE, or NEUTRAL).
                    Also provide a sentimentScore integer: 0 = positive, 1 = neutral, 2 = negative, 3 = highly negative (use 3 only for entries expressing severe distress, panic, or crisis).
                    Then, write a short, supportive, and empathetic response (1-2 sentences max) using Cognitive Behavioral Therapy (CBT) principles.
                    
                    Format your response exactly like this:
                    SENTIMENT: [POSITIVE/NEGATIVE/NEUTRAL]
                    SENTIMENT_SCORE: [0/1/2/3]
                    REPLY: [Your empathetic reply]
                    
                    Journal Entry:
                    "$content"
                """.trimIndent()

                val response = generativeModel.generateContent(prompt)
                val responseText = response.text ?: ""
                
                var sentiment = "NEUTRAL"
                var sentimentScore = 1
                var reply = "Thank you for sharing your thoughts. Keep reflecting!"
                
                val lines = responseText.lines()
                for (line in lines) {
                    if (line.startsWith("SENTIMENT_SCORE:")) {
                        sentimentScore = line.substringAfter("SENTIMENT_SCORE:").trim()
                            .toIntOrNull()?.coerceIn(0, 3) ?: 1
                    } else if (line.startsWith("SENTIMENT:")) {
                        sentiment = line.substringAfter("SENTIMENT:").trim()
                    } else if (line.startsWith("REPLY:")) {
                        reply = line.substringAfter("REPLY:").trim()
                    }
                }
                
                // Fallback sanity check
                if (sentiment !in listOf("POSITIVE", "NEGATIVE", "NEUTRAL")) {
                    sentiment = "NEUTRAL"
                }

                // If Gemini didn't return a SENTIMENT_SCORE line, derive from label
                if (!responseText.contains("SENTIMENT_SCORE:")) {
                    sentimentScore = mapSentimentLabelToScore(sentiment)
                }

                JournalAnalysis(sentiment, reply, sentimentScore)
            } catch (e: Exception) {
                JournalAnalysis("NEUTRAL", "I hear you. Taking time to write things down is a great step.", 1)
            }
        }
    }

    /**
     * Maps a sentiment label string to a numeric severity score.
     *
     * @param label One of "POSITIVE", "NEUTRAL", or "NEGATIVE".
     * @return 0 for positive, 1 for neutral, 2 for negative.
     */
    private fun mapSentimentLabelToScore(label: String): Int = when (label) {
        "POSITIVE" -> 0
        "NEUTRAL"  -> 1
        "NEGATIVE" -> 2
        else       -> 1
    }

    suspend fun generateHabits(): List<Pair<String, String>> {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    You are a wellness coach. Suggest exactly 3 simple, trackable daily micro-habits for a user to improve their mental wellbeing.
                    Format the response strictly as:
                    HABIT: [Emoji] [Habit Name]
                    
                    Example:
                    HABIT: 💧 Drink 1L Water
                    HABIT: 🧘 5 Min Meditation
                    HABIT: 📵 No Phone in Bed
                """.trimIndent()

                val response = generativeModel.generateContent(prompt)
                val lines = response.text?.lines() ?: emptyList()
                
                val habits = mutableListOf<Pair<String, String>>()
                for (line in lines) {
                    if (line.startsWith("HABIT:")) {
                        val content = line.substringAfter("HABIT:").trim()
                        val emoji = content.take(2).trim() // Assume first char(s) is emoji
                        val name = content.drop(2).trim()
                        habits.add(Pair(name, emoji))
                    }
                }
                
                if (habits.isEmpty()) throw Exception("No habits parsed")
                habits.take(3)
            } catch (e: Exception) {
                listOf(
                    Pair("Drink Water", "💧"),
                    Pair("5 Min Breathing", "🧘"),
                    Pair("Read a Book", "📚")
                )
            }
        }
    }

    suspend fun generateDailyBriefing(score: Int, screenTimeMins: Long, lateNightMins: Long): String {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    You are an AI wellness coach for the app PsyTrak. Give the user a short, friendly, empathetic daily briefing (max 2 sentences) based on their current stats:
                    - Wellness Score: $score/100
                    - Screen Time: ${screenTimeMins / 60}h ${screenTimeMins % 60}m
                    - Late Night Phone Usage: ${lateNightMins} minutes

                    If score > 80, praise them. If score < 50, offer gentle encouragement. Mention their screen time or sleep if it's problematic.
                    Format: Just the message string, no quotes.
                """.trimIndent()

                val response = generativeModel.generateContent(prompt)
                response.text?.trim() ?: "Keep tracking your data to see your AI insights!"
            } catch (e: Exception) {
                "Keep tracking your data to see your AI insights!"
            }
        }
    }

    suspend fun predictBurnout(weeklyScores: List<Int>): String {
        return withContext(Dispatchers.IO) {
            try {
                if (weeklyScores.size < 3) {
                    return@withContext "Need more days of data to accurately predict burnout trends."
                }
                val prompt = """
                    You are an AI wellness data analyst. Look at the user's wellness scores over the last ${weeklyScores.size} days:
                    ${weeklyScores.joinToString(" -> ")}
                    
                    Identify the trend (improving, declining, stable) and write a 2-sentence burnout prediction.
                    If the trend is declining sharply, warn them about burnout risk. If it's stable or improving, encourage them.
                    Provide ONLY the 2 sentences, with no extra formatting, introduction, or markdown.
                """.trimIndent()

                val response = generativeModel.generateContent(prompt)
                response.text?.trim() ?: "Trend analysis unavailable right now."
            } catch (e: Exception) {
                // Fallback graceful message instead of exposing technical API errors to the UI
                "Unable to analyze trend data at the moment. Keep tracking your scores!"
            }
        }
    }
}

/**
 * Result of an AI-powered journal sentiment analysis.
 *
 * @property sentiment The sentiment label: "POSITIVE", "NEUTRAL", or "NEGATIVE".
 * @property reply An empathetic CBT-based response to the user's journal entry.
 * @property sentimentScore Numeric severity: 0 = positive, 1 = neutral,
 *           2 = negative, 3 = highly negative.
 */
data class JournalAnalysis(
    val sentiment: String,
    val reply: String,
    val sentimentScore: Int = 1
)
