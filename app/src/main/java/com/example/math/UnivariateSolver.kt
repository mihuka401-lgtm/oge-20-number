package com.example.math

import java.math.BigInteger
import kotlin.math.abs

data class UnivariateResult(
    val roots: List<ExactVal>,
    val lines: List<String>,
    val explanation: String
)

/** Formats univariate polynomial a_n * v^n + ... + a_0 = 0 */
fun formatPoly1(coeffs: List<Frac>, varName: String): String {
    val sb = StringBuilder()
    var first = true
    for (p in coeffs.indices.reversed()) {
        val c = coeffs[p]
        if (c.isZero) continue
        val neg = c.signum < 0
        val absC = c.abs()
        val varPart = when (p) {
            0 -> ""
            1 -> varName
            else -> "$varName${toSuperscript(p)}"
        }
        val term = when {
            varPart.isEmpty() -> absC.format()
            absC.isOne -> varPart
            absC.isInteger -> "${absC.num}$varPart"
            else -> "${absC.format()}·$varPart"
        }
        if (first) {
            if (neg) sb.append("-")
            sb.append(term)
            first = false
        } else {
            sb.append(if (neg) " − " else " + ")
            sb.append(term)
        }
    }
    if (first) sb.append("0")
    sb.append(" = 0")
    return sb.toString()
}

private fun normalizePoly1(raw: List<Frac>): List<Frac> {
    val trimmed = raw.dropLastWhile { it.isZero }
    if (trimmed.isEmpty()) return emptyList()
    // Multiply by LCM of denominators, divide by GCD of numerators, make leading coeff positive
    var lcmDen = BigInteger.ONE
    for (c in trimmed) {
        if (!c.isZero) lcmDen = (lcmDen * c.den) / lcmDen.gcd(c.den)
    }
    var gcdNum = BigInteger.ZERO
    for (c in trimmed) {
        if (!c.isZero) {
            val s = (c.num * (lcmDen / c.den)).abs()
            gcdNum = if (gcdNum == BigInteger.ZERO) s else gcdNum.gcd(s)
        }
    }
    val sign = if (trimmed.last().signum < 0) Frac.MINUS_ONE else Frac.ONE
    val factor = if (gcdNum > BigInteger.ZERO) Frac.of(lcmDen, gcdNum) * sign else sign
    return trimmed.map { it * factor }
}

