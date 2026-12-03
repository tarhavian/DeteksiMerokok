package com.example.smokingdetect.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.R
import com.example.smokingdetect.loadModelInfo

@Composable
fun ModelInfoScreen(onBack: () -> Unit, vm: AppViewModel = viewModel()) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val s by vm.settings.collectAsStateWithLifecycle()
    val info = remember(s.modelId) { loadModelInfo(ctx, s.modelId) }

    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())) {
        ScreenHeader(stringResource(R.string.info_title), onBack) {
            Pill("TFLite", cs.surfaceVariant, cs.onSurfaceVariant, Icons.Filled.Memory, mono = true)
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column {
                        Text(stringResource(R.string.active_model), color = cs.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(info.displayName, fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    Pill(info.version, cs.surfaceVariant, cs.onSurfaceVariant, mono = true)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat(stringResource(R.string.stat_accuracy), info.accText, Modifier.weight(1f))
                    Stat(stringResource(R.string.stat_median), "${info.medianLatencyMs} ms", Modifier.weight(1f), cs.tertiary)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat(stringResource(R.string.stat_size), "${info.sizeText} MB", Modifier.weight(1f), mono = true)
                    Stat(stringResource(R.string.stat_input), info.inputDesc, Modifier.weight(1f), mono = true)
                }
                if (info.placeholder) {
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.placeholder_note), fontSize = 12.sp, color = cs.onSurfaceVariant)
                }
            }

            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.compare_title), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(10.dp))
                CompareRow(R.string.col_aspect, R.string.col_baseline, R.string.col_modified, header = true)
                CompareRow(R.string.row_backbone, R.string.row_backbone_base, R.string.row_backbone_mod)
                CompareRow(R.string.row_aug, R.string.row_aug_base, R.string.row_aug_mod)
                CompareRow(R.string.row_opt, R.string.row_opt_base, R.string.row_opt_mod)
                CompareRow(R.string.row_acc, R.string.row_acc_base, R.string.row_acc_mod)
                CompareRow(R.string.row_size, R.string.row_size_base, R.string.row_size_mod, green = true)
            }

            AppCard(Modifier.fillMaxWidth(), color = cs.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.limit_title), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Spacer(Modifier.height(8.dp))
                listOf(R.string.limit_1, R.string.limit_2, R.string.limit_3, R.string.limit_4).forEach {
                    Text(stringResource(it), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
            }

            AppCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.credit_title), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                Credit(R.string.credit_notebook_label, R.string.credit_notebook)
                Credit(R.string.credit_dataset_label, R.string.credit_dataset)
                Credit(R.string.credit_atm_label, R.string.credit_atm)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, color: Color = Color.Unspecified, mono: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant).padding(14.dp)) {
        Text(label, fontSize = 13.sp, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            value, fontWeight = FontWeight.Bold, fontSize = if (mono) 14.sp else 22.sp, color = color,
            fontFamily = if (mono) Mono else Heading
        )
    }
}

@Composable
private fun CompareRow(a: Int, b: Int, c: Int, header: Boolean = false, green: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = cs.outline)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(a), Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                stringResource(b), Modifier.weight(1.1f), fontSize = 12.sp,
                fontFamily = if (header) null else Mono, color = if (header) cs.onSurfaceVariant else cs.onSurface
            )
            Text(
                stringResource(c), Modifier.weight(1.3f), fontSize = 12.sp,
                fontFamily = if (header) null else Mono, fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
                color = if (header) cs.primary else if (green) cs.tertiary else cs.onSurface
            )
        }
    }
}

@Composable
private fun Credit(label: Int, value: Int) {
    Text(
        androidx.compose.ui.text.buildAnnotatedString {
            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
            append(stringResource(label))
            pop()
            append(" ")
            append(stringResource(value))
        },
        fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp)
    )
}
