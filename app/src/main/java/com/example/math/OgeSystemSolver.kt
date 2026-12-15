package com.example.math

import kotlin.math.abs

object OgeSystemSolver {

    fun solve(eq1Input: String, eq2Input: String): SolveResult {
        return try {
            val eq1 = parseEquation(eq1Input)
            val eq2 = parseEquation(eq2Input)
            val sol = solveParsed(eq1, eq2)
            SolveResult.Success(sol)
        } catch (e: IllegalArgumentException) {
            SolveResult.Error(e.message ?: "Проверьте корректность записи уравнений")
        } catch (e: Exception) {
            SolveResult.Error("Не удалось распознать систему: ${e.message ?: "ошибка синтаксиса"}")
        }
    }

    private fun solveParsed(eq1: ParsedEquation, eq2: ParsedEquation): SystemSolution {
        val eq1Disp = formatEquationDisplay(eq1.rawText)
        val eq2Disp = formatEquationDisplay(eq2.rawText)
        val steps = mutableListOf<SolutionStep>()
        var stepIdx = 1

        val allDomains = (eq1.domainConditions + eq2.domainConditions).distinctBy { it.description }
        if (allDomains.isNotEmpty()) {
            val odzLines = allDomains.map { it.description }
            steps += SolutionStep(
                index = stepIdx++,
                title = "Найдём ОДЗ (область допустимых значений)",
                blocks = listOf(MathBlock.SystemBrace(odzLines)),
                explanation = "Знаменатели дробей не могут быть равны нулю, а подкоренные выражения и правая часть уравнения с корнем должны быть неотрицательны.",
                examNote = "ОДЗ: " + odzLines.joinToString("; ")
            )
        }

        val p1 = eq1.poly
        val p2 = eq2.poly

        // Check if equations were rewritten from fractions or sqrt
        val hadTransform = allDomains.isNotEmpty()
        if (hadTransform) {
            steps += SolutionStep(
                index = stepIdx++,
                title = "Упростим уравнения системы",
                blocks = listOf(
                    MathBlock.SystemBrace(
                        listOf(p1.formatEquation(), p2.formatEquation())
                    )
                ),
                explanation = "Приведём дробные уравнения к общему знаменателю или возведём обе части уравнения с корнем в квадрат (при условии ОДЗ).",
                examNote = "После равносильных преобразований (с учётом ОДЗ):"
            )
        }

        // Check trivial / contradictory / dependent equations
        if ((p1.isConstant && !p1.isZero) || (p2.isConstant && !p2.isZero)) {
            steps += SolutionStep(
                index = stepIdx,
                title = "Анализ уравнений",
                blocks = listOf(MathBlock.Equations(listOf("Одно из уравнений не имеет решений"))),
                explanation = "После упрощения получено неверное числовое равенство.",
                isWarning = true
            )
            return buildFinalSolution(
                eq1, eq2, eq1Disp, eq2Disp, "Анализ системы",
                allDomains, steps, emptyList(), isInfinite = false
            )
        }

        // Check proportional / dependent equations
        if (!p1.isZero && !p2.isZero) {
            val firstM = p1.terms.keys.first()
            val c2 = p2.coeff(firstM.px, firstM.py)
            if (!c2.isZero) {
                val ratio = c2 / p1.coeff(firstM.px, firstM.py)
                if ((p2 - p1.scale(ratio)).isZero) {
                    steps += SolutionStep(
                        index = stepIdx,
                        title = "Анализ зависимости уравнений",
                        blocks = listOf(MathBlock.Equations(listOf("Уравнения эквивалентны: ${p1.formatEquation()}"))),
                        explanation = "Второе уравнение получается из первого умножением на число ${ratio.format()}. Любое решение первого уравнения подходит и во второе.",
                        examNote = "Бесконечно много решений"
                    )
                    return buildFinalSolution(
                        eq1, eq2, eq1Disp, eq2Disp, "Линейно зависимая система",
                        allDomains, steps, emptyList(), isInfinite = true
                    )
                }
            }
        }

        // 1. Zero-product branching from AST (e.g. (x - 2)(y + 3) = 0) or homogeneous quadratic
        val branchFactors1 = eq1.zeroProductBranches ?: factorHomogeneousQuadratic(p1)
        val branchFactors2 = if (branchFactors1 == null) (eq2.zeroProductBranches ?: factorHomogeneousQuadratic(p2)) else null

        if (branchFactors1 != null || branchFactors2 != null) {
            val useFirst = branchFactors1 != null
            val factors = branchFactors1 ?: branchFactors2!!
            val otherPoly = if (useFirst) p2 else p1
            val otherDisplay = if (useFirst) eq2Disp else eq1Disp
            val factorPolys = factors.map { f ->
                val rp = exprToRatPoly(f, mutableListOf())
                rp.num.normalizeSignAndDenom()
            }
            val branchesUi = factorPolys.map { fp ->
                listOf(fp.formatEquation(), otherPoly.formatEquation())
            }
            steps += SolutionStep(
                index = stepIdx++,
                title = "Разложение на множители (произведение равно нулю)",
                blocks = listOf(MathBlock.SplitBranches(branchesUi)),
                explanation = "Произведение равно нулю тогда и только тогда, когда хотя бы один из множителей равен нулю. Разбиваем систему на совокупность простых систем.",
                examNote = "Разобьём на совокупность систем:"
            )
            val allCandidates = mutableListOf<SolutionPair>()
            factorPolys.forEachIndexed { idx, fp ->
                val subRes = solveCorePolys(fp, otherPoly, startStep = stepIdx, branchLabel = "Случай ${idx + 1}")
                steps += subRes.steps
                stepIdx += subRes.steps.size
                allCandidates += subRes.candidates
            }
            return buildFinalSolution(
                eq1, eq2, eq1Disp, eq2Disp, "Разложение на множители",
                allDomains, steps, allCandidates
            )
        }

        // 2. Symmetric system (u = x + y, v = xy) when both equations are symmetric and deg >= 2
        if (p1.isSymmetric() && p2.isSymmetric() && (p1.totalDegree() >= 2 || p2.totalDegree() >= 2) &&
            p1.totalDegree() <= 4 && p2.totalDegree() <= 4
        ) {
            val symResult = trySolveSymmetric(p1, p2, stepIdx)
            if (symResult != null) {
                steps += symResult.steps
                return buildFinalSolution(
                    eq1, eq2, eq1Disp, eq2Disp, "Симметрическая замена (u = x+y, v = xy)",
                    allDomains, steps, symResult.candidates
                )
            }
        }

        // 3. Core polynomial solver (Addition / Substitution / Resultant)
        val core = solveCorePolys(p1, p2, startStep = stepIdx, branchLabel = null)
        steps += core.steps
        return buildFinalSolution(
            eq1, eq2, eq1Disp, eq2Disp, core.methodName,
            allDomains, steps, core.candidates
        )
    }