fun solveUnivariate(rawCoeffs: List<Frac>, varName: String): UnivariateResult {
    val coeffs = normalizePoly1(rawCoeffs)
    if (coeffs.isEmpty()) {
        return UnivariateResult(
            roots = emptyList(),
            lines = listOf("0 = 0 (тождество)"),
            explanation = "Уравнение обращается в верное числовое равенство при любом $varName."
        )
    }
    val deg = coeffs.size - 1
    if (deg == 0) {
        return UnivariateResult(
            roots = emptyList(),
            lines = listOf("${coeffs[0].format()} = 0 — решений нет"),
            explanation = "Получили неверное равенство, значит корней нет."
        )
    }
    if (deg == 1) {
        val b = coeffs[0]
        val a = coeffs[1]
        val root = ExactVal.Rational(-b / a)
        val lines = mutableListOf(formatPoly1(coeffs, varName))
        if (!a.isOne || !b.isZero) {
            val rhs = -b
            if (!a.isOne) lines += "${if (a.isOne) "" else a.format()}$varName = ${rhs.format()}"
            lines += "$varName = ${root.format()}"
        }
        return UnivariateResult(
            roots = listOf(root),
            lines = lines,
            explanation = "Линейное уравнение решается переносом свободного члена и делением на коэффициент при $varName."
        )
    }
    if (deg == 2) {
        return solveQuadratic(coeffs[2], coeffs[1], coeffs[0], varName)
    }
    // Biquadratic: a*x^4 + b*x^2 + c = 0
    if (deg == 4 && coeffs[1].isZero && coeffs[3].isZero) {
        return solveBiquadratic(coeffs[4], coeffs[2], coeffs[0], varName)
    }
    // Factor out common x^k if constant term is 0
    val firstNonZero = coeffs.indexOfFirst { !it.isZero }
    if (firstNonZero > 0) {
        val sub = coeffs.subList(firstNonZero, coeffs.size)
        val subRes = solveUnivariate(sub, varName)
        val zeroRoot = ExactVal.Rational(Frac.ZERO)
        val allRoots = (listOf(zeroRoot) + subRes.roots).distinctBy { it.format() }.sorted()
        val lines = mutableListOf(
            formatPoly1(coeffs, varName),
            "Вынесем общий множитель $varName${if (firstNonZero > 1) toSuperscript(firstNonZero) else ""}:",
            "$varName = 0   или   ${formatPoly1(sub, varName)}"
        )
        lines += subRes.lines.drop(1)
        return UnivariateResult(
            roots = allRoots,
            lines = lines,
            explanation = "Выносим $varName за скобки и приравниваем каждый множитель к нулю."
        )
    }
    // Try rational root theorem for degree 3 or 4
    if (deg in 3..4) {
        val ratRoot = findRationalRoot(coeffs)
        if (ratRoot != null) {
            val quotient = divideByLinear(coeffs, ratRoot)
            val subRes = solveUnivariate(quotient, varName)
            val rVal = ExactVal.Rational(ratRoot)
            val allRoots = (listOf(rVal) + subRes.roots).distinctBy { it.format() }.sorted()
            val factorStr = if (ratRoot.signum >= 0) "($varName − ${ratRoot.format()})" else "($varName + ${ratRoot.abs().format()})"
            val qStr = formatPoly1(quotient, varName).removeSuffix(" = 0")
            val lines = mutableListOf(
                formatPoly1(coeffs, varName),
                "Подбором находим корень $varName₁ = ${ratRoot.format()} и раскладываем на множители:",
                "$factorStr($qStr) = 0",
                "$varName = ${ratRoot.format()}   или   ${formatPoly1(quotient, varName)}"
            )
            lines += subRes.lines.drop(1)
            return UnivariateResult(
                roots = allRoots,
                lines = lines,
                explanation = "Находим первый рациональный корень, делим многочлен на $factorStr и решаем оставшееся уравнение."
            )
        }
        // Fallback numerical real roots if irreducible cubic/quartic
        val approxRoots = findRealRootsNumerical(coeffs)
        val lines = mutableListOf(formatPoly1(coeffs, varName))
        if (approxRoots.isEmpty()) {
            lines += "Действительных корней нет"
        } else {
            approxRoots.forEachIndexed { idx, r ->
                lines += "$varName${subscript(idx + 1)} ≈ ${r.format()}"
            }
        }
        return UnivariateResult(
            roots = approxRoots,
            lines = lines,
            explanation = "Находим действительные корни уравнения численным методом уточнения."
        )
    }
    val approxRoots = findRealRootsNumerical(coeffs)
    return UnivariateResult(
        roots = approxRoots,
        lines = listOf(formatPoly1(coeffs, varName)) + approxRoots.mapIndexed { i, r -> "$varName${subscript(i + 1)} ≈ ${r.format()}" },
        explanation = "Решаем уравнение высокой степени."
    )
}

