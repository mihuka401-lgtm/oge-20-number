package com.example.math

import java.math.BigInteger
import kotlin.math.abs

sealed interface Expr {
    data class Num(val value: Frac) : Expr
    data class Var(val name: String) : Expr
    data class Neg(val inner: Expr) : Expr
    data class Add(val left: Expr, val right: Expr) : Expr
    data class Sub(val left: Expr, val right: Expr) : Expr
    data class Mul(val left: Expr, val right: Expr) : Expr
    data class Div(val left: Expr, val right: Expr) : Expr
    data class Pow(val base: Expr, val exp: Int) : Expr
    data class Sqrt(val inner: Expr) : Expr
}

data class Monomial(val px: Int, val py: Int) : Comparable<Monomial> {
    val totalDeg: Int get() = px + py
    override fun compareTo(other: Monomial): Int {
        if (totalDeg != other.totalDeg) return other.totalDeg.compareTo(totalDeg)
        if (px != other.px) return other.px.compareTo(px)
        return other.py.compareTo(py)
    }
}

data class Poly2(val terms: Map<Monomial, Frac>) {
    val isZero: Boolean get() = terms.isEmpty()

    val isConstant: Boolean get() = terms.keys.all { it.px == 0 && it.py == 0 }

    fun constantTerm(): Frac = terms[Monomial(0, 0)] ?: Frac.ZERO

    fun coeff(px: Int, py: Int): Frac = terms[Monomial(px, py)] ?: Frac.ZERO

    fun degreeX(): Int = terms.keys.maxOfOrNull { it.px } ?: 0
    fun degreeY(): Int = terms.keys.maxOfOrNull { it.py } ?: 0
    fun totalDegree(): Int = terms.keys.maxOfOrNull { it.totalDeg } ?: 0

    fun isUnivariateInX(): Boolean = terms.keys.all { it.py == 0 }
    fun isUnivariateInY(): Boolean = terms.keys.all { it.px == 0 }

    fun isSymmetric(): Boolean = terms.all { (m, c) -> coeff(m.py, m.px) == c }

    operator fun plus(other: Poly2): Poly2 {
        val map = terms.toMutableMap()
        for ((m, c) in other.terms) {
            val sum = (map[m] ?: Frac.ZERO) + c
            if (sum.isZero) map.remove(m) else map[m] = sum
        }
        return Poly2(map)
    }

    operator fun minus(other: Poly2): Poly2 = this + other.scale(Frac.MINUS_ONE)

    operator fun unaryMinus(): Poly2 = scale(Frac.MINUS_ONE)

    fun scale(k: Frac): Poly2 {
        if (k.isZero) return ZERO
        return Poly2(terms.mapValues { (_, c) -> c * k }.filterValues { !it.isZero })
    }

    operator fun times(other: Poly2): Poly2 {
        if (isZero || other.isZero) return ZERO
        val map = HashMap<Monomial, Frac>()
        for ((m1, c1) in terms) {
            for ((m2, c2) in other.terms) {
                val m = Monomial(m1.px + m2.px, m1.py + m2.py)
                val next = (map[m] ?: Frac.ZERO) + (c1 * c2)
                if (next.isZero) map.remove(m) else map[m] = next
            }
        }
        return Poly2(map)
    }

    fun pow(exp: Int): Poly2 {
        require(exp >= 0 && exp <= 10) { "Степень должна быть от 0 до 10" }
        var res = ONE
        repeat(exp) { res *= this }
        return res
    }

    fun normalizeSignAndDenom(): Poly2 {
        if (isZero) return ZERO
        val sorted = terms.entries.sortedBy { it.key }
        // Multiply by LCM of denominators, make leading coeff positive
        var lcmDen = BigInteger.ONE
        for ((_, c) in sorted) {
            lcmDen = (lcmDen * c.den) / lcmDen.gcd(c.den)
        }
        var gcdNum = BigInteger.ZERO
        for ((_, c) in sorted) {
            val scaled = (c.num * (lcmDen / c.den)).abs()
            gcdNum = if (gcdNum == BigInteger.ZERO) scaled else gcdNum.gcd(scaled)
        }
        val sign = if (sorted.first().value.signum < 0) Frac.MINUS_ONE else Frac.ONE
        val factor = if (gcdNum > BigInteger.ZERO) Frac.of(lcmDen, gcdNum) * sign else sign
        return scale(factor)
    }