    private data class CoreResult(
        val methodName: String,
        val steps: List<SolutionStep>,
        val candidates: List<SolutionPair>
    )

    private fun solveCorePolys(
        p1: Poly2,
        p2: Poly2,
        startStep: Int,
        branchLabel: String?
    ): CoreResult {
        val steps = mutableListOf<SolutionStep>()
        var idx = startStep
        val prefix = if (branchLabel != null) "$branchLabel: " else ""

        // A. Direct univariate equation in one of p1/p2
        if (p1.isUnivariateInX() || p1.isUnivariateInY()) {
            return solveWhenOneIsUnivariate(p1, p2, idx, prefix, "Подстановка из простого уравнения")
        }
        if (p2.isUnivariateInX() || p2.isUnivariateInY()) {
            return solveWhenOneIsUnivariate(p2, p1, idx, prefix, "Подстановка из простого уравнения")
        }

        // B. Method of algebraic addition / linear elimination
        val elim = findBestAdditionElimination(p1, p2)
        if (elim != null) {
            val (k1, k2, combined, desc) = elim
            steps += SolutionStep(
                index = idx++,
                title = "${prefix}Метод алгебраического сложения",
                blocks = listOf(
                    MathBlock.Equations(listOf(desc, combined.formatEquation()))
                ),
                explanation = "Умножим уравнения на подобранные коэффициенты и сложим (или вычтем), чтобы взаимно уничтожить старшие члены или одну из переменных.",
                examNote = desc
            )
            if (combined.isUnivariateInX() || combined.isUnivariateInY()) {
                val sub = solveWhenOneIsUnivariate(combined, p1, idx, prefix, "Метод алгебраического сложения")
                return CoreResult("Метод алгебраического сложения", steps + sub.steps, sub.candidates)
            } else if (combined.totalDegree() == 1) {
                val sub = solveBySubstitution(combined, p1, idx, prefix, "Метод сложения и подстановки")
                if (sub != null) {
                    return CoreResult("Метод сложения и подстановки", steps + sub.steps, sub.candidates)
                }
            }
        }

        // C. Method of substitution (linear in y or linear in x, constant coeff preferred)
        val subResult = tryBestSubstitution(p1, p2, idx, prefix)
        if (subResult != null) {
            return CoreResult("Метод подстановки", steps + subResult.steps, subResult.candidates)
        }

        // D. General Conic Resultant Elimination (Res_y(p1, p2))
        val resResult = solveByResultant(p1, p2, idx, prefix)
        if (resResult != null) {
            return CoreResult("Исключение переменной", steps + resResult.steps, resResult.candidates)
        }

        throw IllegalArgumentException("Не удалось подобрать точный алгебраический способ для данной системы")
    }

