package com.r3.manawan.cordapp.states

import com.r3.manawan.cordapp.BasisTokenBuilder
import com.r3.manawan.cordapp.states.Currencies.Companion.EUR
import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Currency
import kotlin.test.assertEquals
import net.corda.core.contracts.Amount

class BasisTokenTest {

    private var originator = TestIdentity(CordaX500Name("BikeLeasing", "Uslar", "DE"))
    private var manawan = TestIdentity(CordaX500Name("Manawan", "Berlin", "DE"))

    @Test
    fun original_claim_calc_correct() {
        val token = BasisTokenBuilder(originator.party, manawan.party).build()
        assertEquals(amount(5326.96), token.getOriginalClaim())
    }

    @Test
    fun outstanding_claim_calc_correct() {
        val token = BasisTokenBuilder(originator.party, manawan.party).build()
        assertEquals(amount(5189.85), token.getOutstandingClaim())
    }

    @Test
    fun payment_reduces_outstanding() {
        var token = BasisTokenBuilder(originator.party, manawan.party).build()
        assertEquals(amount(5189.85), token.getOutstandingClaim())

        token = token.postUpdate(amount(137.11))

        assertEquals(amount(5052.74), token.getOutstandingClaim())
    }

    fun amount(amountDecimal: Double) : Amount<Currency> {
        return Amount.fromDecimal(BigDecimal(amountDecimal), EUR, RoundingMode.HALF_UP)
    }
}