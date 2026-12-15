package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryEntry
import com.example.data.HistoryRepository
import com.example.data.OgePreset
import com.example.math.OgeSystemSolver
import com.example.math.SolveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveEquationField { EQ1, EQ2 }
enum class AppTab { SOLVER, BANK, GUIDE }

data class SolverUiState(
    val selectedTab: AppTab = AppTab.SOLVER,
    val eq1Text: String = "5x² + y² = 61",
    val eq2Text: String = "15x² + 3y² = 61x",
    val cursor1: Int = 13,
    val cursor2: Int = 16,
    val activeField: ActiveEquationField = ActiveEquationField.EQ1,
    val isKeypadVisible: Boolean = true,
    val isDetailedMode: Boolean = true,
    val showVerification: Boolean = true,
    val solveResult: SolveResult? = null,
    val history: List<HistoryEntry> = emptyList(),
    val showHistorySheet: Boolean = false
)

class SolverViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = HistoryRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(SolverUiState())
    val uiState: StateFlow<SolverUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.historyFlow.collect { list ->
                _uiState.update { it.copy(history = list) }
            }
        }
        viewModelScope.launch {
            repo.detailedModeFlow.collect { detailed ->
                _uiState.update { it.copy(isDetailedMode = detailed) }
            }
        }
        // Solve initial default example immediately so first launch feels alive and helpful
        val initial = OgeSystemSolver.solve(_uiState.value.eq1Text, _uiState.value.eq2Text)
        _uiState.update { it.copy(solveResult = initial, isKeypadVisible = false) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectField(field: ActiveEquationField, cursorPos: Int? = null) {
        _uiState.update { st ->
            val len = if (field == ActiveEquationField.EQ1) st.eq1Text.length else st.eq2Text.length
            val clamped = (cursorPos ?: len).coerceIn(0, len)
            st.copy(
                activeField = field,
                isKeypadVisible = true,
                cursor1 = if (field == ActiveEquationField.EQ1) clamped else st.cursor1,
                cursor2 = if (field == ActiveEquationField.EQ2) clamped else st.cursor2
            )
        }
    }

    fun setKeypadVisible(visible: Boolean) {
        _uiState.update { it.copy(isKeypadVisible = visible) }
    }

    fun toggleDetailedMode(detailed: Boolean) {
        _uiState.update { it.copy(isDetailedMode = detailed) }
        viewModelScope.launch { repo.setDetailedMode(detailed) }
    }

    fun toggleVerification() {
        _uiState.update { it.copy(showVerification = !it.showVerification) }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun updateDirectText(field: ActiveEquationField, text: String, cursor: Int? = null) {
        _uiState.update { st ->
            val c = (cursor ?: text.length).coerceIn(0, text.length)
            if (field == ActiveEquationField.EQ1) {
                st.copy(eq1Text = text, cursor1 = c, activeField = field)
            } else {
                st.copy(eq2Text = text, cursor2 = c, activeField = field)
            }
        }
    }

    fun insertSymbol(symbol: String) {
        _uiState.update { st ->
            val isFirst = st.activeField == ActiveEquationField.EQ1
            val text = if (isFirst) st.eq1Text else st.eq2Text
            val cur = (if (isFirst) st.cursor1 else st.cursor2).coerceIn(0, text.length)
            val newText = text.substring(0, cur) + symbol + text.substring(cur)
            val newCur = cur + symbol.length
            if (isFirst) {
                st.copy(eq1Text = newText, cursor1 = newCur)
            } else {
                st.copy(eq2Text = newText, cursor2 = newCur)
            }
        }
    }

    fun backspace() {
        _uiState.update { st ->
            val isFirst = st.activeField == ActiveEquationField.EQ1
            val text = if (isFirst) st.eq1Text else st.eq2Text
            val cur = (if (isFirst) st.cursor1 else st.cursor2).coerceIn(0, text.length)
            if (cur == 0) return@update st
            val newText = text.removeRange(cur - 1, cur)
            val newCur = cur - 1
            if (isFirst) {
                st.copy(eq1Text = newText, cursor1 = newCur)
            } else {
                st.copy(eq2Text = newText, cursor2 = newCur)
            }
        }
    }

    fun moveCursor(delta: Int) {
        _uiState.update { st ->
            val isFirst = st.activeField == ActiveEquationField.EQ1
            val text = if (isFirst) st.eq1Text else st.eq2Text
            val cur = (if (isFirst) st.cursor1 else st.cursor2).coerceIn(0, text.length)
            val next = (cur + delta).coerceIn(0, text.length)
            if (isFirst) st.copy(cursor1 = next) else st.copy(cursor2 = next)
        }
    }

    fun switchActiveField() {
        _uiState.update { st ->
            val next = if (st.activeField == ActiveEquationField.EQ1) ActiveEquationField.EQ2 else ActiveEquationField.EQ1
            st.copy(activeField = next)
        }
    }

    fun swapEquations() {
        _uiState.update { st ->
            st.copy(
                eq1Text = st.eq2Text,
                eq2Text = st.eq1Text,
                cursor1 = st.eq2Text.length,
                cursor2 = st.eq1Text.length
            )
        }
    }

    fun clearActiveOrBoth(both: Boolean = false) {
        _uiState.update { st ->
            if (both) {
                st.copy(eq1Text = "", eq2Text = "", cursor1 = 0, cursor2 = 0, activeField = ActiveEquationField.EQ1, solveResult = null, isKeypadVisible = true)
            } else if (st.activeField == ActiveEquationField.EQ1) {
                st.copy(eq1Text = "", cursor1 = 0)
            } else {
                st.copy(eq2Text = "", cursor2 = 0)
            }
        }
    }

    fun solveCurrent() {
        val st = _uiState.value
        val result = OgeSystemSolver.solve(st.eq1Text, st.eq2Text)
        _uiState.update {
            it.copy(
                solveResult = result,
                isKeypadVisible = result is SolveResult.Error
            )
        }
        if (result is SolveResult.Success) {
            viewModelScope.launch {
                repo.addEntry(
                    eq1 = st.eq1Text.trim(),
                    eq2 = st.eq2Text.trim(),
                    answerSummary = result.solution.answerSummary,
                    methodName = result.solution.methodName
                )
            }
        }
    }

    fun loadPresetAndSolve(preset: OgePreset) {
        loadEquationsAndSolve(preset.eq1, preset.eq2)
    }

    fun loadHistoryAndSolve(entry: HistoryEntry) {
        _uiState.update { it.copy(showHistorySheet = false) }
        loadEquationsAndSolve(entry.eq1, entry.eq2)
    }

    private fun loadEquationsAndSolve(eq1: String, eq2: String) {
        val result = OgeSystemSolver.solve(eq1, eq2)
        _uiState.update {
            it.copy(
                selectedTab = AppTab.SOLVER,
                eq1Text = eq1,
                eq2Text = eq2,
                cursor1 = eq1.length,
                cursor2 = eq2.length,
                solveResult = result,
                isKeypadVisible = false
            )
        }
        if (result is SolveResult.Success) {
            viewModelScope.launch {
                repo.addEntry(eq1, eq2, result.solution.answerSummary, result.solution.methodName)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearHistory() }
    }
}