    private fun solveWhenOneIsUnivariate(
        uniPoly: Poly2,
        otherPoly: Poly2,
        startIdx: Int,
        prefix: String,
        method: String
    ): CoreResult {
        val steps = mutableListOf<SolutionStep>()
        var idx = startIdx
        val inX = uniPoly.isUnivariateInX()
        val varName = if (inX) "x" else "y"
        val otherVar = if (inX) "y" else "x"
        val coeffs = if (inX) uniPoly.toPoly1InX() else uniPoly.toPoly1InY()
        val uRes = solveUnivariate(coeffs, varName)

        steps += SolutionStep(
            index = idx++,
            title = "${prefix}Решим уравнение относительно $varName",
            blocks = listOf(MathBlock.Equations(uRes.lines)),
            explanation = uRes.explanation
        )

        if (uRes.roots.isEmpty()) {
            return CoreResult(method, steps, emptyList())
        }

        val candidates = mutableListOf<SolutionPair>()
        val backLines = mutableListOf<String>()
        for (root in uRes.roots) {
            val plugged = if (inX) substituteXWithExact(otherPoly, root) else substituteYWithExact(otherPoly, root)
            if (plugged != null) {
                val oCoeffs = if (inX) plugged.toPoly1InY() else plugged.toPoly1InX()
                val oRes = solveUnivariate(oCoeffs, otherVar)
                backLines += "При $varName = ${root.format()}:  ${oRes.lines.first()}"
                if (oRes.roots.isEmpty()) {
                    backLines += "   → корней для $otherVar нет"
                } else {
                    for (oRoot in oRes.roots) {
                        val pair = if (inX) SolutionPair(root, oRoot) else SolutionPair(oRoot, root)
                        candidates += pair
                        backLines += "   → $otherVar = ${oRoot.format()}  ⇒  пара ${pair.format()}"
                    }
                }
            } else {
                // Exact QuadSurd substitution when otherPoly has degree <= 2
                val pairs = solveOtherPolyForExact(otherPoly, root, inX)
                backLines += "При $varName = ${root.format()}:"
                if (pairs.isEmpty()) {
                    backLines += "   → действительных корней для $otherVar нет"
                } else {
                    for (pair in pairs) {
                        val oVal = if (inX) pair.y else pair.x
                        candidates += pair
                        backLines += "   → $otherVar = ${oVal.format()}  ⇒  пара ${pair.format()}"
                    }
                }
            }
        }

        steps += SolutionStep(
            index = idx,
            title = "${prefix}Найдём значения $otherVar (обратная подстановка)",
            blocks = listOf(MathBlock.Equations(backLines)),
            explanation = "Подставим найденные значения $varName в уравнение ${otherPoly.formatEquation()} и вычислим $otherVar."
        )
        return CoreResult(method, steps, candidates)
    }

    private fun tryBestSubstitution(
        p1: Poly2,
        p2: Poly2,
        startIdx: Int,
        prefix: String
    ): CoreResult? {
        // Rank candidates: (sourcePoly, targetPoly, solveForX)
        val candidates = listOf(
            Triple(p1, p2, false),
            Triple(p1, p2, true),
            Triple(p2, p1, false),
            Triple(p2, p1, true)
        ).mapNotNull { (src, tgt, solveX) ->
            val deg = if (solveX) src.degreeX() else src.degreeY()
            if (deg != 1) return@mapNotNull null
            val coeffPoly = extractLinearCoeffPoly(src, solveX)
            val score = when {
                coeffPoly.isConstant && coeffPoly.constantTerm().abs().isOne -> 0
                coeffPoly.isConstant -> 1
                else -> 2
            }
            Pair(score, Triple(src, tgt, solveX))
        }.sortedBy { it.first }

        for ((_, triple) in candidates) {
            val (src, tgt, solveX) = triple
            val res = solveBySubstitution(src, tgt, startIdx, prefix, "Метод подстановки", preferX = solveX)
            if (res != null) return res
        }
        return null
    }

