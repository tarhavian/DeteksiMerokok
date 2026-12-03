package com.example.smokingdetect.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.*
import com.example.smokingdetect.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class GalleryUi(
    val loading: Boolean = false,
    val bitmap: Bitmap? = null,
    val fileName: String = "",
    val smokingProb: Float = 0f,
    val ms: Long = 0,
    val saved: Boolean = false,
    val error: Boolean = false,
)

class GalleryViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app.graph
    val settings: StateFlow<AppSettings> =
        g.settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val ui = MutableStateFlow(GalleryUi())

    fun load(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            ui.value = GalleryUi(loading = true)
            val ctx = getApplication<Application>()
            val bmp = decodeUri(ctx, uri)
            if (bmp == null) {
                ui.value = GalleryUi(error = true)
                return@launch
            }
            val pred = g.classifiers.get(settings.value.modelId).classify(bmp, still = true)
            ui.value = GalleryUi(bitmap = bmp, fileName = displayName(ctx, uri), smokingProb = pred.smokingProb, ms = pred.inferenceMs)
        }
    }

    fun save() {
        val cur = ui.value
        val bmp = cur.bitmap ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val name = loadModelInfo(getApplication(), settings.value.modelId).displayName
            val path = g.thumbs.save(bmp)
            g.dao.insert(
                DetectionEvent(
                    timestampMillis = System.currentTimeMillis(), source = Source.GALERI,
                    smokingProb = cur.smokingProb, modelName = name, thumbnailPath = path
                )
            )
            ui.update { it.copy(saved = true) }
        }
    }
}

@Composable
fun GalleryScreen(onBack: () -> Unit, vm: GalleryViewModel = viewModel()) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ui by vm.ui.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.load(uri)
    }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    var autoLaunched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autoLaunched) {
            autoLaunched = true
            pick()
        }
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())) {
        ScreenHeader(stringResource(R.string.gallery_title), onBack) {
            Pill("JPG/PNG", cs.surfaceVariant, cs.primary, Icons.Filled.Image, mono = true)
        }
        val bmp = ui.bitmap
        if (bmp == null) {
            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (ui.loading) CircularProgressIndicator()
                else {
                    Text(stringResource(if (ui.error) R.string.gallery_error else R.string.gallery_empty), color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { pick() }) { Text(stringResource(R.string.pick_image)) }
                }
            }
        } else {
            val d = displayOf(ui.smokingProb, s.threshold)
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Image(
                    bmp.asImageBitmap(), null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant)
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ui.fileName, fontFamily = Mono, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
                    Text("${ui.ms} ms", fontFamily = Mono, fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column {
                        Text(stringResource(R.string.classification_result), fontSize = 13.sp, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        ResultPill(d.smoking)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.confidence), fontSize = 13.sp, color = cs.onSurfaceVariant)
                        BigPercent(d.confidence, d.smoking)
                    }
                }
                Spacer(Modifier.height(10.dp))
                ConfidenceBar(d.confidence, d.smoking)
                Spacer(Modifier.height(6.dp))
                val name = remember(s.modelId) { loadModelInfo(ctx, s.modelId).displayName }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.active_threshold, fmt2(s.threshold)), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    Text(name, fontFamily = Mono, fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = cs.outline)
                Text(stringResource(R.string.gallery_disclaimer), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                if (d.smoking) {
                    Button(
                        onClick = {
                            vm.save()
                            Toast.makeText(ctx, R.string.saved, Toast.LENGTH_SHORT).show()
                        },
                        enabled = !ui.saved, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (ui.saved) R.string.saved else R.string.save_history), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(onClick = { pick() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.AddPhotoAlternate, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.pick_another), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