    fun withoutConstant(): Poly2 = Poly2(terms.filterKeys { it.px != 0 || it.py != 0 })

    fun evaluate(x: ExactVal, y: ExactVal): ExactVal {
        var acc: ExactVal = ExactVal.Rational(Frac.ZERO)
        for ((m, c) in terms) {
            val term = ExactVal.Rational(c) * x.pow(m.px) * y.pow(m.py)
            acc = acc + term
        }
        return acc
    }

    fun evaluateDouble(x: Double, y: Double): Double {
        var acc = 0.0
        for ((m, c) in terms) {
            var p = c.toDouble()
            repeat(m.px) { p *= x }
            repeat(m.py) { p *= y }
            acc += p
        }
        return acc
    }

    fun toPoly1InX(): List<Frac> {
        val deg = degreeX()
        return (0..deg).map { p -> coeff(p, 0) }
    }

    fun toPoly1InY(): List<Frac> {
        val deg = degreeY()
        return (0..deg).map { p -> coeff(0, p) }
    }

    /** Formats polynomial as expression string, e.g. "x² + 2xy − 3" */
    fun formatExpr(): String {
        if (isZero) return "0"
        val sorted = terms.entries.sortedBy { it.key }
        val sb = StringBuilder()
        sorted.forEachIndexed { idx, (m, c) ->
            val neg = c.signum < 0
            val absC = c.abs()
            val varStr = formatMonomialVars(m.px, m.py)
            val termStr = when {
                varStr.isEmpty() -> absC.format()
                absC.isOne -> varStr
                absC.isInteger -> "${absC.num}$varStr"
                else -> "${absC.format()}·$varStr"
            }
            if (idx == 0) {
                if (neg) sb.append("-")
                sb.append(termStr)
            } else {
                sb.append(if (neg) " − " else " + ")
                sb.append(termStr)
            }
        }
        return sb.toString()
    }

    /** Formats as "LHS = RHS" moving constant to RHS when clean */
    fun formatEquation(moveConstantToRight: Boolean = true): String {
        if (isZero) return "0 = 0"
        val constTerm = constantTerm()
        if (!moveConstantToRight || constTerm.isZero || terms.size <= 1) {
            return "${formatExpr()} = 0"
        }
        val lhs = withoutConstant()
        val rhs = -constTerm
        return "${lhs.formatExpr()} = ${rhs.format()}"
    }

    companion object {
        val ZERO = Poly2(emptyMap())
        val ONE = Poly2(mapOf(Monomial(0, 0) to Frac.ONE))
        val X = Poly2(mapOf(Monomial(1, 0) to Frac.ONE))
        val Y = Poly2(mapOf(Monomial(0, 1) to Frac.ONE))

        fun constant(c: Frac): Poly2 =
            if (c.isZero) ZERO else Poly2(mapOf(Monomial(0, 0) to c))
    }
}

fun formatMonomialVars(px: Int, py: Int): String {
    val sb = StringBuilder()
    if (px > 0) {
        sb.append("x")
        if (px > 1) sb.append(toSuperscript(px))
    }
    if (py > 0) {
        sb.append("y")
        if (py > 1) sb.append(toSuperscript(py))
    }
    return sb.toString()
}

fun toSuperscript(n: Int): String = n.toString().map {
    when (it) {
        '0' -> '⁰'
        '1' -> '¹'
        '2' -> '²'
        '3' -> '³'
        '4' -> '⁴'
        '5' -> '⁵'
        '6' -> '⁶'
        '7' -> '⁷'
        '8' -> '⁸'
        '9' -> '⁹'
        else -> it
    }
}.joinToString("")

// Rational function representation: Num / Den
data class RatPoly(val num: Poly2, val den: Poly2)

sealed interface DomainCondition {
    val description: String
    fun check(x: ExactVal, y: ExactVal): Boolean

    data class NonZero(val exprLabel: String, val poly: Poly2) : DomainCondition {
        override val description: String get() = "$exprLabel ≠ 0"
        override fun check(x: ExactVal, y: ExactVal): Boolean {
            val v = poly.evaluate(x, y)
            return kotlin.math.abs(v.toDouble()) > 1e-8
        }
    }

