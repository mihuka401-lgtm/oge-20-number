package com.example.math

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class Frac(val num: BigInteger, val den: BigInteger = BigInteger.ONE) : Comparable<Frac> {
    init {
        require(den != BigInteger.ZERO) { "Знаменатель не может быть равен нулю" }
    }

    val isZero: Boolean get() = num == BigInteger.ZERO
    val isOne: Boolean get() = num == BigInteger.ONE && den == BigInteger.ONE
    val isMinusOne: Boolean get() = num == BigInteger.ONE.negate() && den == BigInteger.ONE
    val isInteger: Boolean get() = den == BigInteger.ONE
    val signum: Int get() = num.signum()

    operator fun plus(other: Frac): Frac =
        of(num * other.den + other.num * den, den * other.den)

    operator fun minus(other: Frac): Frac =
        of(num * other.den - other.num * den, den * other.den)

    operator fun times(other: Frac): Frac =
        of(num * other.num, den * other.den)

    operator fun div(other: Frac): Frac {
        require(!other.isZero) { "Деление на ноль" }
        return of(num * other.den, den * other.num)
    }

    operator fun unaryMinus(): Frac = Frac(num.negate(), den)

    fun abs(): Frac = if (num.signum() < 0) Frac(num.negate(), den) else this

    fun pow(exp: Int): Frac {
        require(exp >= 0) { "Отрицательная степень для Frac" }
        if (exp == 0) return ONE
        return of(num.pow(exp), den.pow(exp))
    }

    fun toDouble(): Double = num.toDouble() / den.toDouble()

    override fun compareTo(other: Frac): Int =
        (num * other.den).compareTo(other.num * den)

    fun format(): String = when {
        isZero -> "0"
        den == BigInteger.ONE -> num.toString()
        else -> "$num/$den"
    }

    fun formatSigned(): String = when {
        num.signum() < 0 -> "− ${abs().format()}"
        else -> "+ ${format()}"
    }

    fun formatInParensIfNeg(): String =
        if (num.signum() < 0 || !isInteger) "(${format()})" else format()

    companion object {
        val ZERO = Frac(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Frac(BigInteger.ONE, BigInteger.ONE)
        val MINUS_ONE = Frac(BigInteger.ONE.negate(), BigInteger.ONE)

        fun of(n: Long, d: Long = 1L): Frac =
            of(BigInteger.valueOf(n), BigInteger.valueOf(d))

        fun of(n: BigInteger, d: BigInteger = BigInteger.ONE): Frac {
            require(d != BigInteger.ZERO) { "Знаменатель равен нулю" }
            if (n == BigInteger.ZERO) return ZERO
            val sign = if (d.signum() < 0) -1 else 1
            val nn = if (sign < 0) n.negate() else n
            val dd = d.abs()
            val g = nn.abs().gcd(dd)
            return Frac(nn / g, dd / g)
        }

        fun parseDecimal(str: String): Frac {
            val clean = str.trim().replace(',', '.')
            if ('.' !in clean) {
                return of(BigInteger(clean), BigInteger.ONE)
            }
            val bd = BigDecimal(clean)
            val scale = bd.scale().coerceAtLeast(0)
            val unscaled = bd.unscaledValue()
            val den = BigInteger.TEN.pow(scale)
            return of(unscaled, den)
        }
    }
}

sealed interface ExactVal : Comparable<ExactVal> {
    fun toDouble(): Double
    fun format(): String
    val isZero: Boolean

    data class Rational(val frac: Frac) : ExactVal {
        override val isZero: Boolean get() = frac.isZero
        override fun toDouble(): Double = frac.toDouble()
        override fun format(): String = frac.format()
    }

    /** Represents a + b * sqrt(d), where d > 1 is square-free and b != 0 */
    data class QuadSurd(val a: Frac, val b: Frac, val d: BigInteger) : ExactVal {
        override val isZero: Boolean get() = false
        override fun toDouble(): Double = a.toDouble() + b.toDouble() * sqrt(d.toDouble())
        override fun format(): String {
            val sq = "√$d"
            // Try clean single-denominator display like (1 + √5)/2 when den matches
            if (!a.isZero && a.den == b.den && a.den > BigInteger.ONE) {
                val den = a.den
                val bAbs = b.num.abs()
                val bPart = if (bAbs == BigInteger.ONE) sq else "$bAbs$sq"
                val sign = if (b.num.signum() < 0) " − " else " + "
                return "(${a.num}$sign$bPart)/$den"
            }
            val bTerm = formatSurdTerm(b, sq)
            if (a.isZero) return bTerm
            val bAbs = b.abs()
            val bAbsTerm = formatSurdTerm(bAbs, sq)
            val sign = if (b.signum < 0) " − " else " + "
            return "${a.format()}$sign$bAbsTerm"
        }
    }

    data class Approx(val value: Double) : ExactVal {
        override val isZero: Boolean get() = abs(value) < 1e-11
        override fun toDouble(): Double = value
        override fun format(): String {
            val rounded = value.roundToLong()
            if (abs(value - rounded) < 1e-9) return rounded.toString()
            return String.format(java.util.Locale.US, "%.4f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    override fun compareTo(other: ExactVal): Int {
        if (this is Rational && other is Rational) return frac.compareTo(other.frac)
        val diff = this.toDouble() - other.toDouble()
        return when {
            abs(diff) < 1e-10 -> 0
            diff < 0 -> -1
            else -> 1
        }
    }
}

private fun formatSurdTerm(coeff: Frac, sq: String): String {
    return when {
        coeff.isOne -> sq
        coeff.isMinusOne -> "-$sq"
        coeff.isInteger -> "${coeff.num}$sq"
        coeff.num.abs() == BigInteger.ONE -> {
            val prefix = if (coeff.num.signum() < 0) "-" else ""
            "$prefix$sq/${coeff.den}"
        }
        else -> "${coeff.num}$sq/${coeff.den}"
    }
}

/** Factors out largest square factor from positive integer n: returns (k, d) where n = k^2 * d */
fun factorSquareFree(n: BigInteger): Pair<BigInteger, BigInteger> {
    require(n > BigInteger.ZERO)
    var rem = n
    var outside = BigInteger.ONE
    var factor = 2L
    while (BigInteger.valueOf(factor * factor) <= rem) {
        val f = BigInteger.valueOf(factor)
        val f2 = f * f
        while (rem.mod(f2) == BigInteger.ZERO) {
            rem /= f2
            outside *= f
        }
        factor += if (factor == 2L) 1L else 2L
        if (factor > 1_000_000L) break
    }
    return outside to rem
}

/** Returns exact sqrt(frac) for frac >= 0 as Rational or QuadSurd */
fun exactSqrt(frac: Frac): ExactVal {
    require(frac.signum >= 0) { "Корень из отрицательного числа" }
    if (frac.isZero) return ExactVal.Rational(Frac.ZERO)
    // sqrt(num / den) = sqrt(num * den) / den
    val prod = frac.num * frac.den
    val (k, d) = factorSquareFree(prod)
    val coeff = Frac.of(k, frac.den)
    return if (d == BigInteger.ONE) {
        ExactVal.Rational(coeff)
    } else {
        ExactVal.QuadSurd(Frac.ZERO, coeff, d)
    }
}

fun makeExactVal(a: Frac, b: Frac, d: BigInteger): ExactVal {
    if (b.isZero || d == BigInteger.ZERO) return ExactVal.Rational(a)
    if (d == BigInteger.ONE) return ExactVal.Rational(a + b)
    return ExactVal.QuadSurd(a, b, d)
}

operator fun ExactVal.plus(other: ExactVal): ExactVal = when {
    this is ExactVal.Rational && other is ExactVal.Rational -> ExactVal.Rational(this.frac + other.frac)
    this is ExactVal.Rational && other is ExactVal.QuadSurd -> makeExactVal(this.frac + other.a, other.b, other.d)
    this is ExactVal.QuadSurd && other is ExactVal.Rational -> makeExactVal(this.a + other.frac, this.b, this.d)
    this is ExactVal.QuadSurd && other is ExactVal.QuadSurd && this.d == other.d ->
        makeExactVal(this.a + other.a, this.b + other.b, this.d)
    else -> ExactVal.Approx(this.toDouble() + other.toDouble())
}

operator fun ExactVal.minus(other: ExactVal): ExactVal = this + (-other)

operator fun ExactVal.unaryMinus(): ExactVal = when (this) {
    is ExactVal.Rational -> ExactVal.Rational(-frac)
    is ExactVal.QuadSurd -> ExactVal.QuadSurd(-a, -b, d)
    is ExactVal.Approx -> ExactVal.Approx(-value)
}

operator fun ExactVal.times(other: ExactVal): ExactVal = when {
    this is ExactVal.Rational && other is ExactVal.Rational -> ExactVal.Rational(this.frac * other.frac)
    this is ExactVal.Rational && other is ExactVal.QuadSurd -> makeExactVal(this.frac * other.a, this.frac * other.b, other.d)
    this is ExactVal.QuadSurd && other is ExactVal.Rational -> makeExactVal(this.a * other.frac, this.b * other.frac, this.d)
    this is ExactVal.QuadSurd && other is ExactVal.QuadSurd && this.d == other.d -> {
        val newA = this.a * other.a + this.b * other.b * Frac.of(this.d, BigInteger.ONE)
        val newB = this.a * other.b + this.b * other.a
        makeExactVal(newA, newB, this.d)
    }
    else -> ExactVal.Approx(this.toDouble() * other.toDouble())
}

operator fun ExactVal.div(other: ExactVal): ExactVal {
    require(!other.isZero) { "Деление на ноль" }
    return when {
        this is ExactVal.Rational && other is ExactVal.Rational -> ExactVal.Rational(this.frac / other.frac)
        this is ExactVal.QuadSurd && other is ExactVal.Rational -> makeExactVal(this.a / other.frac, this.b / other.frac, this.d)
        this is ExactVal.Rational && other is ExactVal.QuadSurd -> {
            // r / (a + b√d) = r(a - b√d) / (a^2 - b^2*d)
            val denom = other.a * other.a - other.b * other.b * Frac.of(other.d, BigInteger.ONE)
            if (denom.isZero) ExactVal.Approx(this.toDouble() / other.toDouble())
            else makeExactVal((this.frac * other.a) / denom, (-this.frac * other.b) / denom, other.d)
        }
        this is ExactVal.QuadSurd && other is ExactVal.QuadSurd && this.d == other.d -> {
            val denom = other.a * other.a - other.b * other.b * Frac.of(other.d, BigInteger.ONE)
            if (denom.isZero) ExactVal.Approx(this.toDouble() / other.toDouble())
            else {
                val conj = ExactVal.QuadSurd(other.a, -other.b, other.d)
                (this * conj) / ExactVal.Rational(denom)
            }
        }
        else -> ExactVal.Approx(this.toDouble() / other.toDouble())
    }
}

fun ExactVal.pow(exp: Int): ExactVal {
    require(exp >= 0)
    var res: ExactVal = ExactVal.Rational(Frac.ONE)
    repeat(exp) { res = res * this }
    return res
}

fun ExactVal.approxEquals(other: ExactVal, tol: Double = 1e-7): Boolean {
    if (this is ExactVal.Rational && other is ExactVal.Rational) return this.frac == other.frac
    if (this is ExactVal.QuadSurd && other is ExactVal.QuadSurd) {
        return this.a == other.a && this.b == other.b && this.d == other.d
    }
    return abs(this.toDouble() - other.toDouble()) < tol
}
