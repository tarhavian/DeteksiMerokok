package com.example.smokingdetect.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.*
import com.example.smokingdetect.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

data class CameraUi(
    val smokingProb: Float? = null,
    val smoking: Boolean = false,
    val confidence: Float = 0f,
    val ms: Long = 0,
    val fps: Float = 0f,
    val votes: Int = 0,
    val windowN: Int = 0,
    val cooldownLeft: Int = 0,
)

class CameraViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app.graph
    val settings: StateFlow<AppSettings> =
        g.settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val ui = MutableStateFlow(CameraUi())

    private val engine = VotingEngine { SystemClock.elapsedRealtime() }
    private var lastRun = 0L
    private val stamps = ArrayDeque<Long>()

    fun setThreshold(v: Float) {
        viewModelScope.launch { g.settings.update { it.copy(threshold = v) } }
    }

    /** Dipanggil di thread analyzer CameraX. */
    fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastRun < 1000L / ModelConfig.CAMERA_MAX_FPS) return
            lastRun = now

            val s = settings.value
            val bmp = image.toBitmap().rotated(image.imageInfo.rotationDegrees).toModelInput()
            val pred = g.classifiers.get(s.modelId).classify(bmp)

            val d = displayOf(pred.smokingProb, s.threshold)
            val r = engine.add(d.smoking, s.n, s.k, s.cooldown)

            val end = SystemClock.elapsedRealtime()
            stamps.addLast(end)
            while (stamps.size > 8) stamps.removeFirst()
            val fps = if (stamps.size >= 2) (stamps.size - 1) * 1000f / (stamps.last() - stamps.first()) else 0f

            ui.value = CameraUi(pred.smokingProb, d.smoking, d.confidence, pred.inferenceMs, fps, r.positives, s.n, r.cooldownLeftSec)

            if (r.triggered) {
                if (s.vibrate) vibrate()
                if (s.sound) beep()
                val name = loadModelInfo(getApplication(), s.modelId).displayName
                viewModelScope.launch(Dispatchers.IO) {
                    val path = g.thumbs.save(bmp)
                    g.dao.insert(
                        DetectionEvent(
                            timestampMillis = System.currentTimeMillis(), source = Source.KAMERA,
                            smokingProb = pred.smokingProb, modelName = name, thumbnailPath = path
                        )
                    )
                }
            }
        } catch (_: Exception) {
        } finally {
            image.close()
        }
    }

    private fun vibrate() {
        val v = getApplication<Application>().getSystemService(Vibrator::class.java) ?: return
        v.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun beep() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 300)
            Handler(Looper.getMainLooper()).postDelayed({ tg.release() }, 600)
        }
    }
}

@Composable
fun CameraScreen(onStop: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit, vm: CameraViewModel = viewModel()) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    fun hasPerm() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(hasPerm()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    DisposableEffect(owner) {
        val ob = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = hasPerm() }
        owner.lifecycle.addObserver(ob)
        onDispose { owner.lifecycle.removeObserver(ob) }
    }

    if (granted) {
        CameraContent(vm, onStop, onSettings, onHistory)
    } else {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.CameraAlt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.perm_title), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.perm_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text(stringResource(R.string.perm_grant)) }
            OutlinedButton(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                )
            }) { Text(stringResource(R.string.perm_open_settings)) }
            TextButton(onClick = onStop) { Text(stringResource(R.string.back)) }
        }
    }
}

@Composable
private fun CameraContent(vm: CameraViewModel, onStop: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val cs = MaterialTheme.colorScheme
    val s by vm.settings.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val previewView = remember {
        PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(owner) {
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build().also { it.setAnalyzer(executor) { img -> vm.analyze(img) } }
            provider.unbindAll()
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(ctx))
        onDispose {
            runCatching { future.get().unbindAll() }
            executor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView({ previewView }, Modifier.fillMaxSize())

        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OverlayButton(Icons.AutoMirrored.Filled.ArrowBack, onStop)
                Spacer(Modifier.weight(1f))
                if (s.showMetrics) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Speed, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.cam_metrics, ui.ms, String.format(ID_LOCALE, "%.1f", ui.fps)),
                            color = Color.White, fontFamily = Mono, fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                OverlayButton(Icons.Filled.Tune, onSettings)
            }
            if (ui.cooldownLeft > 0) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFB91C1C)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cam_alert_title), color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.cam_alert_detail, ui.votes, ui.windowN, ui.cooldownLeft),
                            color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp
                        )
                    }
                    if (s.vibrate) Icon(Icons.Filled.Vibration, null, tint = Color.White)
                }
            }
        }

        AppCard(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth()) {
            val prob = ui.smokingProb
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(stringResource(R.string.cam_current), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    if (prob == null) Pill(stringResource(R.string.waiting), cs.surfaceVariant, cs.onSurfaceVariant)
                    else ResultPill(ui.smoking)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.confidence), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    if (prob != null) BigPercent(ui.confidence, ui.smoking) else Text("-", fontSize = 32.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            ConfidenceBar(if (prob == null) 0f else ui.confidence, ui.smoking, if (ui.smoking) s.threshold else null)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val name = remember(s.modelId) { loadModelInfo(ctx, s.modelId).displayName }
                Text(stringResource(R.string.cam_model_line, name), fontFamily = Mono, fontSize = 11.sp, color = cs.onSurfaceVariant)
                Text(stringResource(R.string.cam_tflite), fontFamily = Mono, fontSize = 11.sp, color = cs.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = cs.outline)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.threshold_title), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(fmt2(s.threshold), fontFamily = Mono, fontWeight = FontWeight.Bold, color = cs.primary)
            }
            ThresholdSlider(s.threshold) { vm.setThreshold(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onStop, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.Stop, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.stop))
                }
                OutlinedButton(onClick = onHistory, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.History, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.menu_history))
                }
            }
        }
    }
}

@Composable
private fun OverlayButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = 0.5f), modifier = Modifier.size(44.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color.White) }
    }
}
