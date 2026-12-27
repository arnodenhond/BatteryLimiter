package com.arnodenhond.batterylimiter

import android.os.Bundle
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arnodenhond.batterylimiter.shared.R as SharedR
import com.arnodenhond.batterylimiter.shared.SettingsActivity
import com.arnodenhond.batterylimiter.shared.Thresholds
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*
import kotlinx.coroutines.flow.drop

class MainActivity : SettingsActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val limits by thresholds.collectAsStateWithLifecycle(null)
            val unavailable by blocked.collectAsStateWithLifecycle()
            val problem by error.collectAsStateWithLifecycle()
            SettingsScreen(limits, unavailable, problem, ::setMinimum, ::setMaximum, ::openNotificationSettings)
        }
    }
}

private val mint = Color(0xFF86F4C4)

@Composable
internal fun SettingsScreen(
    thresholds: Thresholds?,
    blocked: Boolean,
    error: Int?,
    onMinimum: (Int) -> Unit,
    onMaximum: (Int) -> Unit,
    settings: () -> Unit,
) {
    MaterialTheme(colorScheme = ColorScheme(primary = mint, onPrimary = Color(0xFF003829))) {
        AppScaffold(timeText = {}) {
            BoxWithConstraints(
                Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                val width = maxWidth
                val height = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), enabled = blocked || error != null),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (blocked || error != null) {
                        Column(
                            Modifier.width(width * 0.74f).heightIn(min = height).padding(vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                stringResource(if (blocked) R.string.blocked_watch else requireNotNull(error)),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (blocked) {
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = settings, label = {
                                    Text(stringResource(SharedR.string.open_settings),
                                        Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 2)
                                })
                            }
                        }
                    }
                    if (thresholds != null) {
                        Column(
                            Modifier.height(height).fillMaxWidth(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LimitPickers(thresholds, width * 0.41f, height * 0.48f, onMinimum, onMaximum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitPickers(
    limits: Thresholds,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    onMinimum: (Int) -> Unit,
    onMaximum: (Int) -> Unit,
) {
    val initial = remember { limits }
    val minimum = rememberPickerState(50, initial.minimum, shouldRepeatOptions = false)
    val maximum = rememberPickerState(50, initial.maximum - 51, shouldRepeatOptions = false)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(minimum) {
        snapshotFlow { minimum.selectedOptionIndex }.drop(1).collect { onMinimum(it) }
    }
    LaunchedEffect(maximum) {
        snapshotFlow { maximum.selectedOptionIndex }.drop(1).collect { onMaximum(it + 51) }
    }
    Row {
        listOf(R.string.min_short, R.string.max_short).forEachIndexed { index, label ->
            Text(stringResource(label), Modifier.width(width), textAlign = TextAlign.Center,
                color = if (selected == index) mint else Color.White,
                style = MaterialTheme.typography.labelMedium)
        }
    }
    val states = listOf(minimum, maximum)
    val names = listOf(stringResource(SharedR.string.minimum), stringResource(SharedR.string.maximum))
    val description = stringResource(R.string.limit_description)
    PickerGroup(selectedPickerState = states[selected], autoCenter = false) {
        states.forEachIndexed { index, state ->
            val offset = if (index == 0) 0 else 51
            PickerGroupItem(
                pickerState = state,
                selected = selected == index,
                onSelected = { selected = index },
                modifier = Modifier.size(width, height),
                contentDescription = { description.format(names[index], state.selectedOptionIndex + offset) },
                verticalSpacing = 4.dp,
            ) { option, focused ->
                val current by remember(state, option) {
                    derivedStateOf { state.selectedOptionIndex == option }
                }
                Text(
                    stringResource(SharedR.string.percent, option + offset),
                    color = when {
                        !current -> Color(0xFF93A69E)
                        focused -> mint
                        else -> Color.White
                    },
                    fontSize = if (option + offset == 100) 19.sp else 22.sp,
                    maxLines = 1,
                )
            }
        }
    }
}
