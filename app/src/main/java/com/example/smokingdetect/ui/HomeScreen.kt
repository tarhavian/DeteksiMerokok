package com.example.smokingdetect.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.R
import com.example.smokingdetect.fmt2
import com.example.smokingdetect.loadModelInfo

@Composable
fun HomeScreen(
    onCamera: () -> Unit, onGallery: () -> Unit, onHistory: () -> Unit, onInfo: () -> Unit, onSettings: () -> Unit,
    vm: AppViewModel = viewModel(),
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val s by vm.settings.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val info = remember(s.modelId) { loadModelInfo(ctx, s.modelId) }
    val demo = remember(s.modelId) { vm.isDemo(s.modelId) }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(cs.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SmokeFree, null, tint = cs.onPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text(stringResource(R.string.home_subtitle), color = cs.onSurfaceVariant, fontSize = 14.sp)
            }
            IconBox(Icons.Filled.Settings, stringResource(R.string.settings), onSettings)
        }
        Spacer(Modifier.height(20.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(stringResource(R.string.offline), cs.tertiaryContainer, cs.tertiary, Icons.Filled.CheckCircle, mono = true)
                Spacer(Modifier.width(10.dp))
                Text(info.displayName, fontFamily = Mono, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.threshold_short, fmt2(s.threshold)), fontFamily = Mono, fontSize = 13.sp, color = cs.primary)
            }
            if (demo) {
                Spacer(Modifier.height(8.dp))
                Pill(stringResource(R.string.demo_mode), cs.surfaceVariant, cs.primary, Icons.Filled.Science)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.menu_title), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.menu_hint), color = cs.onSurfaceVariant, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MenuCard(stringResource(R.string.menu_camera), stringResource(R.string.menu_camera_desc), Icons.Filled.CameraAlt, true, null, onCamera, Modifier.weight(1f))
            MenuCard(stringResource(R.string.menu_gallery), stringResource(R.string.menu_gallery_desc), Icons.Filled.PhotoLibrary, false, null, onGallery, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MenuCard(stringResource(R.string.menu_history), stringResource(R.string.menu_history_desc), Icons.Filled.History, false, events.size, onHistory, Modifier.weight(1f))
            MenuCard(stringResource(R.string.menu_info), stringResource(R.string.menu_info_desc), Icons.Filled.BarChart, false, null, onInfo, Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        AppCard(Modifier.fillMaxWidth(), color = cs.surfaceVariant) {
            Row {
                Icon(Icons.Filled.Info, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(stringResource(R.string.note_title), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(stringResource(R.string.note_body), fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MenuCard(
    title: String, desc: String, icon: ImageVector, filled: Boolean, badge: Int?,
    onClick: () -> Unit, modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val fg = if (filled) cs.onPrimary else cs.onSurface
    AppCard(modifier.height(176.dp), color = if (filled) cs.primary else cs.surface, onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (filled) Color.White.copy(alpha = 0.18f) else cs.surfaceVariant),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = if (filled) cs.onPrimary else cs.primary) }
            if (badge != null) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(cs.surfaceVariant), contentAlignment = Alignment.Center) {
                    Text(badge.toString(), fontFamily = Mono, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(title, fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = fg)
        Spacer(Modifier.height(4.dp))
        Text(desc, fontSize = 13.sp, color = fg.copy(alpha = 0.85f))
    }
}