    private fun solveBySubstitution(
        src: Poly2,
        tgt: Poly2,
        startIdx: Int,
        prefix: String,
        method: String,
        preferX: Boolean? = null
    ): CoreResult? {
        val solveForX = preferX ?: when {
            src.degreeY() == 1 && extractLinearCoeffPoly(src, false).isConstant -> false
            src.degreeX() == 1 && extractLinearCoeffPoly(src, true).isConstant -> true
            src.degreeY() == 1 -> false
            src.degreeX() == 1 -> true
            else -> return null
        }

        val varName = if (solveForX) "x" else "y"
        val otherVar = if (solveForX) "y" else "x"
        val aPoly = extractLinearCoeffPoly(src, solveForX) // coeff of varName
        val bPoly = extractLinearRestPoly(src, solveForX)  // src = aPoly * varName + bPoly
        if (aPoly.isZero) return null

        val steps = mutableListOf<SolutionStep>()
        var idx = startIdx
        val allCands = mutableListOf<SolutionPair>()

        if (aPoly.isConstant) {
            val aConst = aPoly.constantTerm()
            val exprPoly = (-bPoly).scale(Frac.ONE / aConst)
            val exprStr = "$varName = ${exprPoly.formatExpr()}"

            steps += SolutionStep(
                index = idx++,
                title = "${prefix}Выразим $varName из уравнения",
                blocks = listOf(
                    MathBlock.SystemBrace(listOf(exprStr, tgt.formatEquation()))
                ),
                explanation = "Выразим переменную $varName через $otherVar из первого выбранного уравнения.",
                examNote = exprStr
            )

            val substituted = if (solveForX) substituteXWithPoly(tgt, exprPoly) else substituteYWithPoly(tgt, exprPoly)
            val subNorm = substituted.normalizeSignAndDenom()
            val coeffs = if (solveForX) subNorm.toPoly1InY() else subNorm.toPoly1InX()
            val uRes = solveUnivariate(coeffs, otherVar)

            steps += SolutionStep(
                index = idx++,
                title = "${prefix}Подставим $varName во второе уравнение",
                blocks = listOf(MathBlock.Equations(uRes.lines)),
                explanation = "Подставляем выражение для $varName во второе уравнение, раскрываем скобки и приводим подобные слагаемые. ${uRes.explanation}"
            )

            if (uRes.roots.isEmpty()) return CoreResult(method, steps, emptyList())

            val backLines = mutableListOf<String>()
            for (r in uRes.roots) {
                val otherVal = if (solveForX) exprPoly.evaluate(ExactVal.Rational(Frac.ZERO), r)
                else exprPoly.evaluate(r, ExactVal.Rational(Frac.ZERO))
                val pair = if (solveForX) SolutionPair(otherVal, r) else SolutionPair(r, otherVal)
                allCands += pair
                backLines += "$otherVar = ${r.format()}  ⇒  $varName = ${otherVal.format()}  ⇒  ${pair.format()}"
            }
            steps += SolutionStep(
                index = idx,
                title = "${prefix}Найдём соответствующие значения $varName",
                blocks = listOf(MathBlock.Equations(backLines)),
                explanation = "Подставим найденные корни $otherVar в формулу $exprStr."
            )
            return CoreResult(method, steps, allCands)
        } else {
            // Rational substitution: varName = -bPoly / aPoly, check aPoly == 0 separately
            val numPoly = -bPoly
            val exprStr = "$varName = (${numPoly.formatExpr()}) / (${aPoly.formatExpr()})  (при ${aPoly.formatExpr()} ≠ 0)"
            steps += SolutionStep(
                index = idx++,
                title = "${prefix}Выразим $varName (дробная подстановка)",
                blocks = listOf(MathBlock.Equations(listOf(exprStr))),
                explanation = "Разделим на ${aPoly.formatExpr()}, предварительно проверив случай ${aPoly.formatExpr()} = 0."
            )
            // Case 1: aPoly == 0
            val aRoots = solveUnivariate(if (solveForX) aPoly.toPoly1InY() else aPoly.toPoly1InX(), otherVar).roots
            for (ar in aRoots) {
                val bVal = if (solveForX) bPoly.evaluate(ExactVal.Rational(Frac.ZERO), ar) else bPoly.evaluate(ar, ExactVal.Rational(Frac.ZERO))
                if (bVal.isZero) {
                    val pairs = solveOtherPolyForExact(tgt, ar, !solveForX)
                    allCands += pairs
                }
            }
            // Case 2: substitute num/den into tgt
            val dTarget = if (solveForX) tgt.degreeX() else tgt.degreeY()
            var cleared = Poly2.ZERO
            for ((m, c) in tgt.terms) {
                val pTarget = if (solveForX) m.px else m.py
                val pKeep = if (solveForX) m.py else m.px
                val keepBase = if (solveForX) Poly2.Y else Poly2.X
                val term = Poly2.constant(c) * keepBase.pow(pKeep) * numPoly.pow(pTarget) * aPoly.pow(dTarget - pTarget)
                cleared += term
            }
            val clearedNorm = cleared.normalizeSignAndDenom()
            val coeffs = if (solveForX) clearedNorm.toPoly1InY() else clearedNorm.toPoly1InX()
            val uRes = solveUnivariate(coeffs, otherVar)
            steps += SolutionStep(
                index = idx++,
                title = "${prefix}Подставим во второе уравнение и решим",
                blocks = listOf(MathBlock.Equations(uRes.lines)),
                explanation = uRes.explanation
            )
            val backLines = mutableListOf<String>()
            for (r in uRes.roots) {
                val denomVal = if (solveForX) aPoly.evaluate(ExactVal.Rational(Frac.ZERO), r) else aPoly.evaluate(r, ExactVal.Rational(Frac.ZERO))
                if (denomVal.isZero) continue
                val numVal = if (solveForX) numPoly.evaluate(ExactVal.Rational(Frac.ZERO), r) else numPoly.evaluate(r, ExactVal.Rational(Frac.ZERO))
                val v = numVal / denomVal
                val pair = if (solveForX) SolutionPair(v, r) else SolutionPair(r, v)
                allCands += pair
                backLines += "$otherVar = ${r.format()}  ⇒  $varName = ${v.format()}  ⇒  ${pair.format()}"
            }
            if (backLines.isNotEmpty()) {
                steps += SolutionStep(
                    index = idx,
                    title = "${prefix}Обратная подстановка",
                    blocks = listOf(MathBlock.Equations(backLines)),
                    explanation = "Вычисляем вторую координату для каждого корня."
                )
            }
            return CoreResult(method, steps, allCands)
        }
    }

