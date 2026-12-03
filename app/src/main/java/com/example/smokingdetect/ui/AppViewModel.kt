package com.example.smokingdetect.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smokingdetect.AppSettings
import com.example.smokingdetect.DetectionEvent
import com.example.smokingdetect.fmt2
import com.example.smokingdetect.graph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Dipakai Beranda, Riwayat, Info Model, Pengaturan, dan MainActivity. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app.graph

    val settings: StateFlow<AppSettings> =
        g.settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val events: StateFlow<List<DetectionEvent>> =
        g.dao.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun update(t: (AppSettings) -> AppSettings) {
        viewModelScope.launch { g.settings.update(t) }
    }

    fun isDemo(modelId: String) = g.classifiers.isDemo(modelId)

    fun delete(e: DetectionEvent) {
        viewModelScope.launch(Dispatchers.IO) {
            g.thumbs.delete(e.thumbnailPath)
            g.dao.delete(e)
        }
    }

    fun clearAll() {
        viewModelScope.launch(Dispatchers.IO) {
            g.dao.clear()
            g.thumbs.clearAll()
        }
    }

    fun exportCsv(uri: Uri, onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = g.dao.snapshot()
            val f = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w ->
                    w.write("id,waktu,sumber,keyakinan,model\n")
                    list.forEach { e ->
                        val conf = String.format(Locale.US, "%.1f", e.smokingProb * 100)
                        w.write("${e.id},${f.format(Date(e.timestampMillis))},${e.source},$conf,\"${e.modelName}\"\n")
                    }
                }
            }
            withContext(Dispatchers.Main) { onDone() }
        }
    }
}
