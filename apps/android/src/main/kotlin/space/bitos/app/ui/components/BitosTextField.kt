package space.bitos.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors

/**
 * BitOS text field (legacy Flutter `InputDecorationTheme` parity —
 * app_theme.dart): filled surfaceElevated, 12 dp radius, 1 dp border
 * (accent 2 dp focused), tertiary 14/w400 hint, lg+md content padding.
 * One component so every surface inherits the brand styling; call sites
 * drop their local `colors = OutlinedTextFieldDefaults.colors(...)` soup.
 */
@Composable
fun BitosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    /** Compact: tighter h12/v8 padding (~48 dp) for dense forms. */
    compact: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = if (compact) modifier.height(48.dp) else modifier,
        enabled = enabled,
        readOnly = readOnly,
        label = label,
        supportingText = supportingText,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        textStyle = textStyle,
        placeholder = {
            HintText(placeholder)
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = BitOSColors.surfaceElevated,
            unfocusedContainerColor = BitOSColors.surfaceElevated,
            focusedTextColor = BitOSColors.textPrimary,
            unfocusedTextColor = BitOSColors.textPrimary,
            focusedBorderColor = BitOSColors.primary,
            unfocusedBorderColor = BitOSColors.border,
            disabledBorderColor = BitOSColors.border.copy(alpha = 0.5f),
            disabledContainerColor = BitOSColors.surfaceElevated.copy(alpha = 0.5f),
            cursorColor = BitOSColors.primary,
        ),
    )
}

/** Borderless plain variant for inline composer bars (reply rows). */
@Composable
fun BitosPlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    minLines: Int = 1,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        maxLines = maxLines,
        textStyle = textStyle,
        placeholder = {
            HintText(placeholder)
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = BitOSColors.primary,
            focusedTextColor = BitOSColors.textPrimary,
            unfocusedTextColor = BitOSColors.textPrimary,
        ),
    )
}

/**
 * Selection-aware variant for composer bodies: keeps the real cursor so
 * @-mention detection, toolbar inserts and mention picks all operate at
 * the caret, not at end-of-text.
 */
@Composable
fun BitosPlainTextField(
    value: androidx.compose.ui.text.input.TextFieldValue,
    onValueChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle,
        placeholder = {
            HintText(placeholder)
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            cursorColor = BitOSColors.primary,
            focusedTextColor = BitOSColors.textPrimary,
            unfocusedTextColor = BitOSColors.textPrimary,
        ),
    )
}

/**
 * Dedicated search input (parity with iOS `BitosSearchField`):
 * compact 40 dp height, 12 dp radius, animated accent focus ring & icon tint,
 * inline circular clear badge, and Search IME action without M3 vertical clipping.
 */
@Composable
fun BitosSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search…",
    focusRequester: FocusRequester? = null,
    onSearch: () -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val borderColor by animateColorAsState(
        targetValue = if (focused) BitOSColors.primary else BitOSColors.border,
        animationSpec = tween(durationMillis = 160),
        label = "searchBorder",
    )
    val iconTint by animateColorAsState(
        targetValue = if (focused) BitOSColors.primary else BitOSColors.textTertiary,
        animationSpec = tween(durationMillis = 160),
        label = "searchIcon",
    )
    val fieldModifier = modifier
        .height(40.dp)
        .clip(shape)
        .background(BitOSColors.surfaceElevated, shape)
        .border(if (focused) 1.5.dp else 1.dp, borderColor, shape)
        .padding(horizontal = 12.dp)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = BitOSColors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.W400,
        ),
        cursorBrush = SolidColor(BitOSColors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = fieldModifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { innerTextField ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AppIcons.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        HintText(placeholder)
                    }
                    innerTextField()
                }
                AnimatedVisibility(
                    visible = value.isNotEmpty(),
                    enter = fadeIn(tween(120)) + scaleIn(tween(120), initialScale = 0.85f),
                    exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.85f),
                ) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(BitOSColors.surfaceOverlay, CircleShape)
                            .clickable(onClickLabel = "Clear search") { onValueChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "Clear search",
                            tint = BitOSColors.textSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        },
    )
}

/** Legacy hintStyle parity: tertiary, 14 sp, w400. */
@Composable
private fun HintText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = BitOSColors.textTertiary,
            fontSize = 14.sp,
            fontWeight = FontWeight.W400,
        ),
        maxLines = 1,
    )
}