    private fun solveByResultant(p1: Poly2, p2: Poly2, startIdx: Int, prefix: String): CoreResult? {
        val (useSwap, a2, a1, a0, b2, b1, b0) = if (p1.degreeY() <= 2 && p2.degreeY() <= 2) {
            listOfPolyCoeffY(p1, p2)
        } else if (p1.degreeX() <= 2 && p2.degreeX() <= 2) {
            listOfPolyCoeffX(p1, p2)
        } else return null

        val elimVar = if (useSwap) "x" else "y"
        val mainVar = if (useSwap) "y" else "x"

        // Sylvester determinant for quadratic pair in elimVar:
        // R = (a2*b0 - a0*b2)^2 - (a2*b1 - a1*b2)*(a1*b0 - a0*b1)
        val t1 = a2 * b0 - a0 * b2
        val t2 = a2 * b1 - a1 * b2
        val t3 = a1 * b0 - a0 * b1
        val resultant = (t1 * t1 - t2 * t3).normalizeSignAndDenom()
        if (resultant.isZero) return null

        val coeffs = if (useSwap) resultant.toPoly1InY() else resultant.toPoly1InX()
        val uRes = solveUnivariate(coeffs, mainVar)

        val steps = mutableListOf<SolutionStep>()
        var idx = startIdx
        steps += SolutionStep(
            index = idx++,
            title = "${prefix}Исключим переменную $elimVar",
            blocks = listOf(MathBlock.Equations(uRes.lines)),
            explanation = "Исключив $elimVar из обоих квадратных уравнений, получаем уравнение относительно $mainVar."
        )
        val cands = mutableListOf<SolutionPair>()
        val backLines = mutableListOf<String>()
        for (r in uRes.roots) {
            val fromP1 = solveOtherPolyForExact(p1, r, !useSwap)
            val valid = fromP1.filter { pair ->
                abs(p2.evaluateDouble(pair.x.toDouble(), pair.y.toDouble())) < 1e-6
            }
            for (pair in valid) {
                cands += pair
                backLines += "$mainVar = ${r.format()}  ⇒  ${pair.format()}"
            }
        }
        if (backLines.isNotEmpty()) {
            steps += SolutionStep(
                index = idx,
                title = "${prefix}Найдём соответствующие значения $elimVar",
                blocks = listOf(MathBlock.Equations(backLines)),
                explanation = "Подставим найденные значения $mainVar и отберём общие решения обоих уравнений."
            )
        }
        return CoreResult("Исключение переменной", steps, cands)
    }

    private data class QuadElimData(
        val swapped: Boolean,
        val a2: Poly2, val a1: Poly2, val a0: Poly2,
        val b2: Poly2, val b1: Poly2, val b0: Poly2
    )

    private fun listOfPolyCoeffY(p1: Poly2, p2: Poly2): QuadElimData = QuadElimData(
        false,
        extractDegY(p1, 2), extractDegY(p1, 1), extractDegY(p1, 0),
        extractDegY(p2, 2), extractDegY(p2, 1), extractDegY(p2, 0)
    )

    private fun listOfPolyCoeffX(p1: Poly2, p2: Poly2): QuadElimData = QuadElimData(
        true,
        extractDegX(p1, 2), extractDegX(p1, 1), extractDegX(p1, 0),
        extractDegX(p2, 2), extractDegX(p2, 1), extractDegX(p2, 0)
    )

    private fun extractDegY(p: Poly2, deg: Int): Poly2 =
        Poly2(p.terms.filterKeys { it.py == deg }.mapKeys { (m, _) -> Monomial(m.px, 0) })

    private fun extractDegX(p: Poly2, deg: Int): Poly2 =
        Poly2(p.terms.filterKeys { it.px == deg }.mapKeys { (m, _) -> Monomial(0, m.py) })

    private data class AdditionElim(
        val k1: Frac,
        val k2: Frac,
        val combined: Poly2,
        val description: String
    )

    private fun findBestAdditionElimination(p1: Poly2, p2: Poly2): AdditionElim? {
        val candidates = mutableListOf<AdditionElim>()
        val sharedMonomials = p1.terms.keys.intersect(p2.terms.keys).filter { it.px != 0 || it.py != 0 }
        for (m in sharedMonomials) {
            val c1 = p1.coeff(m.px, m.py)
            val c2 = p2.coeff(m.px, m.py)
            // Want k1 * p1 + k2 * p2 where m vanishes -> k1*c1 + k2*c2 = 0
            // Choose k1 = c2, k2 = -c1 normalized
            val ratio = -(c2 / c1)
            val comb = (p1.scale(ratio) + p2).normalizeSignAndDenom()
            if (comb.isZero || comb.isConstant) continue
            if (comb.isUnivariateInX() || comb.isUnivariateInY() || (comb.totalDegree() == 1 && (p1.totalDegree() > 1 || p2.totalDegree() > 1))) {
                val desc = formatEliminationDescription(ratio)
                candidates += AdditionElim(ratio, Frac.ONE, comb, desc)
            }
        }
        return candidates.minByOrNull {
            when {
                it.combined.isUnivariateInX() || it.combined.isUnivariateInY() -> it.combined.totalDegree()
                else -> 100 + it.combined.totalDegree()
            }
        }
    }

    private fun formatEliminationDescription(ratio: Frac): String {
        return when {
            ratio.isOne -> "Сложим первое и второе уравнения почленно:"
            ratio.isMinusOne -> "Вычтем первое уравнение из второго:"
            ratio.signum > 0 -> "Умножим первое уравнение на ${ratio.format()} и сложим со вторым:"
            else -> "Умножим первое уравнение на ${ratio.abs().format()} и вычтем из второго:"
        }
    }

