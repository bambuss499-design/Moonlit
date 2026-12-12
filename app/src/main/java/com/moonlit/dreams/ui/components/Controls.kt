package com.moonlit.dreams.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.moonlit.dreams.ui.theme.MoonlitColors
import com.moonlit.dreams.ui.theme.MoonlitDimens
import com.moonlit.dreams.ui.theme.MoonlitTypography

/**
 * The standard surface used across Moonlit Dreams.
 *
 * It is a [Column]: cards routinely hold several stacked elements (a title, a
 * hint, a text field and a row of buttons). A Box would overlay them on top of
 * each other.
 */
@Composable
fun MoonlitCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(MoonlitDimens.cardRadius.dp)
    Column(
        modifier
            .clip(shape)
            .background(MoonlitColors.Surface)
            .border(BorderStroke(1.dp, MoonlitColors.OutlineSoft), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(MoonlitDimens.fieldRadius.dp)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(
                when {
                    !enabled -> MoonlitColors.SurfaceRaised
                    else -> MoonlitColors.Moonlight
                },
            )
            .clickable(enabled = enabled && !loading) { onClick() }
            .padding(horizontal = 22.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MoonlitColors.Midnight,
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                label,
                style = MoonlitTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MoonlitColors.Midnight else MoonlitColors.SilverFaint,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun GhostButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(MoonlitDimens.fieldRadius.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(
                BorderStroke(1.dp, if (danger) MoonlitColors.Danger.copy(alpha = 0.45f) else MoonlitColors.Outline),
                shape,
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MoonlitTypography.labelLarge,
            color = when {
                !enabled -> MoonlitColors.SilverFaint
                danger -> MoonlitColors.Danger
                else -> MoonlitColors.Silver
            },
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MoonlitTypography.labelMedium,
        color = MoonlitColors.SilverFaint,
    )
}

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MoonlitTypography.labelMedium, color = MoonlitColors.SilverDim)
    Spacer(Modifier.height(6.dp))
}

@Composable
fun MoonlitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minHeight: Int = 52,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    textStyle: TextStyle = MoonlitTypography.bodyLarge,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = keyboardType,
        imeAction = imeAction,
    ),
) {
    val shape = RoundedCornerShape(MoonlitDimens.fieldRadius.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight.dp)
            .clip(shape)
            .background(MoonlitColors.SurfaceSoft)
            .border(BorderStroke(1.dp, MoonlitColors.OutlineSoft), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                style = textStyle,
                color = MoonlitColors.SilverFaint,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = textStyle.copy(color = MoonlitColors.Moonlight),
            cursorBrush = SolidColor(MoonlitColors.PaleCyan),
            singleLine = singleLine,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            keyboardActions = KeyboardActions(
                onAny = { onImeAction?.invoke() },
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun TagChip(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(MoonlitDimens.chipRadius.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) MoonlitColors.Moonlight else MoonlitColors.SurfaceRaised)
            .border(
                BorderStroke(1.dp, if (selected) Color.Transparent else MoonlitColors.OutlineSoft),
                shape,
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MoonlitTypography.labelMedium,
            color = if (selected) MoonlitColors.Midnight else MoonlitColors.SilverDim,
        )
        if (onRemove != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                "×",
                style = MoonlitTypography.labelMedium,
                color = MoonlitColors.SilverDim,
                modifier = Modifier.clickable { onRemove() },
            )
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MoonlitColors.Silver,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MoonlitTypography.headlineMedium, color = MoonlitColors.Moonlight)
                if (subtitle != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(subtitle, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
                }
            }
            trailing?.invoke()
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun MoonlitDialog(
    title: String,
    body: String? = null,
    confirmLabel: String = "OK",
    dismissLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: (@Composable () -> Unit)? = null,
    showConfirm: Boolean = true,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MoonlitColors.Surface,
            shape = RoundedCornerShape(MoonlitDimens.cardRadius.dp),
            border = BorderStroke(1.dp, MoonlitColors.Outline),
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(title, style = MoonlitTypography.headlineSmall, color = MoonlitColors.Moonlight)
                if (body != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(body, style = MoonlitTypography.bodyMedium, color = MoonlitColors.SilverDim)
                }
                if (content != null) {
                    Spacer(Modifier.height(14.dp))
                    content()
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    if (dismissLabel != null) {
                        GhostButton(dismissLabel, onClick = onDismiss)
                        Spacer(Modifier.width(10.dp))
                    }
                    if (showConfirm) {
                        PrimaryButton(confirmLabel, onClick = onConfirm)
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineNotice(text: String = "Offline · your journal is stored on this device only") {
    Text(
        text,
        style = MoonlitTypography.labelSmall,
        color = MoonlitColors.SilverFaint,
    )
}

@Composable
fun ToggleRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MoonlitTypography.titleMedium, color = MoonlitColors.Moonlight)
            if (description != null) {
                Spacer(Modifier.height(3.dp))
                Text(description, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverFaint)
            }
        }
        Spacer(Modifier.width(14.dp))
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MoonlitColors.Moonlight,
                uncheckedColor = MoonlitColors.Outline,
                checkmarkColor = MoonlitColors.Midnight,
            ),
        )
    }
}

@Composable
fun LoadingRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 1.6.dp,
            color = MoonlitColors.PaleCyanDim,
        )
        Spacer(Modifier.width(12.dp))
        Text(text, style = MoonlitTypography.bodySmall, color = MoonlitColors.SilverDim)
    }
}

@Composable
fun EmptyState(title: String, body: String, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CrescentMoon(Modifier.size(96.dp), glow = 0.35f)
        Spacer(Modifier.height(18.dp))
        Text(title, style = MoonlitTypography.headlineSmall, color = MoonlitColors.Silver)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MoonlitTypography.bodyMedium,
            color = MoonlitColors.SilverFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

@Composable
fun KeyValueLine(key: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(key, style = MoonlitTypography.bodyMedium, color = MoonlitColors.SilverDim)
        Text(value, style = MoonlitTypography.bodyMedium, color = MoonlitColors.Moonlight)
    }
}

@Composable
fun MoonlitDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MoonlitColors.OutlineSoft),
    )
}

@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MoonlitColors.Danger,
    )
}
