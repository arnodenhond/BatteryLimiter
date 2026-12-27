package com.arnodenhond.batterylimiter

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arnodenhond.batterylimiter.shared.R
import com.arnodenhond.batterylimiter.shared.SettingsActivity
import com.arnodenhond.batterylimiter.shared.Thresholds
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt

class MainActivity : SettingsActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val limits by thresholds.collectAsStateWithLifecycle(null)
            val unavailable by blocked.collectAsStateWithLifecycle()
            val problem by error.collectAsStateWithLifecycle()
            SettingsScreen(limits, unavailable, problem, ::setMinimum, ::setMaximum, ::openNotificationSettings)
        }
    }
}

private val palette = darkColorScheme(
    primary = Color(0xFF8AF3C4),
    onPrimary = Color(0xFF003829),
    background = Color(0xFF081512),
    onBackground = Color(0xFFF0FAF4),
    surface = Color(0xFF142923),
    onSurface = Color(0xFFE8F5EF),
    surfaceVariant = Color(0xFF38544B),
    onSurfaceVariant = Color(0xFFBCD4CA),
)

@Composable
internal fun SettingsScreen(
    thresholds: Thresholds?,
    blocked: Boolean,
    error: Int?,
    onMinimum: (Int) -> Unit,
    onMaximum: (Int) -> Unit,
    settings: () -> Unit,
) {
    MaterialTheme(colorScheme = palette) {
        Surface(Modifier.fillMaxSize(), color = palette.background) {
            Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.widthIn(max = 560.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        Modifier.padding(start = 6.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    if (blocked || error != null) {
                        Surface(shape = RoundedCornerShape(24.dp), color = palette.errorContainer) {
                            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                                Text(stringResource(if (blocked) R.string.blocked else requireNotNull(error)))
                                if (blocked) {
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = settings) { Text(stringResource(R.string.open_settings)) }
                                }
                            }
                        }
                    }
                    if (thresholds != null) {
                        LimitSlider(stringResource(R.string.minimum), thresholds.minimum, 0..49, onMinimum)
                        LimitSlider(stringResource(R.string.maximum), thresholds.maximum, 51..100, onMaximum)
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitSlider(label: String, value: Int, range: IntRange, change: (Int) -> Unit) {
    val slider = rememberSliderState(
        value = value.toFloat(),
        steps = range.last - range.first - 1,
        trackRange = range.first.toFloat()..range.last.toFloat(),
    )
    val current = slider.value.roundToInt()
    val percentage = stringResource(R.string.percent, current)
    Surface(shape = RoundedCornerShape(28.dp), color = palette.surface) {
        Column(Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(label, Modifier.align(Alignment.CenterVertically).padding(end = 12.dp),
                    style = MaterialTheme.typography.titleLarge)
                Text(percentage, color = palette.primary, style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Slider(
                state = slider,
                onValueChange = {
                    val next = it.roundToInt().coerceIn(range)
                    if (next != slider.value.roundToInt()) {
                        slider.value = next.toFloat()
                        change(next)
                    }
                },
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    stateDescription = percentage
                },
                colors = SliderDefaults.colors(
                    inactiveTrackColor = palette.surfaceVariant,
                    activeTickColor = palette.onPrimary.copy(alpha = 0.36f),
                    inactiveTickColor = palette.primary.copy(alpha = 0.40f),
                ),
            )
        }
    }
}