    private fun factorHomogeneousQuadratic(p: Poly2): List<Expr>? {
        if (p.terms.isEmpty()) return null
        if (!p.terms.keys.all { it.totalDeg == 2 }) return null
        val a = p.coeff(2, 0)
        val b = p.coeff(1, 1)
        val c = p.coeff(0, 2)
        if (a.isZero || c.isZero) return null
        // a*x^2 + b*x*y + c*y^2 = 0
        val disc = b * b - Frac.of(4L) * a * c
        if (disc.signum < 0) return null
        val sq = exactSqrt(disc)
        if (sq !is ExactVal.Rational) return null
        val r1 = (-b - sq.frac) / (Frac.of(2L) * a) // x = r1 * y => x - r1*y = 0
        val r2 = (-b + sq.frac) / (Frac.of(2L) * a)
        val e1 = Expr.Sub(Expr.Var("x"), Expr.Mul(Expr.Num(r1), Expr.Var("y")))
        val e2 = Expr.Sub(Expr.Var("x"), Expr.Mul(Expr.Num(r2), Expr.Var("y")))
        return if (r1 == r2) listOf(e1) else listOf(e1, e2)
    }

    private fun trySolveSymmetric(p1: Poly2, p2: Poly2, startIdx: Int): CoreResult? {
        val uv1 = convertSymmetricToUV(p1) ?: return null
        val uv2 = convertSymmetricToUV(p2) ?: return null
        if (uv1.totalDegree() > 2 || uv2.totalDegree() > 2) return null

        val steps = mutableListOf<SolutionStep>()
        var idx = startIdx
        steps += SolutionStep(
            index = idx++,
            title = "Введём симметрическую замену",
            blocks = listOf(
                MathBlock.Equations(listOf("Пусть u = x + y,  v = x·y")),
                MathBlock.SystemBrace(
                    listOf(
                        formatAsUV(uv1),
                        formatAsUV(uv2)
                    )
                )
            ),
            explanation = "Оба уравнения не меняются при перестановке x и y (симметрическая система). Используем тождества x² + y² = u² − 2v, x²y + xy² = u·v."
        )

        val uvCore = try {
            solveCorePolys(uv1, uv2, idx, branchLabel = "Для (u; v): ")
        } catch (_: Exception) {
            return null
        }

        // Map steps replacing x->u, y->v labels nicely
        val mappedSteps = uvCore.steps.map { st ->
            st.copy(
                title = st.title.replace(" x ", " u ").replace(" y ", " v "),
                blocks = st.blocks.map { mb ->
                    when (mb) {
                        is MathBlock.Equations -> MathBlock.Equations(mb.lines.map { replaceXYtoUV(it) })
                        is MathBlock.SystemBrace -> MathBlock.SystemBrace(mb.lines.map { replaceXYtoUV(it) })
                        else -> mb
                    }
                }
            )
        }
        steps += mappedSteps
        idx += mappedSteps.size

        val allPairs = mutableListOf<SolutionPair>()
        val vietaLines = mutableListOf<String>()
        for (uvPair in uvCore.candidates) {
            val u = uvPair.x
            val v = uvPair.y
            if (u is ExactVal.Rational && v is ExactVal.Rational) {
                val qRes = solveUnivariate(listOf(v.frac, -u.frac, Frac.ONE), "t")
                vietaLines += "При u = ${u.format()}, v = ${v.format()}:  t² − ${u.frac.formatInParensIfNeg()}t + ${v.frac.formatInParensIfNeg()} = 0"
                if (qRes.roots.isEmpty()) {
                    vietaLines += "   → действительных корней нет (D < 0)"
                } else if (qRes.roots.size == 1) {
                    val r = qRes.roots[0]
                    val p = SolutionPair(r, r)
                    allPairs += p
                    vietaLines += "   → x = y = ${r.format()}  ⇒  ${p.format()}"
                } else {
                    val r1 = qRes.roots[0]
                    val r2 = qRes.roots[1]
                    val p1Pair = SolutionPair(r1, r2)
                    val p2Pair = SolutionPair(r2, r1)
                    allPairs += p1Pair
                    allPairs += p2Pair
                    vietaLines += "   → ${p1Pair.format()} и ${p2Pair.format()}"
                }
            }
        }
        steps += SolutionStep(
            index = idx,
            title = "Вернёмся к переменным x и y (по обратной теореме Виета)",
            blocks = listOf(MathBlock.Equations(vietaLines)),
            explanation = "Поскольку x + y = u и x·y = v, числа x и y являются корнями квадратного уравнения t² − ut + v = 0."
        )
        return CoreResult("Симметрическая замена", steps, allPairs)
    }

    private fun replaceXYtoUV(s: String): String =
        s.replace("x", "u").replace("y", "v")

    private fun formatAsUV(p: Poly2): String = replaceXYtoUV(p.formatEquation())

    private fun convertSymmetricToUV(p: Poly2): Poly2? {
        // Decompose symmetric Poly2 greedily using S_k = x^k + y^k and v = xy
        var rem = p
        var res = Poly2.ZERO
        var guard = 0
        while (!rem.isZero && guard++ < 50) {
            val top = rem.terms.entries.sortedBy { it.key }.first()
            val m = top.key
            val c = top.value
            val minPow = minOf(m.px, m.py)
            val diff = abs(m.px - m.py)
            // term is c * (xy)^minPow * (x^diff + y^diff) (or just c*(xy)^minPow if diff==0)
            val uvMonomial = Poly2.X.pow(0) // u is X, v is Y inside uv-poly
            val vPow = Poly2.Y.pow(minPow)
            val sk = when (diff) {
                0 -> Poly2.ONE
                1 -> Poly2.X
                2 -> Poly2.X.pow(2) - Poly2.Y.scale(Frac.of(2L))
                3 -> Poly2.X.pow(3) - (Poly2.X * Poly2.Y).scale(Frac.of(3L))
                4 -> Poly2.X.pow(4) - (Poly2.X.pow(2) * Poly2.Y).scale(Frac.of(4L)) + Poly2.Y.pow(2).scale(Frac.of(2L))
                else -> return null
            }
            val origSub = if (diff == 0) {
                Poly2(mapOf(Monomial(minPow, minPow) to c))
            } else {
                Poly2(
                    mapOf(
                        Monomial(minPow + diff, minPow) to c,
                        Monomial(minPow, minPow + diff) to c
                    )
                )
            }
            rem -= origSub
            res += Poly2.constant(c) * vPow * sk
        }
        return if (rem.isZero) res.normalizeSignAndDenom() else null
    }

