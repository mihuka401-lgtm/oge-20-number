package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.formatEquationDisplay
import com.example.ui.ActiveEquationField
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SystemInputCard(
    eq1Text: String,
    eq2Text: String,
    cursor1: Int,
    cursor2: Int,
    activeField: ActiveEquationField,
    isKeypadVisible: Boolean,
    onSelectField: (ActiveEquationField) -> Unit,
    onShowKeypad: (Boolean) -> Unit,
    onSwapEquations: () -> Unit,
    onClearBoth: () -> Unit,
    onDirectTextEdit: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRawTextDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Система уравнений",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { showRawTextDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("raw_text_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Ввести с обычной клавиатуры или вставить",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onSwapEquations,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("swap_equations_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Поменять уравнения местами",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClearBoth,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("clear_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Очистить оба уравнения",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Curly brace + two equation boxes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CurlyBraceGlyph(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.8.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EquationSlot(
                        label = "1",
                        text = eq1Text,
                        cursor = cursor1,
                        placeholder = "Например: 5x² + y² = 61",
                        isActive = isKeypadVisible && activeField == ActiveEquationField.EQ1,
                        onClick = { onSelectField(ActiveEquationField.EQ1) },
                        modifier = Modifier.testTag("eq1_input_box")
                    )
                    EquationSlot(
                        label = "2",
                        text = eq2Text,
                        cursor = cursor2,
                        placeholder = "Например: 15x² + 3y² = 61x",
                        isActive = isKeypadVisible && activeField == ActiveEquationField.EQ2,
                        onClick = { onSelectField(ActiveEquationField.EQ2) },
                        modifier = Modifier.testTag("eq2_input_box")
                    )
                }
            }

            if (!isKeypadVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .clickable { onShowKeypad(true) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("open_keypad_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Открыть математическую клавиатуру",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }

    if (showRawTextDialog) {
        var draft1 by remember(eq1Text) { mutableStateOf(eq1Text) }
        var draft2 by remember(eq2Text) { mutableStateOf(eq2Text) }
        AlertDialog(
            onDismissRequest = { showRawTextDialog = false },
            title = { Text("Текстовый ввод или вставка") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Можно вставить уравнения из буфера обмена (поддерживаются ^2, *, /, sqrt, х, у).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draft1,
                        onValueChange = { draft1 = it },
                        label = { Text("Первое уравнение") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft2,
                        onValueChange = { draft2 = it },
                        label = { Text("Второе уравнение") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDirectTextEdit(draft1, draft2)
                        showRawTextDialog = false
                    }
                ) {
                    Text("Готово")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRawTextDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun EquationSlot(
    label: String,
    text: String,
    cursor: Int,
    placeholder: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        label = "eqBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        label = "eqBg"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursorBlink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(520),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursorAlpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (text.isEmpty() && !isActive) {
                Text(
                    text = placeholder,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            } else {
                val safeCursor = cursor.coerceIn(0, text.length)
                val before = formatEquationDisplay(text.substring(0, safeCursor))
                val after = formatEquationDisplay(text.substring(safeCursor))
                val primaryColor = MaterialTheme.colorScheme.primary
                val textColor = MaterialTheme.colorScheme.onSurface

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = textColor)) {
                            append(before)
                        }
                        if (isActive) {
                            withStyle(
                                SpanStyle(
                                    color = primaryColor.copy(alpha = cursorAlpha),
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("|")
                            }
                        }
                        withStyle(SpanStyle(color = textColor)) {
                            append(after)
                        }
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
