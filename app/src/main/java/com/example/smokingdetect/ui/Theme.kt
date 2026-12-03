package com.example.smokingdetect.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.SmokingRooms
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smokingdetect.R
import kotlin.math.roundToInt

// Font: pakai font sistem terdekat. Untuk Space Grotesk / Lato / Space Mono, taruh file di res/font
// lalu ganti tiga baris di bawah dengan FontFamily(Font(R.font.xxx)).
val Heading: FontFamily = FontFamily.SansSerif
val Mono: FontFamily = FontFamily.Monospace

private val Light = lightColorScheme(
    primary = Color(0xFF9A4000), onPrimary = Color.White,
    background = Color(0xFFFFF6F3), onBackground = Color(0xFF2A1A14),
    surface = Color.White, onSurface = Color(0xFF2A1A14),
    surfaceVariant = Color(0xFFFDEBE4), onSurfaceVariant = Color(0xFF5A4A44),
    outline = Color(0xFFE6CFC5),
    error = Color(0xFFC81E1E), errorContainer = Color(0xFFFDE0E0), onErrorContainer = Color(0xFF8E1212),
    tertiary = Color(0xFF14803C), tertiaryContainer = Color(0xFFD9F7E3),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF9A5C), onPrimary = Color(0xFF3A1700),
    background = Color(0xFF1B1210), onBackground = Color(0xFFF5E6E0),
    surface = Color(0xFF261A16), onSurface = Color(0xFFF5E6E0),
    surfaceVariant = Color(0xFF3A2620), onSurfaceVariant = Color(0xFFCDB8B0),
    outline = Color(0xFF5A4038),
    error = Color(0xFFFF6B6B), errorContainer = Color(0xFF4A1E1E), onErrorContainer = Color(0xFFFFC9C9),
    tertiary = Color(0xFF6FDB96), tertiaryContainer = Color(0xFF17361F),
)

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    borderWidth: androidx.compose.ui.unit.Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val border = BorderStroke(borderWidth, borderColor)
    val inner: @Composable () -> Unit = { Column(Modifier.padding(16.dp), content = content) }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, border = border, content = inner)
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border, content = inner)
    }
}

@Composable
fun IconBox(icon: ImageVector, desc: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.size(44.dp)
    ) { Box(contentAlignment = Alignment.Center) { Icon(icon, desc) } }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBox(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), onBack)
        Spacer(Modifier.width(12.dp))
        Text(title, fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun Pill(text: String, bg: Color, fg: Color, icon: ImageVector? = null, mono: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = if (mono) Mono else null)
    }
}

@Composable
fun ResultPill(smoking: Boolean) {
    val cs = MaterialTheme.colorScheme
    if (smoking) Pill(stringResource(R.string.label_smoking), cs.errorContainer, cs.onErrorContainer, Icons.Filled.SmokingRooms)
    else Pill(stringResource(R.string.label_not_smoking), cs.tertiaryContainer, cs.tertiary, Icons.Filled.SmokeFree)
}

@Composable
fun BigPercent(confidence: Float, smoking: Boolean) {
    val cs = MaterialTheme.colorScheme
    Text(
        "${(confidence * 100).roundToInt()}%", fontFamily = Heading, fontWeight = FontWeight.Bold,
        fontSize = 32.sp, color = if (smoking) cs.error else cs.tertiary
    )
}

@Composable
fun ConfidenceBar(fraction: Float, smoking: Boolean, marker: Float? = null) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(cs.surfaceVariant)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(if (smoking) cs.error else cs.tertiary))
        if (marker != null) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(marker.coerceIn(0f, 1f)), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.fillMaxHeight().width(2.dp).background(cs.onSurface))
            }
        }
    }
}

@Composable
fun ThresholdSlider(value: Float, onCommit: (Float) -> Unit) {
    var v by androidx.compose.runtime.remember(value) { androidx.compose.runtime.mutableFloatStateOf(value) }
    Slider(
        value = v, onValueChange = { v = it }, valueRange = 0.5f..0.95f, steps = 8,
        onValueChangeFinished = { onCommit(v) }
    )
}
