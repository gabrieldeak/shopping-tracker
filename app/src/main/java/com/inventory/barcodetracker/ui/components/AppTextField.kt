package com.inventory.barcodetracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalCapitalizationMode = staticCompositionLocalOf { "TITLE_CASE" }

fun keyboardCapitalizationForMode(mode: String): KeyboardCapitalization = when (mode) {
    "TITLE_CASE" -> KeyboardCapitalization.Words
    "FIRST_LETTER" -> KeyboardCapitalization.Sentences
    else -> KeyboardCapitalization.None
}

/**
 * Unified, modern search bar matching the Search & Scan bar look and feel.
 */
@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    trailingContent: @Composable (RowScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (onBackClick != null) 6.dp else 16.dp,
                    end = if (trailingContent != null) 6.dp else 10.dp,
                    top = 6.dp,
                    bottom = 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                Surface(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = com.inventory.barcodetracker.ui.i18n.LocalAppStrings.current.basketsBack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = keyboardCapitalizationForMode(LocalCapitalizationMode.current)
                    ),
                    modifier = textFieldModifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = com.inventory.barcodetracker.ui.i18n.LocalAppStrings.current.clearSearchDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            trailingContent?.invoke(this)
        }
    }
}

/**
 * Unified, compact text field matching the surfaceContainerHigh + 12.dp rounded look and feel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    shape: Shape = RoundedCornerShape(12.dp),
    colors: TextFieldColors? = null,
) {
    val defaultColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        errorContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )
    val resolvedColors = colors ?: defaultColors
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedTextStyle = textStyle.copy(
        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    )
    val capMode = LocalCapitalizationMode.current
    val effectiveKeyboardOptions = if (
        keyboardOptions.capitalization == KeyboardCapitalization.Unspecified &&
        (keyboardOptions.keyboardType == KeyboardType.Unspecified || keyboardOptions.keyboardType == KeyboardType.Text)
    ) {
        keyboardOptions.copy(capitalization = keyboardCapitalizationForMode(capMode))
    } else {
        keyboardOptions
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.heightIn(min = 46.dp),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = resolvedTextStyle,
        cursorBrush = SolidColor(if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
        keyboardOptions = effectiveKeyboardOptions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                visualTransformation = VisualTransformation.None,
                innerTextField = innerTextField,
                placeholder = placeholder?.let {
                    { ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() } }
                },
                label = label?.let {
                    { ProvideTextStyle(MaterialTheme.typography.bodySmall) { it() } }
                },
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                prefix = prefix,
                suffix = suffix,
                supportingText = supportingText,
                singleLine = singleLine,
                enabled = enabled,
                isError = isError,
                interactionSource = interactionSource,
                colors = resolvedColors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = resolvedColors,
                        shape = shape
                    )
                }
            )
        }
    )
}

/**
 * Unified labeled quantity input field (matching AppOutlinedTextField height/border/label)
 * with inline - and + stepper buttons and an editable numeric text box.
 * Works side-by-side with Price / Bundle Price fields in a single Row.
 */
@Composable
fun AppQuantityField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    minValue: Int = 1,
    allowEmpty: Boolean = false,
) {
    val strings = com.inventory.barcodetracker.ui.i18n.LocalAppStrings.current
    val currentInt = value.toIntOrNull()

    AppOutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(4)
            onValueChange(digits)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        leadingIcon = {
            FilledIconButton(
                onClick = {
                    val cur = currentInt ?: minValue
                    val next = maxOf(minValue, cur - 1)
                    onValueChange(next.toString())
                },
                enabled = (currentInt ?: 0) > minValue,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(28.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = strings.decreaseQtyDesc,
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        trailingIcon = {
            FilledIconButton(
                onClick = {
                    val next = if (currentInt == null) minValue else currentInt + 1
                    onValueChange(next.toString())
                },
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(28.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = strings.increaseQtyDesc,
                    modifier = Modifier.size(15.dp)
                )
            }
        },
        modifier = modifier.onFocusChanged { focusState ->
            if (!focusState.isFocused && !allowEmpty) {
                val parsed = value.toIntOrNull()
                if (parsed == null || parsed < minValue) {
                    onValueChange(minValue.toString())
                }
            }
        }
    )
}

/**
 * Unified quantity control with an editable numeric text box (defaulting to 1)
 * flanked by - and + stepper buttons.
 */
@Composable
fun QuantityStepperInput(
    quantity: Int,
    onQuantityChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 1,
    allowZeroDecrement: Boolean = false,
    buttonSize: Dp = 32.dp,
) {
    val strings = com.inventory.barcodetracker.ui.i18n.LocalAppStrings.current
    var textValue by remember { mutableStateOf(quantity.toString()) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(quantity) {
        if (!isFocused && textValue != quantity.toString()) {
            textValue = quantity.toString()
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilledIconButton(
            onClick = {
                val next = if (allowZeroDecrement) quantity - 1 else maxOf(minValue, quantity - 1)
                if (next != quantity) {
                    textValue = maxOf(0, next).toString()
                    onQuantityChange(next)
                }
            },
            enabled = allowZeroDecrement || quantity > minValue,
            modifier = Modifier.size(buttonSize),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = strings.decreaseQtyDesc,
                modifier = Modifier.size(16.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .widthIn(min = 48.dp, max = 64.dp)
                .height(buttonSize)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp)
            ) {
                BasicTextField(
                    value = textValue,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        textValue = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed >= minValue) {
                            onQuantityChange(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            if (!focusState.isFocused) {
                                val parsed = textValue.toIntOrNull()
                                val resolved = if (parsed == null || parsed < minValue) minValue else parsed
                                textValue = resolved.toString()
                                if (resolved != quantity) {
                                    onQuantityChange(resolved)
                                }
                            }
                        }
                )
            }
        }

        FilledIconButton(
            onClick = {
                val next = quantity + 1
                textValue = next.toString()
                onQuantityChange(next)
            },
            modifier = Modifier.size(buttonSize),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = strings.increaseQtyDesc,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
