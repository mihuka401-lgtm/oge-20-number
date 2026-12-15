package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CollectionBracketView
import com.example.ui.components.SystemBraceView
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun GuideScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Памятка по заданию №20",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Как оформить систему уравнений в бланке №2 на максимум 2/2 баллов",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                GuideSectionCard(
                    icon = Icons.Default.Checklist,
                    accent = MaterialTheme.colorScheme.tertiary,
                    title = "Критерии оценивания ФИПИ"
                ) {
                    CriterionRow("2 балла", "Обоснованно получены все пары чисел (x; y), учтено ОДЗ, нет логических ошибок.")
                    CriterionRow("1 балл", "Ход решения верный, но допущена одна вычислительная ошибка, с которой решение доведено до ответа.")
                    CriterionRow("0 баллов", "Потерян корень, не проверено ОДЗ (оставлен посторонний корень) или решение не доведено до ответа.")
                }
            }

            item {
                GuideSectionCard(
                    icon = Icons.Default.Functions,
                    accent = MaterialTheme.colorScheme.primary,
                    title = "Скобки: { система vs [ совокупность"
                ) {
                    Text(
                        text = "Фигурная скобка { означает логическое «И» — оба условия выполняются одновременно:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        SystemBraceView(lines = listOf("x + y = 5", "x · y = 6"), fontSize = 14.sp)
                    }
                    Text(
                        text = "Квадратная скобка [ означает логическое «ИЛИ» — подходит хотя бы один случай (когда произведение равно 0):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        CollectionBracketView(lines = listOf("x − 2 = 0", "y + 3 = 0"), fontSize = 14.sp)
                    }
                }
            }

            item {
                GuideSectionCard(
                    icon = Icons.Default.ReportProblem,
                    accent = MaterialTheme.colorScheme.error,
                    title = "5 частых ошибок, за которые снижают баллы"
                ) {
                    MistakeItem("1. Неправильная запись ответа", "Всегда записывайте ответ парами в круглых скобках: (3; 4); (3; -4). На первом месте x, на втором y.")
                    MistakeItem("2. Потеря знака «±» при извлечении корня", "Из y² = 16 следует y = 4 ИЛИ y = -4, а не только y = 4!")
                    MistakeItem("3. Забытое ОДЗ в дробях и корнях", "Если переменная в знаменателе (1/x) — обязательно пишите x ≠ 0. Если √(A) = B — проверяйте A ≥ 0 и B ≥ 0.")
                    MistakeItem("4. Сокращение на выражение с переменной", "Никогда не делите уравнение на x или (x - y), не проверив случай, когда этот множитель равен 0.")
                    MistakeItem("5. Отсутствие подстановки в правильном порядке", "Если x₁ = 2 дало y₁ = 3, а x₂ = 3 дало y₂ = 2, нельзя перепутать пары: (2; 3) и (3; 2).")
                }
            }

            item {
                GuideSectionCard(
                    icon = Icons.Default.Functions,
                    accent = MaterialTheme.colorScheme.primary,
                    title = "Полезные формулы для задания №20"
                ) {
                    FormulaRow("Дискриминант", "D = b² − 4ac;   x₁,₂ = (−b ± √D) / (2a)")
                    FormulaRow("Разность квадратов", "a² − b² = (a − b)(a + b)")
                    FormulaRow("Квадрат суммы/разности", "(a ± b)² = a² ± 2ab + b²")
                    FormulaRow("Симметрическая замена", "x² + y² = (x + y)² − 2xy")
                    FormulaRow("Вынесение в сумме кубов/произведений", "x²y + xy² = xy(x + y)")
                }
            }
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun CriterionRow(score: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = score,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MistakeItem(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = desc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FormulaRow(name: String, formula: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = formula,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