    private fun extractLinearCoeffPoly(p: Poly2, forX: Boolean): Poly2 =
        if (forX) extractDegX(p, 1) else extractDegY(p, 1)

    private fun extractLinearRestPoly(p: Poly2, forX: Boolean): Poly2 =
        if (forX) extractDegX(p, 0) else extractDegY(p, 0)

    private fun substituteXWithPoly(target: Poly2, exprX: Poly2): Poly2 {
        var acc = Poly2.ZERO
        for ((m, c) in target.terms) {
            acc += Poly2.constant(c) * exprX.pow(m.px) * Poly2.Y.pow(m.py)
        }
        return acc
    }

    private fun substituteYWithPoly(target: Poly2, exprY: Poly2): Poly2 {
        var acc = Poly2.ZERO
        for ((m, c) in target.terms) {
            acc += Poly2.constant(c) * Poly2.X.pow(m.px) * exprY.pow(m.py)
        }
        return acc
    }

    private fun substituteXWithExact(target: Poly2, xVal: ExactVal): Poly2? {
        if (xVal !is ExactVal.Rational) return null
        return substituteXWithPoly(target, Poly2.constant(xVal.frac))
    }

    private fun substituteYWithExact(target: Poly2, yVal: ExactVal): Poly2? {
        if (yVal !is ExactVal.Rational) return null
        return substituteYWithPoly(target, Poly2.constant(yVal.frac))
    }

    private fun solveOtherPolyForExact(target: Poly2, fixedVal: ExactVal, fixedIsX: Boolean): List<SolutionPair> {
        if (fixedVal is ExactVal.Rational) {
            val sub = if (fixedIsX) substituteXWithExact(target, fixedVal)!! else substituteYWithExact(target, fixedVal)!!
            val coeffs = if (fixedIsX) sub.toPoly1InY() else sub.toPoly1InX()
            val roots = solveUnivariate(coeffs, if (fixedIsX) "y" else "x").roots
            return roots.map { r -> if (fixedIsX) SolutionPair(fixedVal, r) else SolutionPair(r, fixedVal) }
        }
        // Handle exact QuadSurd when degree in other variable is 1 or 2
        val degOther = if (fixedIsX) target.degreeY() else target.degreeX()
        if (degOther == 1) {
            val aP = extractLinearCoeffPoly(target, !fixedIsX)
            val bP = extractLinearRestPoly(target, !fixedIsX)
            val aVal = if (fixedIsX) aP.evaluate(fixedVal, ExactVal.Rational(Frac.ZERO)) else aP.evaluate(ExactVal.Rational(Frac.ZERO), fixedVal)
            val bVal = if (fixedIsX) bP.evaluate(fixedVal, ExactVal.Rational(Frac.ZERO)) else bP.evaluate(ExactVal.Rational(Frac.ZERO), fixedVal)
            if (aVal.isZero) return emptyList()
            val otherVal = (-bVal) / aVal
            return listOf(if (fixedIsX) SolutionPair(fixedVal, otherVal) else SolutionPair(otherVal, fixedVal))
        }
        if (degOther == 2) {
            val aP = if (fixedIsX) extractDegY(target, 2) else extractDegX(target, 2)
            val bP = if (fixedIsX) extractDegY(target, 1) else extractDegX(target, 1)
            val cP = if (fixedIsX) extractDegY(target, 0) else extractDegX(target, 0)
            val a = (if (fixedIsX) aP.evaluate(fixedVal, ExactVal.Rational(Frac.ZERO)) else aP.evaluate(ExactVal.Rational(Frac.ZERO), fixedVal)).toDouble()
            val b = (if (fixedIsX) bP.evaluate(fixedVal, ExactVal.Rational(Frac.ZERO)) else bP.evaluate(ExactVal.Rational(Frac.ZERO), fixedVal)).toDouble()
            val c = (if (fixedIsX) cP.evaluate(fixedVal, ExactVal.Rational(Frac.ZERO)) else cP.evaluate(ExactVal.Rational(Frac.ZERO), fixedVal)).toDouble()
            if (abs(a) < 1e-10) {
                if (abs(b) < 1e-10) return emptyList()
                val o = ExactVal.Approx(-c / b)
                return listOf(if (fixedIsX) SolutionPair(fixedVal, o) else SolutionPair(o, fixedVal))
            }
            val disc = b * b - 4 * a * c
            if (disc < -1e-9) return emptyList()
            if (abs(disc) < 1e-9) {
                val o = ExactVal.Approx(-b / (2 * a))
                return listOf(if (fixedIsX) SolutionPair(fixedVal, o) else SolutionPair(o, fixedVal))
            }
            val sq = kotlin.math.sqrt(disc)
            val o1 = ExactVal.Approx((-b - sq) / (2 * a))
            val o2 = ExactVal.Approx((-b + sq) / (2 * a))
            return listOf(o1, o2).map { o -> if (fixedIsX) SolutionPair(fixedVal, o) else SolutionPair(o, fixedVal) }
        }
        return emptyList()
    }