private fun solveQuadratic(a: Frac, b: Frac, c: Frac, varName: String): UnivariateResult {
    val lines = mutableListOf(formatPoly1(listOf(c, b, a), varName))
    // Incomplete: b == 0
    if (b.isZero) {
        val rhs = -c / a
        lines += "${varName}² = ${rhs.format()}"
        return if (rhs.signum < 0) {
            lines += "Корней нет, так как ${varName}² < 0"
            UnivariateResult(emptyList(), lines, "Квадрат числа не может быть отрицательным.")
        } else if (rhs.isZero) {
            lines += "$varName = 0"
            UnivariateResult(listOf(ExactVal.Rational(Frac.ZERO)), lines, "Единственный корень 0.")
        } else {
            val sq = exactSqrt(rhs)
            val r1 = -sq
            val r2 = sq
            lines += "$varName₁ = ${r1.format()};   $varName₂ = ${r2.format()}"
            UnivariateResult(listOf(r1, r2).sorted(), lines, "Извлекаем квадратный корень со знаками «+» и «−».")
        }
    }
    // Incomplete: c == 0
    if (c.isZero) {
        val r2 = ExactVal.Rational(-b / a)
        val inside = formatPoly1(listOf(b, a), varName).removeSuffix(" = 0")
        lines += "$varName($inside) = 0"
        lines += "$varName₁ = 0   или   $inside = 0 ⇒ $varName₂ = ${r2.format()}"
        return UnivariateResult(
            roots = listOf(ExactVal.Rational(Frac.ZERO), r2).sorted(),
            lines = lines,
            explanation = "Неполное квадратное уравнение: выносим $varName за скобки."
        )
    }
    // Full quadratic: D = b^2 - 4ac
    val d = b * b - Frac.of(4L) * a * c
    val bStr = b.formatInParensIfNeg()
    val aStr = a.formatInParensIfNeg()
    val cStr = c.formatInParensIfNeg()
    lines += "D = $bStr² − 4 · $aStr · $cStr = ${d.format()}"
    if (d.signum < 0) {
        lines += "D < 0 ⇒ действительных корней нет"
        return UnivariateResult(emptyList(), lines, "Дискриминант отрицательный, значит квадратное уравнение не имеет действительных корней.")
    }
    if (d.isZero) {
        val root = ExactVal.Rational(-b / (Frac.of(2L) * a))
        lines += "D = 0 ⇒ $varName = −(${b.format()}) / (2 · ${a.format()}) = ${root.format()}"
        return UnivariateResult(listOf(root), lines, "При D = 0 уравнение имеет один корень.")
    }
    val sqD = exactSqrt(d)
    lines += "√D = ${sqD.format()}"
    val twoA = ExactVal.Rational(Frac.of(2L) * a)
    val negB = ExactVal.Rational(-b)
    val r1 = (negB - sqD) / twoA
    val r2 = (negB + sqD) / twoA
    val sorted = listOf(r1, r2).sorted()
    lines += "$varName₁ = (${negB.format()} − ${sqD.format()}) / ${twoA.format()} = ${r1.format()}"
    lines += "$varName₂ = (${negB.format()} + ${sqD.format()}) / ${twoA.format()} = ${r2.format()}"
    return UnivariateResult(
        roots = sorted,
        lines = lines,
        explanation = "Вычисляем дискриминант D = b² − 4ac и находим два корня по формуле."
    )
}

private fun solveBiquadratic(a: Frac, b: Frac, c: Frac, varName: String): UnivariateResult {
    val lines = mutableListOf(
        formatPoly1(listOf(c, Frac.ZERO, b, Frac.ZERO, a), varName),
        "Пусть t = ${varName}², где t ≥ 0:"
    )
    val tRes = solveQuadratic(a, b, c, "t")
    lines += tRes.lines
    val roots = mutableListOf<ExactVal>()
    for (tVal in tRes.roots) {
        if (tVal.toDouble() < -1e-9) {
            lines += "t = ${tVal.format()} < 0 — не подходит (t ≥ 0)"
        } else if (tVal.isZero) {
            lines += "${varName}² = 0 ⇒ $varName = 0"
            roots += ExactVal.Rational(Frac.ZERO)
        } else if (tVal is ExactVal.Rational) {
            val sq = exactSqrt(tVal.frac)
            lines += "${varName}² = ${tVal.format()} ⇒ $varName = ±${sq.format()}"
            roots += -sq
            roots += sq
        } else {
            val r = ExactVal.Approx(kotlin.math.sqrt(tVal.toDouble()))
            lines += "${varName}² = ${tVal.format()} ⇒ $varName ≈ ±${r.format()}"
            roots += -r
            roots += r
        }
    }
    return UnivariateResult(
        roots = roots.distinctBy { it.format() }.sorted(),
        lines = lines,
        explanation = "Биквадратное уравнение сводим к квадратному заменой t = ${varName}² (t ≥ 0), затем возвращаемся к $varName."
    )
}

