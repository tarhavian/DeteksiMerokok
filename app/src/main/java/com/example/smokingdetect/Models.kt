package com.example.smokingdetect

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Prediction(val smokingProb: Float, val inferenceMs: Long)

interface SmokingClassifier {
    val modelId: String

    /** [still] true untuk foto galeri (hasil deterministik pada FakeClassifier). */
    fun classify(bitmap: Bitmap, still: Boolean = false): Prediction
    fun close()
}

data class ModelInfo(
    val id: String,
    val displayName: String,
    val role: String,
    val version: String,
    val testAccuracy: Double,
    val fileSizeMb: Double,
    val medianLatencyMs: Int,
    val inputDesc: String,
    val placeholder: Boolean,
) {
    val accText: String get() = String.format(ID_LOCALE, "%.1f", testAccuracy) + "%"
    val sizeText: String get() = String.format(ID_LOCALE, "%.1f", fileSizeMb)
}

fun loadModelInfo(context: Context, id: String): ModelInfo {
    val text = context.assets.open("${ModelConfig.MODEL_DIR}/$id.json").bufferedReader().use { it.readText() }
    val o = JSONObject(text)
    return ModelInfo(
        id = id,
        displayName = o.getString("displayName"),
        role = o.optString("role"),
        version = o.optString("version"),
        testAccuracy = o.getDouble("testAccuracy"),
        fileSizeMb = o.getDouble("fileSizeMb"),
        medianLatencyMs = o.getInt("medianLatencyMs"),
        inputDesc = o.optString("inputDesc"),
        placeholder = o.optBoolean("placeholder", false),
    )
}

val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

fun fmt2(v: Float): String = String.format(ID_LOCALE, "%.2f", v)
fun pct(v: Float): String = "${Math.round(v * 100)}%"
fun fmtDate(ms: Long): String = SimpleDateFormat("dd MMM yyyy, HH:mm", ID_LOCALE).format(Date(ms))

object Source {
    const val KAMERA = "KAMERA"
    const val GALERI = "GALERI"
}
