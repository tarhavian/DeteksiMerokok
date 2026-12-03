package com.example.smokingdetect

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppSettings(
    val threshold: Float = 0.70f,
    val k: Int = 4,
    val n: Int = 6,
    val cooldown: Int = 5,
    val vibrate: Boolean = true,
    val sound: Boolean = false,
    val showMetrics: Boolean = true,
    val followSystemDark: Boolean = true,
    val modelId: String = ModelConfig.DEFAULT_MODEL,
) {
    /** Batasan: threshold 0,50..0,95 langkah 0,05; N 2..10; K 1..N; cooldown 1..60. */
    fun normalized(): AppSettings {
        val nn = n.coerceIn(2, 10)
        val thr = (Math.round(threshold.coerceIn(0.5f, 0.95f) * 20) / 20f).coerceIn(0.5f, 0.95f)
        return copy(
            threshold = thr,
            n = nn,
            k = k.coerceIn(1, nn),
            cooldown = cooldown.coerceIn(1, 60),
            modelId = if (modelId in ModelConfig.MODELS) modelId else ModelConfig.DEFAULT_MODEL,
        )
    }
}

private val Context.store by preferencesDataStore("settings")

class SettingsRepo(private val context: Context) {
    private object K {
        val thr = floatPreferencesKey("threshold")
        val k = intPreferencesKey("k")
        val n = intPreferencesKey("n")
        val cd = intPreferencesKey("cooldown")
        val vib = booleanPreferencesKey("vibrate")
        val snd = booleanPreferencesKey("sound")
        val met = booleanPreferencesKey("metrics")
        val dark = booleanPreferencesKey("follow_dark")
        val model = stringPreferencesKey("model")
    }

    private fun read(p: Preferences): AppSettings {
        val d = AppSettings()
        return AppSettings(
            threshold = p[K.thr] ?: d.threshold,
            k = p[K.k] ?: d.k,
            n = p[K.n] ?: d.n,
            cooldown = p[K.cd] ?: d.cooldown,
            vibrate = p[K.vib] ?: d.vibrate,
            sound = p[K.snd] ?: d.sound,
            showMetrics = p[K.met] ?: d.showMetrics,
            followSystemDark = p[K.dark] ?: d.followSystemDark,
            modelId = p[K.model] ?: d.modelId,
        ).normalized()
    }

    val flow: Flow<AppSettings> = context.store.data.map { read(it) }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.store.edit { p ->
            val s = transform(read(p)).normalized()
            p[K.thr] = s.threshold
            p[K.k] = s.k
            p[K.n] = s.n
            p[K.cd] = s.cooldown
            p[K.vib] = s.vibrate
            p[K.snd] = s.sound
            p[K.met] = s.showMetrics
            p[K.dark] = s.followSystemDark
            p[K.model] = s.modelId
        }
    }
}
