package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ActiveEquationField
import com.example.ui.theme.JetBrainsMonoFamily

private data class MathKey(
    val label: String,
    val insert: String = label,
    val isAccent: Boolean = false,
    val tag: String = "key_$label"
)

@Composable
fun MathKeypad(
    activeField: ActiveEquationField,
    onInsert: (String) -> Unit,
    onBackspace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onSwitchField: () -> Unit,
    onClearActive: () -> Unit,
    onSolve: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    val topVarKeys = listOf(
        MathKey("x", "x", isAccent = true, tag = "key_x"),
        MathKey("y", "y", isAccent = true, tag = "key_y"),
        MathKey("x²", "x²", isAccent = true, tag = "key_x2"),
        MathKey("y²", "y²", isAccent = true, tag = "key_y2"),
        MathKey("²", "²", tag = "key_sq"),
        MathKey("(", "(", tag = "key_lparen"),
        MathKey(")", ")", tag = "key_rparen"),
        MathKey("√(", "√(", tag = "key_sqrt"),
        MathKey("/", "/", tag = "key_frac")
    )

    val gridRows = listOf(
        listOf(
            MathKey("7"), MathKey("8"), MathKey("9"),
            MathKey("÷", "/", isAccent = true, tag = "key_div"),
            MathKey("=", "=", isAccent = true, tag = "key_eq")
        ),
        listOf(
            MathKey("4"), MathKey("5"), MathKey("6"),
            MathKey("·", "*", isAccent = true, tag = "key_mul"),
            MathKey("−", " - ", isAccent = true, tag = "key_minus")
        ),
        listOf(
            MathKey("1"), MathKey("2"), MathKey("3"),
            MathKey("+", " + ", isAccent = true, tag = "key_plus"),
            MathKey("^", "^", tag = "key_pow")
        )
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Top horizontal bar with variables & OGE symbols
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topVarKeys.forEach { key ->
                    val bg = if (key.isAccent) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val fg = if (key.isAccent) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    KeypadButton(
                        label = key.label,
                        backgroundColor = bg,
                        contentColor = fg,
                        modifier = Modifier
                            .height(44.dp)
                            .width(46.dp)
                            .testTag(key.tag),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInsert(key.insert)
                        }
                    )
                }
            }

            // 3 numeric/operator rows
            gridRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val isEq = key.label == "="
                        val bg = when {
                            isEq -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            key.isAccent -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        }
                        val fg = when {
                            isEq -> MaterialTheme.colorScheme.primary
                            key.isAccent -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        KeypadButton(
                            label = key.label,
                            backgroundColor = bg,
                            contentColor = fg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(key.tag),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onInsert(key.insert)
                            }
                        )
                    }
                }
            }

            // Row 4: 0, ., <-, ->, Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeypadButton(
                    label = "0",
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("key_0"),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onInsert("0")
                    }
                )
                KeypadButton(
                    label = ".",
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("key_dot"),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onInsert(".")
                    }
                )
                KeypadIconButton(
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("key_left"),
                    onClick = { onMoveCursor(-1) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Курсор влево",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                KeypadIconButton(
                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("key_right"),
                    onClick = { onMoveCursor(1) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Курсор вправо",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                KeypadIconButton(
                    backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("key_backspace"),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackspace()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Удалить символ",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom action row: Switch EQ1/EQ2, Clear, Solve CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSwitchField() }
                        .testTag("switch_eq_button"),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Переключить уравнение",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (activeField == ActiveEquationField.EQ1) "Ко 2-му" else "К 1-му",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onClearActive() }
                        .testTag("clear_field_button"),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Стереть",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = onSolve,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("solve_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Расписать",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

@Composable
private fun KeypadIconButton(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