    data class NonNegative(val exprLabel: String, val poly: Poly2) : DomainCondition {
        override val description: String get() = "$exprLabel ≥ 0"
        override fun check(x: ExactVal, y: ExactVal): Boolean {
            val v = poly.evaluate(x, y)
            return v.toDouble() >= -1e-8
        }
    }
}

data class ParsedEquation(
    val rawText: String,
    val lhsExpr: Expr,
    val rhsExpr: Expr,
    val poly: Poly2,
    val domainConditions: List<DomainCondition>,
    val zeroProductBranches: List<Expr>?
)

private enum class TokType { NUM, VAR, SQRT, PLUS, MINUS, MUL, DIV, POW, LPAREN, RPAREN }
private data class Tok(val type: TokType, val text: String)

fun normalizeMathInput(raw: String): String {
    return raw.trim()
        .replace('−', '-')
        .replace('–', '-')
        .replace('×', '*')
        .replace('·', '*')
        .replace('÷', '/')
        .replace(':', '/')
        .replace("²", "^2")
        .replace("³", "^3")
        .replace("⁴", "^4")
        .replace("√", "sqrt")
        .replace('х', 'x') // Russian Cyrillic х -> Latin x!
        .replace('Х', 'x')
        .replace('у', 'y') // Russian Cyrillic у -> Latin y!
        .replace('У', 'y')
        .replace('X', 'x')
        .replace('Y', 'y')
        .replace(',', '.')
}

fun formatEquationDisplay(raw: String): String {
    return raw.trim()
        .replace("*", "·")
        .replace("^2", "²")
        .replace("^3", "³")
        .replace("^4", "⁴")
        .replace("sqrt", "√")
}

private fun tokenize(input: String): List<Tok> {
    val s = normalizeMathInput(input)
    val raw = mutableListOf<Tok>()
    var i = 0
    while (i < s.length) {
        val ch = s[i]
        when {
            ch.isWhitespace() -> i++
            ch.isDigit() || ch == '.' -> {
                val start = i
                var dotSeen = ch == '.'
                i++
                while (i < s.length && (s[i].isDigit() || (!dotSeen && s[i] == '.'))) {
                    if (s[i] == '.') dotSeen = true
                    i++
                }
                raw += Tok(TokType.NUM, s.substring(start, i))
            }
            s.startsWith("sqrt", i, ignoreCase = true) -> {
                raw += Tok(TokType.SQRT, "sqrt")
                i += 4
            }
            ch == 'x' || ch == 'y' -> {
                raw += Tok(TokType.VAR, ch.toString())
                i++
            }
            ch == '+' -> { raw += Tok(TokType.PLUS, "+"); i++ }
            ch == '-' -> { raw += Tok(TokType.MINUS, "-"); i++ }
            ch == '*' -> { raw += Tok(TokType.MUL, "*"); i++ }
            ch == '/' -> { raw += Tok(TokType.DIV, "/"); i++ }
            ch == '^' -> { raw += Tok(TokType.POW, "^"); i++ }
            ch == '(' -> { raw += Tok(TokType.LPAREN, "("); i++ }
            ch == ')' -> { raw += Tok(TokType.RPAREN, ")"); i++ }
            else -> throw IllegalArgumentException("Неизвестный символ: «$ch»")
        }
    }
    // Insert implicit multiplication
    val result = mutableListOf<Tok>()
    for (idx in raw.indices) {
        val cur = raw[idx]
        if (idx > 0) {
            val prev = raw[idx - 1]
            val prevEndsValue = prev.type in listOf(TokType.NUM, TokType.VAR, TokType.RPAREN)
            val curStartsValue = cur.type in listOf(TokType.VAR, TokType.LPAREN, TokType.SQRT)
            val numAfterVarOrParen = (prev.type == TokType.RPAREN || prev.type == TokType.VAR) && cur.type == TokType.NUM
            if ((prevEndsValue && curStartsValue) || numAfterVarOrParen) {
                result += Tok(TokType.MUL, "*")
            }
        }
        result += cur
    }
    return result
}

private class Parser(private val toks: List<Tok>) {
    private var pos = 0

