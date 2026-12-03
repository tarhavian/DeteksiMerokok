package com.example.smokingdetect.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.*
import com.example.smokingdetect.R

@Composable
fun HistoryScreen(onBack: () -> Unit, vm: AppViewModel = viewModel()) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val events by vm.events.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri) { Toast.makeText(ctx, R.string.csv_done, Toast.LENGTH_SHORT).show() }
    }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader(stringResource(R.string.history_title), onBack) {
            Surface(
                onClick = { export.launch("riwayat_merokok.csv") }, shape = RoundedCornerShape(12.dp),
                color = cs.surface, border = BorderStroke(1.dp, cs.outline)
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.IosShare, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.export_csv), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.history_count, events.size), fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (events.isNotEmpty()) {
                TextButton(onClick = { confirm = true }) {
                    Icon(Icons.Filled.DeleteSweep, null, tint = cs.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.delete_all), color = cs.error, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyColumn(
            Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (events.isEmpty()) {
                item {
                    Text(stringResource(R.string.history_empty), color = cs.onSurfaceVariant, modifier = Modifier.padding(24.dp))
                }
            }
            items(events, key = { it.id }) { e ->
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val thumb = remember(e.thumbnailPath) { e.thumbnailPath?.let { BitmapFactory.decodeFile(it) } }
                        Box(
                            Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumb != null) Image(thumb.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else Surface(Modifier.fillMaxSize(), shape = RoundedCornerShape(10.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outline)) {}
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Pill(
                                stringResource(R.string.label_smoking) + " · " + pct(e.smokingProb),
                                cs.errorContainer, cs.onErrorContainer, Icons.Filled.SmokingRooms
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(fmtDate(e.timestampMillis), fontFamily = Mono, fontSize = 12.sp)
                            Text(stringResource(R.string.history_model, e.modelName), fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                stringResource(if (e.source == Source.KAMERA) R.string.source_camera else R.string.source_gallery),
                                fontFamily = Mono, fontSize = 12.sp, color = cs.primary
                            )
                            IconButton(onClick = { vm.delete(e) }) {
                                Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
        AppCard(Modifier.fillMaxWidth().padding(16.dp), color = cs.surfaceVariant) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.history_privacy), fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.confirm_delete_all_title)) },
            text = { Text(stringResource(R.string.confirm_delete_all_body)) },
            confirmButton = {
                TextButton(onClick = { vm.clearAll(); confirm = false }) {
                    Text(stringResource(R.string.delete_all), color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
