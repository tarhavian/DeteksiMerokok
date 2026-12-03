package com.example.smokingdetect.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smokingdetect.ModelConfig
import com.example.smokingdetect.R
import com.example.smokingdetect.fmt2
import com.example.smokingdetect.loadModelInfo

@Composable
fun SettingsScreen(onBack: () -> Unit, vm: AppViewModel = viewModel()) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val s by vm.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())) {
        ScreenHeader(stringResource(R.string.settings), onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(R.string.sec_logic)
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.threshold_title), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(fmt2(s.threshold), fontFamily = Mono, fontWeight = FontWeight.Bold, color = cs.primary)
                }
                ThresholdSlider(s.threshold) { v -> vm.update { it.copy(threshold = v) } }
                Text(stringResource(R.string.threshold_desc), fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
            AppCard(Modifier.fillMaxWidth()) {
                Stepper(R.string.k_title, R.string.k_desc, s.k.toString(),
                    { vm.update { it.copy(k = it.k - 1) } }, { vm.update { it.copy(k = it.k + 1) } })
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = cs.outline)
                Stepper(R.string.n_title, R.string.n_desc, s.n.toString(),
                    { vm.update { it.copy(n = it.n - 1) } }, { vm.update { it.copy(n = it.n + 1) } })
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = cs.outline)
                Stepper(R.string.cd_title, R.string.cd_desc, stringResource(R.string.seconds_short, s.cooldown),
                    { vm.update { it.copy(cooldown = it.cooldown - 1) } }, { vm.update { it.copy(cooldown = it.cooldown + 1) } })
            }

            SectionTitle(R.string.sec_alert)
            Toggle(R.string.vib_title, R.string.vib_desc, s.vibrate) { v -> vm.update { it.copy(vibrate = v) } }
            Toggle(R.string.snd_title, R.string.snd_desc, s.sound) { v -> vm.update { it.copy(sound = v) } }
            Toggle(R.string.metrics_title, R.string.metrics_desc, s.showMetrics) { v -> vm.update { it.copy(showMetrics = v) } }
            Toggle(R.string.dark_title, R.string.dark_desc, s.followSystemDark) { v -> vm.update { it.copy(followSystemDark = v) } }

            SectionTitle(R.string.sec_model)
            Text(stringResource(R.string.model_desc), fontSize = 13.sp, color = cs.onSurfaceVariant)
            ModelConfig.MODELS.forEach { id ->
                val info = loadModelInfo(ctx, id)
                val selected = s.modelId == id
                AppCard(
                    Modifier.fillMaxWidth(),
                    color = if (selected) cs.surfaceVariant else cs.surface,
                    borderColor = if (selected) cs.primary else cs.outline,
                    borderWidth = if (selected) 2.dp else 1.dp,
                    onClick = { vm.update { it.copy(modelId = id) } },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                stringResource(R.string.model_with_role, info.displayName, info.role),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                stringResource(R.string.model_line, info.sizeText, info.medianLatencyMs, info.accText),
                                fontFamily = Mono, fontSize = 12.sp, color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(res: Int) {
    Text(
        stringResource(res), fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 18.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun Stepper(title: Int, desc: Int, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(stringResource(desc), fontSize = 12.sp, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        StepButton(true, onMinus)
        Text(value, fontFamily = Mono, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        StepButton(false, onPlus)
    }
}

@Composable
private fun StepButton(minus: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, shape = RoundedCornerShape(10.dp), color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline), modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(if (minus) Icons.Filled.Remove else Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Toggle(title: Int, desc: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(stringResource(desc), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