    fun parseAll(): Expr {
        if (toks.isEmpty()) throw IllegalArgumentException("Пустое выражение")
        val e = parseAddSub()
        if (pos < toks.size) throw IllegalArgumentException("Лишние символы около «${toks[pos].text}»")
        return e
    }

    private fun peek(): Tok? = toks.getOrNull(pos)
    private fun consume(): Tok = toks[pos++]

    private fun parseAddSub(): Expr {
        var left = parseMulDiv()
        while (peek()?.type == TokType.PLUS || peek()?.type == TokType.MINUS) {
            val op = consume()
            val right = parseMulDiv()
            left = if (op.type == TokType.PLUS) Expr.Add(left, right) else Expr.Sub(left, right)
        }
        return left
    }

    private fun parseMulDiv(): Expr {
        var left = parseUnary()
        while (peek()?.type == TokType.MUL || peek()?.type == TokType.DIV) {
            val op = consume()
            val right = parseUnary()
            left = if (op.type == TokType.MUL) Expr.Mul(left, right) else Expr.Div(left, right)
        }
        return left
    }

    private fun parseUnary(): Expr {
        return when (peek()?.type) {
            TokType.MINUS -> {
                consume()
                Expr.Neg(parseUnary())
            }
            TokType.PLUS -> {
                consume()
                parseUnary()
            }
            else -> parsePower()
        }
    }

    private fun parsePower(): Expr {
        val base = parsePrimary()
        if (peek()?.type == TokType.POW) {
            consume()
            val neg = if (peek()?.type == TokType.MINUS) { consume(); true } else false
            val numTok = peek()
            if (numTok?.type != TokType.NUM || '.' in numTok.text) {
                throw IllegalArgumentException("Показатель степени должен быть целым числом")
            }
            consume()
            val exp = numTok.text.toInt()
            if (neg || exp < 0 || exp > 10) {
                throw IllegalArgumentException("Поддерживаются целые степени от 0 до 10")
            }
            return Expr.Pow(base, exp)
        }
        return base
    }

    private fun parsePrimary(): Expr {
        val t = peek() ?: throw IllegalArgumentException("Неожиданный конец уравнения")
        return when (t.type) {
            TokType.NUM -> {
                consume()
                Expr.Num(Frac.parseDecimal(t.text))
            }
            TokType.VAR -> {
                consume()
                Expr.Var(t.text)
            }
            TokType.SQRT -> {
                consume()
                val arg = if (peek()?.type == TokType.LPAREN) {
                    consume()
                    val inner = parseAddSub()
                    if (peek()?.type != TokType.RPAREN) throw IllegalArgumentException("Не закрыта скобка после √(")
                    consume()
                    inner
                } else {
                    parsePower()
                }
                Expr.Sqrt(arg)
            }
            TokType.LPAREN -> {
                consume()
                val inner = parseAddSub()
                if (peek()?.type != TokType.RPAREN) throw IllegalArgumentException("Не закрыта круглая скобка")
                consume()
                inner
            }
            else -> throw IllegalArgumentException("Ожидалось число или переменная перед «${t.text}»")
        }
    }
}

fun parseExpr(text: String): Expr = Parser(tokenize(text)).parseAll()

fun exprContainsSqrt(e: Expr): Boolean = when (e) {
    is Expr.Sqrt -> true
    is Expr.Neg -> exprContainsSqrt(e.inner)
    is Expr.Add -> exprContainsSqrt(e.left) || exprContainsSqrt(e.right)
    is Expr.Sub -> exprContainsSqrt(e.left) || exprContainsSqrt(e.right)
    is Expr.Mul -> exprContainsSqrt(e.left) || exprContainsSqrt(e.right)
    is Expr.Div -> exprContainsSqrt(e.left) || exprContainsSqrt(e.right)
    is Expr.Pow -> exprContainsSqrt(e.base)
    else -> false
}

