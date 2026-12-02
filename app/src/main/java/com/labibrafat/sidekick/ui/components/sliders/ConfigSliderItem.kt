// Copyright (c) 2026 sameerasw.com - MIT License

package com.labibrafat.sidekick.ui.components.sliders

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.labibrafat.sidekick.R
import com.labibrafat.sidekick.ui.core.containers.RoundedCardContainer
import com.labibrafat.sidekick.utils.HapticUtil
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConfigSliderItem(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    increment: Float = 0.1f,
    valueFormatter: (Float) -> String = { "%.0f".format(it) },
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    iconRes: Int = 0,
    description: String? = null,
    icon: Int? = null,
    subtitle: String? = null,
    showValue: Boolean = true,
    allowDecimals: Boolean = increment < 1f,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    val finalIconRes = icon ?: iconRes
    val finalDescription = subtitle ?: description

    var showValueEntry by remember { mutableStateOf(false) }

    val decimals = allowDecimals

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceBright,
                    shape = RoundedCornerShape(MaterialTheme.shapes.extraSmall.bottomEnd),
                ).combinedClickable(
                    onClick = {},
                    onLongClick =
                        if (enabled) {
                            {
                                HapticUtil.performVirtualKeyHaptic(view)
                                showValueEntry = true
                            }
                        } else {
                            null
                        },
                ).padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (finalIconRes != 0) {
                    Icon(
                        painter = painterResource(id = finalIconRes),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .padding(end = 12.dp)
                                .size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val formattedValue = if (showValue) valueFormatter(value) else ""
                    val titleText = if (formattedValue.isNotBlank()) "$title: $formattedValue" else title
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color =
                            if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.38f,
                                )
                            },
                    )
                    if (finalDescription != null) {
                        Text(
                            text = finalDescription,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
                trailingContent?.invoke()
            }

            if (showValueEntry) {
                DropdownMenu(
                    expanded = showValueEntry,
                    onDismissRequest = { showValueEntry = false },
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                ) {
                    RoundedCardContainer(cornerRadius = 16.dp, spacing = 2.dp) {
                        SliderValueEntry(
                            value = value,
                            valueRange = valueRange,
                            decimals = decimals,
                            onSubmit = { entered ->
                                showValueEntry = false
                                HapticUtil.performVirtualKeyHaptic(view)
                                onValueChange(entered.coerceIn(valueRange))
                                onValueChangeFinished?.invoke()
                            },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val scale = if (decimals) 2 else 0
            val canDecrease = enabled && value > valueRange.start + 1e-4f
            val canIncrease = enabled && value < valueRange.endInclusive - 1e-4f

            IconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    val newValue =
                        BigDecimal
                            .valueOf(value.toDouble())
                            .subtract(BigDecimal.valueOf(increment.toDouble()))
                            .setScale(scale, RoundingMode.HALF_UP)
                            .toFloat()
                    onValueChange(newValue.coerceIn(valueRange))
                    onValueChangeFinished?.invoke()
                },
                modifier = Modifier.padding(end = 4.dp),
                enabled = canDecrease,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_remove_24),
                    contentDescription = stringResource(R.string.slider_decrease),
                    tint = if (canDecrease) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }

            Slider(
                value = value,
                onValueChange = { raw ->
                    val rounded =
                        BigDecimal
                            .valueOf(raw.toDouble())
                            .setScale(scale, RoundingMode.HALF_UP)
                            .toFloat()
                            .coerceIn(valueRange)
                    if (rounded != value) {
                        HapticUtil.performSliderHaptic(view)
                    }
                    onValueChange(rounded)
                },
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )

            IconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    val newValue =
                        BigDecimal
                            .valueOf(value.toDouble())
                            .add(BigDecimal.valueOf(increment.toDouble()))
                            .setScale(scale, RoundingMode.HALF_UP)
                            .toFloat()
                    onValueChange(newValue.coerceIn(valueRange))
                    onValueChangeFinished?.invoke()
                },
                modifier = Modifier.padding(start = 4.dp),
                enabled = canIncrease,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_add_24),
                    contentDescription = stringResource(R.string.slider_increase),
                    tint = if (canIncrease) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }
        }
    }
}

@Composable
private fun SliderValueEntry(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    decimals: Boolean,
    onSubmit: (Float) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val minLabel = remember(valueRange, decimals) {
        if (decimals) String.format(Locale.getDefault(), "%.1f", valueRange.start) else valueRange.start.roundToInt().toString()
    }
    val maxLabel = remember(valueRange, decimals) {
        if (decimals) String.format(Locale.getDefault(), "%.1f", valueRange.endInclusive) else valueRange.endInclusive.roundToInt().toString()
    }
    var text by remember {
        val start =
            if (decimals) {
                BigDecimal.valueOf(value.toDouble()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            } else {
                value.roundToInt().toString()
            }
        mutableStateOf(TextFieldValue(start, TextRange(0, start.length)))
    }
    var isInvalid by remember { mutableStateOf(false) }

    fun submit() {
        val parsed = text.text.trim().replace(',', '.').toFloatOrNull()
        if (parsed != null && parsed >= valueRange.start - 1e-4f && parsed <= valueRange.endInclusive + 1e-4f) {
            isInvalid = false
            onSubmit(parsed.coerceIn(valueRange))
        } else {
            isInvalid = true
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val allowed = input.text.filter { it.isDigit() || it == '-' || (decimals && (it == '.' || it == ',')) }
                    isInvalid = false
                    text = if (allowed == input.text) {
                        input
                    } else {
                        TextFieldValue(allowed, TextRange(allowed.length))
                    }
                },
                singleLine = true,
                isError = isInvalid,
                label = { Text(stringResource(R.string.slider_value_label)) },
                supportingText = {
                    Text(
                        if (isInvalid) {
                            stringResource(R.string.slider_value_invalid, minLabel, maxLabel)
                        } else {
                            "$minLabel - $maxLabel"
                        },
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .width(170.dp)
                    .focusRequester(focusRequester),
            )
            IconButton(onClick = { submit() }, modifier = Modifier.padding(start = 4.dp)) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_check_24),
                    contentDescription = stringResource(R.string.slider_apply),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
