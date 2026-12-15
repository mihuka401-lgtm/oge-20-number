package com.example

import com.example.data.OgeTaskBank
import com.example.math.OgeSystemSolver
import com.example.math.SolveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OgeSystemSolverTest {

    @Test
    fun allBankPresetsSolveWithValidSolutions() {
        for (preset in OgeTaskBank.presets) {
            val result = OgeSystemSolver.solve(preset.eq1, preset.eq2)
            assertTrue(
                "Preset ${preset.id} (${preset.eq1}; ${preset.eq2}) failed: $result",
                result is SolveResult.Success
            )
            val sol = (result as SolveResult.Success).solution
            assertTrue("Preset ${preset.id} produced no steps", sol.steps.isNotEmpty())
            assertTrue("Preset ${preset.id} produced no answers", sol.answers.isNotEmpty())
            assertTrue(
                "Preset ${preset.id} verification failed",
                sol.verifications.all { it.satisfied }
            )
        }
    }

    @Test
    fun classicFipiAdditionGivesExactPairs() {
        val res = OgeSystemSolver.solve("5x² + y² = 61", "15x² + 3y² = 61x") as SolveResult.Success
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(3; -4)", "(3; 4)"), formatted)
    }

    @Test
    fun radicalSystemRejectsExtraneousRootByOdz() {
        val res = OgeSystemSolver.solve("√(x - 1) = y - 1", "x + y = 4") as SolveResult.Success
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(2; 2)"), formatted)
        assertTrue(res.solution.rejectedAnswers.isNotEmpty())
    }

    @Test
    fun symmetricSystemProducesFourPairs() {
        val res = OgeSystemSolver.solve("x + y + x*y = 11", "x^2*y + x*y^2 = 30") as SolveResult.Success
        assertEquals(4, res.solution.answers.size)
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(1; 5)", "(2; 3)", "(3; 2)", "(5; 1)"), formatted)
    }

    @Test
    fun zeroProductFactoringGivesAllBranches() {
        val res = OgeSystemSolver.solve("(x - 2)(y + 3) = 0", "x² + y² = 13") as SolveResult.Success
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(-2; -3)", "(2; -3)", "(2; 3)"), formatted)
    }

    @Test
    fun rationalSystemAppliesOdzAndSolves() {
        val res = OgeSystemSolver.solve("1/x + 1/y = 5/6", "x + y = 5") as SolveResult.Success
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(2; 3)", "(3; 2)"), formatted)
        assertTrue(res.solution.domainConditions.any { "≠ 0" in it })
    }

    @Test
    fun cyrillicVariablesAreAccepted() {
        val res = OgeSystemSolver.solve("х + у = 5", "х - у = 1") as SolveResult.Success
        val formatted = res.solution.answers.map { it.format() }
        assertEquals(listOf("(3; 2)"), formatted)
    }

    @Test
    fun quadraticSurdRootsFormatCleanly() {
        val res = OgeSystemSolver.solve("y = x^2 - 2", "x + y = 1") as SolveResult.Success
        assertEquals(2, res.solution.answers.size)
        assertTrue(res.solution.verifications.all { it.satisfied })
    }

    @Test
    fun noRealSolutionsDetectedGracefully() {
        val res = OgeSystemSolver.solve("x² + y² = 1", "x + y = 10") as SolveResult.Success
        assertTrue(res.solution.answers.isEmpty())
        assertEquals("Решений нет", res.solution.answerSummary)
    }
}