private fun findRationalRoot(coeffs: List<Frac>): Frac? {
    // Expect integer coeffs after normalizePoly1
    if (coeffs.any { !it.isInteger }) return null
    val c0 = coeffs.first().num.abs()
    val cn = coeffs.last().num.abs()
    val pDivs = smallDivisors(c0)
    val qDivs = smallDivisors(cn)
    for (p in pDivs) {
        for (q in qDivs) {
            val pos = Frac.of(p, q)
            if (evalPoly1Frac(coeffs, pos).isZero) return pos
            val neg = -pos
            if (evalPoly1Frac(coeffs, neg).isZero) return neg
        }
    }
    return null
}

private fun smallDivisors(n: BigInteger): List<BigInteger> {
    if (n == BigInteger.ZERO) return listOf(BigInteger.ONE)
    val v = n.toLongOrNull() ?: return listOf(BigInteger.ONE, n)
    val res = mutableListOf<BigInteger>()
    var d = 1L
    while (d * d <= v && res.size < 64) {
        if (v % d == 0L) {
            res += BigInteger.valueOf(d)
            if (d * d != v) res += BigInteger.valueOf(v / d)
        }
        d++
    }
    return res.sorted()
}

private fun BigInteger.toLongOrNull(): Long? =
    if (this.bitLength() < 63) this.toLong() else null

private fun evalPoly1Frac(coeffs: List<Frac>, x: Frac): Frac {
    var acc = Frac.ZERO
    for (i in coeffs.indices.reversed()) {
        acc = acc * x + coeffs[i]
    }
    return acc
}

private fun divideByLinear(coeffs: List<Frac>, root: Frac): List<Frac> {
    val n = coeffs.size - 1
    val q = MutableList(n) { Frac.ZERO }
    var carry = coeffs[n]
    q[n - 1] = carry
    for (i in n - 1 downTo 1) {
        carry = coeffs[i] + carry * root
        q[i - 1] = carry
    }
    return q
}

private fun findRealRootsNumerical(coeffs: List<Frac>): List<ExactVal> {
    val dCoeffs = coeffs.map { it.toDouble() }
    val deg = dCoeffs.size - 1
    if (deg <= 0) return emptyList()
    fun eval(x: Double): Double {
        var acc = 0.0
        for (i in deg downTo 0) acc = acc * x + dCoeffs[i]
        return acc
    }
    val maxC = dCoeffs.dropLast(1).maxOfOrNull { abs(it) } ?: 1.0
    val bound = (1.0 + maxC / abs(dCoeffs.last())).coerceAtMost(200.0)
    val steps = 800
    val step = (2.0 * bound) / steps
    val roots = mutableListOf<Double>()
    var x0 = -bound
    var y0 = eval(x0)
    for (i in 1..steps) {
        val x1 = -bound + i * step
        val y1 = eval(x1)
        if (abs(y0) < 1e-11) {
            if (roots.none { abs(it - x0) < 1e-5 }) roots += x0
        } else if (y0 * y1 < 0) {
            var lo = x0
            var hi = x1
            var flo = y0
            repeat(60) {
                val mid = 0.5 * (lo + hi)
                val fmid = eval(mid)
                if (flo * fmid <= 0) {
                    hi = mid
                } else {
                    lo = mid
                    flo = fmid
                }
            }
            val r = 0.5 * (lo + hi)
            if (roots.none { abs(it - r) < 1e-5 }) roots += r
        }
        x0 = x1
        y0 = y1
    }
    return roots.map { ExactVal.Approx(it) }
}

fun subscript(n: Int): String = n.toString().map {
    when (it) {
        '0' -> '₀'
        '1' -> '₁'
        '2' -> '₂'
        '3' -> '₃'
        '4' -> '₄'
        '5' -> '₅'
        '6' -> '₆'
        '7' -> '₇'
        '8' -> '₈'
        '9' -> '₉'
        else -> it
    }
}.joinToString("")