fun exprToRatPoly(e: Expr, domains: MutableList<DomainCondition>): RatPoly {
    return when (e) {
        is Expr.Num -> RatPoly(Poly2.constant(e.value), Poly2.ONE)
        is Expr.Var -> RatPoly(if (e.name == "x") Poly2.X else Poly2.Y, Poly2.ONE)
        is Expr.Neg -> {
            val r = exprToRatPoly(e.inner, domains)
            RatPoly(-r.num, r.den)
        }
        is Expr.Add -> {
            val a = exprToRatPoly(e.left, domains)
            val b = exprToRatPoly(e.right, domains)
            if (a.den == b.den) RatPoly(a.num + b.num, a.den)
            else RatPoly(a.num * b.den + b.num * a.den, a.den * b.den)
        }
        is Expr.Sub -> {
            val a = exprToRatPoly(e.left, domains)
            val b = exprToRatPoly(e.right, domains)
            if (a.den == b.den) RatPoly(a.num - b.num, a.den)
            else RatPoly(a.num * b.den - b.num * a.den, a.den * b.den)
        }
        is Expr.Mul -> {
            val a = exprToRatPoly(e.left, domains)
            val b = exprToRatPoly(e.right, domains)
            RatPoly(a.num * b.num, a.den * b.den)
        }
        is Expr.Div -> {
            val a = exprToRatPoly(e.left, domains)
            val b = exprToRatPoly(e.right, domains)
            if (b.num.isZero) throw IllegalArgumentException("Деление на ноль в уравнении")
            if (!b.num.isConstant) {
                domains += DomainCondition.NonZero(b.num.formatExpr(), b.num)
            }
            RatPoly(a.num * b.den, a.den * b.num)
        }
        is Expr.Pow -> {
            val a = exprToRatPoly(e.base, domains)
            if (!a.den.isConstant && e.exp > 0) {
                domains += DomainCondition.NonZero(a.den.formatExpr(), a.den)
            }
            RatPoly(a.num.pow(e.exp), a.den.pow(e.exp))
        }
        is Expr.Sqrt -> throw IllegalArgumentException("Сложное выражение с корнем: вынесите корень в одну часть уравнения")
    }
}

private fun flattenProduct(e: Expr): List<Expr> = when (e) {
    is Expr.Mul -> flattenProduct(e.left) + flattenProduct(e.right)
    is Expr.Pow -> if (e.exp >= 1) listOf(e.base) else listOf(e)
    else -> listOf(e)
}

fun parseEquation(rawEq: String): ParsedEquation {
    val parts = rawEq.split('=')
    if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
        throw IllegalArgumentException("Уравнение должно содержать ровно один знак «=»")
    }
    val lhs = parseExpr(parts[0])
    val rhs = parseExpr(parts[1])
    val domains = mutableListOf<DomainCondition>()

    // Handle √(A) = B or B = √(A) or √(A) - B = 0
    val hasSqrtL = exprContainsSqrt(lhs)
    val hasSqrtR = exprContainsSqrt(rhs)
    if (hasSqrtL || hasSqrtR) {
        val (radExpr, otherExpr) = when {
            lhs is Expr.Sqrt && !hasSqrtR -> lhs.inner to rhs
            rhs is Expr.Sqrt && !hasSqrtL -> rhs.inner to lhs
            lhs is Expr.Sub && lhs.left is Expr.Sqrt && !exprContainsSqrt(lhs.right) && !hasSqrtR ->
                lhs.left.inner to Expr.Add(rhs, lhs.right)
            lhs is Expr.Add && lhs.left is Expr.Sqrt && !exprContainsSqrt(lhs.right) && !hasSqrtR ->
                lhs.left.inner to Expr.Sub(rhs, lhs.right)
            else -> throw IllegalArgumentException("Запишите корень в виде √(...) = выражение")
        }
        val radPoly = exprToRatPoly(radExpr, domains)
        val otherPoly = exprToRatPoly(otherExpr, domains)
        if (!radPoly.den.isConstant || !otherPoly.den.isConstant) {
            throw IllegalArgumentException("Дроби под корнем пока не поддерживаются")
        }
        val aPoly = radPoly.num.scale(Frac.ONE / radPoly.den.constantTerm())
        val bPoly = otherPoly.num.scale(Frac.ONE / otherPoly.den.constantTerm())
        domains += DomainCondition.NonNegative(aPoly.formatExpr(), aPoly)
        if (!bPoly.isConstant) {
            domains += DomainCondition.NonNegative(bPoly.formatExpr(), bPoly)
        } else if (bPoly.constantTerm().signum < 0) {
            throw IllegalArgumentException("Арифметический квадратный корень не может быть равен отрицательному числу")
        }
        val squared = (aPoly - bPoly.pow(2)).normalizeSignAndDenom()
        return ParsedEquation(rawEq, lhs, rhs, squared, domains, null)
    }

    val rL = exprToRatPoly(lhs, domains)
    val rR = exprToRatPoly(rhs, domains)
    val diffNum = (rL.num * rR.den - rR.num * rL.den).normalizeSignAndDenom()

    // Deduplicate domain conditions
    val uniqueDomains = domains.distinctBy { it.description }

    // Detect zero-product form A * B = 0 directly from AST
    var branches: List<Expr>? = null
    if (rR.num.isZero && rL.den.isConstant) {
        val factors = flattenProduct(lhs).filter {
            val rp = exprToRatPoly(it, mutableListOf())
            !rp.num.isConstant
        }
        if (factors.size >= 2) branches = factors
    } else if (rL.num.isZero && rR.den.isConstant) {
        val factors = flattenProduct(rhs).filter {
            val rp = exprToRatPoly(it, mutableListOf())
            !rp.num.isConstant
        }
        if (factors.size >= 2) branches = factors
    }

    return ParsedEquation(rawEq, lhs, rhs, diffNum, uniqueDomains, branches)
}

