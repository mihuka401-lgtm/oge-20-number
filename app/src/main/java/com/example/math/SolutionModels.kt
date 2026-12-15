package com.example.math

sealed interface MathBlock {
    data class SystemBrace(val lines: List<String>) : MathBlock
    data class CollectionBracket(val lines: List<String>) : MathBlock
    data class SplitBranches(val branches: List<List<String>>) : MathBlock
    data class Equations(val lines: List<String>) : MathBlock
    data class HighlightFormula(val formula: String) : MathBlock
}

data class SolutionStep(
    val index: Int,
    val title: String,
    val blocks: List<MathBlock>,
    val explanation: String,
    val examNote: String? = null,
    val isWarning: Boolean = false
)

data class SolutionPair(
    val x: ExactVal,
    val y: ExactVal
) : Comparable<SolutionPair> {
    fun format(): String = "(${x.format()}; ${y.format()})"
    override fun compareTo(other: SolutionPair): Int {
        val cx = x.compareTo(other.x)
        return if (cx != 0) cx else y.compareTo(other.y)
    }
}

data class VerificationCheck(
    val pair: SolutionPair,
    val eq1LeftVal: String,
    val eq1RightVal: String,
    val eq2LeftVal: String,
    val eq2RightVal: String,
    val satisfied: Boolean
)

data class SystemSolution(
    val eq1Raw: String,
    val eq2Raw: String,
    val eq1Display: String,
    val eq2Display: String,
    val methodName: String,
    val domainConditions: List<String>,
    val steps: List<SolutionStep>,
    val answers: List<SolutionPair>,
    val rejectedAnswers: List<Pair<SolutionPair, String>>,
    val verifications: List<VerificationCheck>,
    val answerSummary: String,
    val isInfinite: Boolean = false,
    val copyableText: String
)

sealed interface SolveResult {
    data class Success(val solution: SystemSolution) : SolveResult
    data class Error(val message: String) : SolveResult
}
