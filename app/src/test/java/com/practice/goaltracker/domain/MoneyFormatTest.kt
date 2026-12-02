package com.practice.goaltracker.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatTest {

    private val us = Locale.US

    @Test
    fun usdUsesTwoDigits() {
        assertEquals("$1,234.50", MoneyFormat.format(123_450, "USD", us))
        assertEquals("$0.05", MoneyFormat.format(5, "USD", us))
        assertEquals("$0.00", MoneyFormat.format(0, "USD", us))
    }

    @Test
    fun negativeAmountKeepsSign() {
        assertEquals("-$10.00", MoneyFormat.format(-1_000, "USD", us))
    }

    @Test
    fun yenHasNoDecimals() {
        assertEquals(0, MoneyFormat.fractionDigits("JPY"))
        assertEquals("1,235", MoneyFormat.formatPlain(1_235, "JPY", us))
    }

    @Test
    fun plainHasNoSymbol() {
        assertEquals("1,234.50", MoneyFormat.formatPlain(123_450, "USD", us))
    }

    @Test
    fun unknownCurrencyFallsBackToTwoDigits() {
        assertEquals(2, MoneyFormat.fractionDigits("???"))
    }

    @Test
    fun parseTypedAmounts() {
        assertEquals(125_050L, MoneyFormat.parseToMinor("1250.5", "USD"))
        assertEquals(125_000L, MoneyFormat.parseToMinor("1,250", "USD"))
        assertEquals(1_250L, MoneyFormat.parseToMinor("1250", "JPY"))
    }

    @Test
    fun parseRejectsBadInput() {
        assertNull(MoneyFormat.parseToMinor("abc", "USD"))
        assertNull(MoneyFormat.parseToMinor("", "USD"))
        assertNull(MoneyFormat.parseToMinor("1.234", "USD"))
        assertNull(MoneyFormat.parseToMinor("1.5", "JPY"))
    }
}