    private fun buildFinalSolution(
        eq1: ParsedEquation,
        eq2: ParsedEquation,
        eq1Disp: String,
        eq2Disp: String,
        methodName: String,
        domains: List<DomainCondition>,
        steps: MutableList<SolutionStep>,
        rawCandidates: List<SolutionPair>,
        isInfinite: Boolean = false
    ): SystemSolution {
        // Deduplicate candidates
        val uniqueCandidates = mutableListOf<SolutionPair>()
        for (c in rawCandidates.sorted()) {
            if (uniqueCandidates.none { it.x.approxEquals(c.x) && it.y.approxEquals(c.y) }) {
                uniqueCandidates += c
            }
        }

        val accepted = mutableListOf<SolutionPair>()
        val rejected = mutableListOf<Pair<SolutionPair, String>>()
        val verifications = mutableListOf<VerificationCheck>()

        for (pair in uniqueCandidates) {
            val failedDom = domains.firstOrNull { !it.check(pair.x, pair.y) }
            if (failedDom != null) {
                rejected += pair to "Не подходит по ОДЗ (${failedDom.description})"
                continue
            }
            // Verify against original ASTs
            val l1 = evaluateExprExact(eq1.lhsExpr, pair.x, pair.y)
            val r1 = evaluateExprExact(eq1.rhsExpr, pair.x, pair.y)
            val l2 = evaluateExprExact(eq2.lhsExpr, pair.x, pair.y)
            val r2 = evaluateExprExact(eq2.rhsExpr, pair.x, pair.y)
            if (l1 == null || r1 == null || l2 == null || r2 == null) {
                rejected += pair to "Выражение не определено при этих значениях"
                continue
            }
            val eq1Ok = l1.approxEquals(r1, 1e-5)
            val eq2Ok = l2.approxEquals(r2, 1e-5)
            if (!eq1Ok || !eq2Ok) {
                rejected += pair to "Посторонний корень (не обращает уравнение в верное равенство)"
                continue
            }
            accepted += pair
            verifications += VerificationCheck(
                pair = pair,
                eq1LeftVal = l1.format(),
                eq1RightVal = r1.format(),
                eq2LeftVal = l2.format(),
                eq2RightVal = r2.format(),
                satisfied = true
            )
        }

        if (rejected.isNotEmpty()) {
            steps += SolutionStep(
                index = steps.size + 1,
                title = "Отбор корней с учётом ОДЗ",
                blocks = listOf(
                    MathBlock.Equations(rejected.map { (p, reason) -> "${p.format()} — $reason" })
                ),
                explanation = "Обязательно проверяем каждый найденный корень на соответствие ОДЗ (особенно в дробях и корнях), чтобы исключить посторонние решения.",
                isWarning = true
            )
        }

        val answerSummary = when {
            isInfinite -> "Бесконечно много решений"
            accepted.isEmpty() -> "Решений нет"
            else -> accepted.joinToString("; ") { it.format() }
        }

        val copyable = buildCopyableText(eq1Disp, eq2Disp, methodName, steps, answerSummary)

        return SystemSolution(
            eq1Raw = eq1.rawText,
            eq2Raw = eq2.rawText,
            eq1Display = eq1Disp,
            eq2Display = eq2Disp,
            methodName = methodName,
            domainConditions = domains.map { it.description },
            steps = steps,
            answers = accepted,
            rejectedAnswers = rejected,
            verifications = verifications,
            answerSummary = answerSummary,
            isInfinite = isInfinite,
            copyableText = copyable
        )
    }

    private fun buildCopyableText(
        eq1: String,
        eq2: String,
        methodName: String,
        steps: List<SolutionStep>,
        answer: String
    ): String = buildString {
        appendLine("Система уравнений (ОГЭ №20):")
        appendLine("{ $eq1")
        appendLine("{ $eq2")
        appendLine()
        appendLine("Метод: $methodName")
        appendLine()
        for (s in steps) {
            appendLine("${s.index}. ${s.title}")
            for (b in s.blocks) {
                when (b) {
                    is MathBlock.SystemBrace -> b.lines.forEach { appendLine("  { $it") }
                    is MathBlock.CollectionBracket -> b.lines.forEach { appendLine("  [ $it") }
                    is MathBlock.SplitBranches -> b.branches.forEachIndexed { idx, br ->
                        appendLine("  Случай ${idx + 1}:")
                        br.forEach { appendLine("    { $it") }
                    }
                    is MathBlock.Equations -> b.lines.forEach { appendLine("  $it") }
                    is MathBlock.HighlightFormula -> appendLine("  ${b.formula}")
                }
            }
            appendLine()
        }
        append("Ответ: $answer.")
    }
}
