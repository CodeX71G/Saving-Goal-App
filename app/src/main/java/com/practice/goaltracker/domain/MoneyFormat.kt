package com.practice.goaltracker.domain

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Turns money in minor units (cents) into text for a currency code such as "USD". */
object MoneyFormat {

    /** Digits after the decimal point for this currency: 2 for USD, 0 for JPY. */
    fun fractionDigits(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrDefault(2)
            .coerceAtLeast(0)

    /** "$1,234.50" style text, with the currency symbol. Negative amounts get a minus sign. */
    fun format(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val digits = fractionDigits(currencyCode)
        val formatter = NumberFormat.getCurrencyInstance(locale)
        runCatching { formatter.currency = Currency.getInstance(currencyCode) }
        formatter.minimumFractionDigits = digits
        formatter.maximumFractionDigits = digits
        return formatter.format(toMajor(minor, digits))
    }

    /** "1,234.50" text without a symbol, for amount fields and the "of target" part of a row. */
    fun formatPlain(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val digits = fractionDigits(currencyCode)
        val formatter = NumberFormat.getNumberInstance(locale)
        formatter.minimumFractionDigits = digits
        formatter.maximumFractionDigits = digits
        return formatter.format(toMajor(minor, digits))
    }

    /** Typed amount like "1250.5" to minor units (125050), or null if it is not a valid amount. */
    fun parseToMinor(text: String, currencyCode: String): Long? {
        val digits = fractionDigits(currencyCode)
        val value = text.trim().replace(",", "").toBigDecimalOrNull() ?: return null
        if (value.scale() > digits && value.stripTrailingZeros().scale() > digits) return null
        return runCatching { value.movePointRight(digits).longValueExact() }.getOrNull()
    }

    private fun toMajor(minor: Long, digits: Int): BigDecimal = BigDecimal.valueOf(minor, digits)
}
