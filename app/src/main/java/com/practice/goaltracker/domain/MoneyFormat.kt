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

    private val symbolOverrides = mapOf(
        "BDT" to "\u09F3", "INR" to "\u20B9", "USD" to "$", "EUR" to "\u20AC", "GBP" to "\u00A3",
        "JPY" to "\u00A5", "CNY" to "\u00A5", "PKR" to "Rs", "LKR" to "Rs", "NPR" to "Rs",
        "AED" to "\u062F.\u0625", "SAR" to "\uFDFC", "KRW" to "\u20A9", "RUB" to "\u20BD",
        "TRY" to "\u20BA", "THB" to "\u0E3F", "PHP" to "\u20B1", "VND" to "\u20AB",
        "NGN" to "\u20A6", "ILS" to "\u20AA", "UAH" to "\u20B4", "KZT" to "\u20B8",
        "BRL" to "R$", "CAD" to "CA$", "AUD" to "A$", "MXN" to "MX$", "NZD" to "NZ$",
        "SGD" to "S$", "HKD" to "HK$", "ZAR" to "R", "MYR" to "RM", "IDR" to "Rp",
        "EGP" to "E\u00A3", "KES" to "KSh", "CHF" to "CHF",
    )

    /** Just the symbol ("\u09F3", "$"). The phone's own symbol is used when we have no better one. */
    fun symbol(currencyCode: String, locale: Locale = Locale.getDefault()): String {
        symbolOverrides[currencyCode]?.let { return it }
        return runCatching { Currency.getInstance(currencyCode).getSymbol(locale) }.getOrDefault(currencyCode)
    }

    /** Currency formatter that prints [symbol] (never the 3-letter code) in front of the number. */
    fun currencyFormatter(currencyCode: String, locale: Locale = Locale.getDefault()): NumberFormat {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        runCatching { formatter.currency = Currency.getInstance(currencyCode) }
        if (formatter is java.text.DecimalFormat) {
            val symbols = formatter.decimalFormatSymbols
            symbols.currencySymbol = symbol(currencyCode, locale)
            formatter.decimalFormatSymbols = symbols
            formatter.positivePrefix = symbols.currencySymbol
            formatter.negativePrefix = "-" + symbols.currencySymbol
            formatter.positiveSuffix = ""
            formatter.negativeSuffix = ""
        }
        return formatter
    }

    /** "$1,234.50" style text, with the currency symbol. Negative amounts get a minus sign. */
    fun format(minor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val digits = fractionDigits(currencyCode)
        val formatter = currencyFormatter(currencyCode, locale)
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