fun evaluateExprDouble(e: Expr, x: Double, y: Double): Double? {
    return when (e) {
        is Expr.Num -> e.value.toDouble()
        is Expr.Var -> if (e.name == "x") x else y
        is Expr.Neg -> evaluateExprDouble(e.inner, x, y)?.let { -it }
        is Expr.Add -> {
            val a = evaluateExprDouble(e.left, x, y) ?: return null
            val b = evaluateExprDouble(e.right, x, y) ?: return null
            a + b
        }
        is Expr.Sub -> {
            val a = evaluateExprDouble(e.left, x, y) ?: return null
            val b = evaluateExprDouble(e.right, x, y) ?: return null
            a - b
        }
        is Expr.Mul -> {
            val a = evaluateExprDouble(e.left, x, y) ?: return null
            val b = evaluateExprDouble(e.right, x, y) ?: return null
            a * b
        }
        is Expr.Div -> {
            val a = evaluateExprDouble(e.left, x, y) ?: return null
            val b = evaluateExprDouble(e.right, x, y) ?: return null
            if (abs(b) < 1e-12) null else a / b
        }
        is Expr.Pow -> {
            val a = evaluateExprDouble(e.base, x, y) ?: return null
            var res = 1.0
            repeat(e.exp) { res *= a }
            res
        }
        is Expr.Sqrt -> {
            val a = evaluateExprDouble(e.inner, x, y) ?: return null
            if (a < -1e-9) null else kotlin.math.sqrt(a.coerceAtLeast(0.0))
        }
    }
}

fun evaluateExprExact(e: Expr, x: ExactVal, y: ExactVal): ExactVal? {
    return when (e) {
        is Expr.Num -> ExactVal.Rational(e.value)
        is Expr.Var -> if (e.name == "x") x else y
        is Expr.Neg -> evaluateExprExact(e.inner, x, y)?.let { -it }
        is Expr.Add -> {
            val a = evaluateExprExact(e.left, x, y) ?: return null
            val b = evaluateExprExact(e.right, x, y) ?: return null
            a + b
        }
        is Expr.Sub -> {
            val a = evaluateExprExact(e.left, x, y) ?: return null
            val b = evaluateExprExact(e.right, x, y) ?: return null
            a - b
        }
        is Expr.Mul -> {
            val a = evaluateExprExact(e.left, x, y) ?: return null
            val b = evaluateExprExact(e.right, x, y) ?: return null
            a * b
        }
        is Expr.Div -> {
            val a = evaluateExprExact(e.left, x, y) ?: return null
            val b = evaluateExprExact(e.right, x, y) ?: return null
            if (b.isZero) null else a / b
        }
        is Expr.Pow -> {
            val a = evaluateExprExact(e.base, x, y) ?: return null
            a.pow(e.exp)
        }
        is Expr.Sqrt -> {
            val a = evaluateExprExact(e.inner, x, y) ?: return null
            if (a.toDouble() < -1e-9) null
            else if (a is ExactVal.Rational) exactSqrt(a.frac)
            else ExactVal.Approx(kotlin.math.sqrt(a.toDouble().coerceAtLeast(0.0)))
        }
    }
}
