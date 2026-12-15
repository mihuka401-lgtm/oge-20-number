package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.MathBlock
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CurlyBraceGlyph(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.4.dp
) {
    Canvas(modifier = modifier.width(16.dp)) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val path = Path().apply {
            moveTo(w * 0.85f, 2f)
            cubicTo(
                w * 0.35f, 2f,
                w * 0.52f, midY - h * 0.08f,
                w * 0.14f, midY
            )
            cubicTo(
                w * 0.52f, midY + h * 0.08f,
                w * 0.35f, h - 2f,
                w * 0.85f, h - 2f
            )
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun SquareBracketGlyph(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.tertiary,
    strokeWidth: Dp = 2.4.dp
) {
    Canvas(modifier = modifier.width(12.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.88f, 2f)
            lineTo(w * 0.25f, 2f)
            lineTo(w * 0.25f, h - 2f)
            lineTo(w * 0.88f, h - 2f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun SystemBraceView(
    lines: List<String>,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp,
    braceColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier.height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurlyBraceGlyph(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 2.dp),
            color = braceColor
        )
        Column(
            modifier = Modifier.padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            lines.forEach { line ->
                Text(
                    text = line,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CollectionBracketView(
    lines: List<String>,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp
) {
    Row(
        modifier = modifier.height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SquareBracketGlyph(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 2.dp)
        )
        Column(
            modifier = Modifier.padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            lines.forEach { line ->
                Text(
                    text = line,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun MathBlockRenderer(
    block: MathBlock,
    modifier: Modifier = Modifier
) {
    val containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor, RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        when (block) {
            is MathBlock.SystemBrace -> SystemBraceView(lines = block.lines)
            is MathBlock.CollectionBracket -> CollectionBracketView(lines = block.lines)
            is MathBlock.SplitBranches -> {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SquareBracketGlyph(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                    )
                    Column(
                        modifier = Modifier.padding(start = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        block.branches.forEach { branchLines ->
                            SystemBraceView(lines = branchLines)
                        }
                    }
                }
            }
            is MathBlock.Equations -> {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    block.lines.forEach { line ->
                        Text(
                            text = line,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            is MathBlock.HighlightFormula -> {
                Text(
                    text = block.formula,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
