package com.r3.manawan.cordapp.schema

import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import com.r3.manawan.cordapp.states.Currencies.Companion.GBP
import java.math.RoundingMode
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount
import org.junit.Test

class AmountConverterTest {

    @Test
    fun `assert that non-null Amounts are correctly converted`() {
        assertEquals("123.45 EUR", AmountConverter().convertToDatabaseColumn(Amount.parseCurrency("123.45 EUR")))
        assertEquals("0.45 GBP", AmountConverter().convertToDatabaseColumn(Amount.parseCurrency("0.45 GBP")))
    }

    @Test
    fun `assert that null Amounts are correctly converted to zero Euros`() {
        assertEquals("0.00 EUR", AmountConverter().convertToDatabaseColumn(null))
    }

    @Test
    fun `assert that non-null Strings are correctly converted to Amounts`() {
        var expected = Amount.fromDecimal(123.45.toBigDecimal(), EUR, RoundingMode.HALF_UP)
        assertEquals(expected, AmountConverter().convertToEntityAttribute("123.45 EUR"))
        expected = Amount.fromDecimal(0.45.toBigDecimal(), GBP, RoundingMode.HALF_UP)
        assertEquals(expected, AmountConverter().convertToEntityAttribute("0.45 GBP"))
    }

    @Test
    fun `assert that null Strings are correctly converted to zero Euros`() {
        var expected = Amount.fromDecimal(0.0.toBigDecimal(), EUR, RoundingMode.HALF_UP)
        assertEquals(expected, AmountConverter().convertToEntityAttribute(null))
    }
}