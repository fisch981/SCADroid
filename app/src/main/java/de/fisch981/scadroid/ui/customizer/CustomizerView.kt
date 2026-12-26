package de.fisch981.scadroid.ui.customizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.math.round
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.fisch981.scadroid.model.CustomizerParam
import de.fisch981.scadroid.ui.i18n.LocalStrings
import de.fisch981.scadroid.ui.motion.ToggleSquashBox
import de.fisch981.scadroid.ui.theme.DarkBackground
import de.fisch981.scadroid.ui.theme.DarkBorder
import de.fisch981.scadroid.ui.theme.DarkSurface
import de.fisch981.scadroid.ui.theme.ScadGold

@Composable
fun CustomizerView(
    parameters: List<CustomizerParam>,
    onParameterChanged: (CustomizerParam) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        if (parameters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.customizerNoParams,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.customizerHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB0B0B0),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                items(parameters, key = { it.name }) { param ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            when (param) {
                                is CustomizerParam.NumberParam -> {
                                    var isDragging by remember(param.name) { mutableStateOf(false) }
                                    var sliderValue by remember(param.name) {
                                        mutableFloatStateOf(param.value.toFloat())
                                    }
                                    var lastHapticValue by remember(param.name) {
                                        mutableFloatStateOf(param.value.toFloat())
                                    }
                                    LaunchedEffect(param.value, isDragging) {
                                        if (!isDragging) {
                                            sliderValue = param.value.toFloat()
                                            lastHapticValue = param.value.toFloat()
                                        }
                                    }
                                    val min = param.min?.toFloat() ?: 0f
                                    val max = param.max?.toFloat() ?: 100f
                                    val stepVal = param.step?.toFloat() ?: 1f

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = param.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (sliderValue % 1f == 0f) "${sliderValue.toInt()}" else String.format(Locale.US, "%.1f", sliderValue),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ScadGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Slider(
                                        value = sliderValue.coerceIn(min, max),
                                        onValueChange = { raw ->
                                            isDragging = true
                                            val snapped = if (stepVal >= 1f && param.value % 1.0 == 0.0) {
                                                round(raw)
                                            } else {
                                                round(raw * 10f) / 10f
                                            }
                                            val clamped = snapped.coerceIn(min, max)
                                            if (clamped != lastHapticValue) {
                                                lastHapticValue = clamped
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            sliderValue = clamped
                                            onParameterChanged(param.copy(value = sliderValue.toDouble()))
                                        },
                                        onValueChangeFinished = {
                                            isDragging = false
                                            onParameterChanged(param.copy(value = sliderValue.toDouble()))
                                        },
                                        valueRange = min..max,
                                        colors = SliderDefaults.colors(
                                            thumbColor = ScadGold,
                                            activeTrackColor = ScadGold,
                                            inactiveTrackColor = Color(0xFF383838)
                                        )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Min: ${min.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF888888)
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = "Max: ${max.toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF888888)
                                        )
                                    }
                                }
                                is CustomizerParam.BooleanParam -> {
                                    var checked by remember(param.value) { mutableStateOf(param.value) }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = param.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ToggleSquashBox(checked = checked) {
                                            Switch(
                                                checked = checked,
                                                onCheckedChange = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    checked = it
                                                    onParameterChanged(param.copy(value = it))
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color(0xFF121212),
                                                    checkedTrackColor = ScadGold,
                                                    uncheckedThumbColor = Color(0xFFAAAAAA),
                                                    uncheckedTrackColor = Color(0xFF383838)
                                                )
                                            )
                                        }
                                    }
                                }
                                is CustomizerParam.StringParam -> {
                                    Text(
                                        text = "${param.label}: ${param.value}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
