package com.r3.manawan.cordapp.states

import com.r3.manawan.cordapp.ManawanTokenBuilder
import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals

class ManawanTokenTest {

    private var investor = TestIdentity(CordaX500Name("Investor", "Berlin", "DE"))
    private var manawan = TestIdentity(CordaX500Name("Manawan", "Berlin", "DE"))

    @Test
    fun getRampUpDaysRemaining() {
        val token = ManawanTokenBuilder(investor.party, manawan.party).withStartDate(LocalDate.of(2022,1,1)).build()
        val clock = Clock.fixed(Instant.parse("2022-01-01T00:00:00Z"), ZoneId.of("UTC"))
        assertEquals(181, token.getRampUpDaysRemaining(clock))
    }

    @Test
    fun tokensAreCreatedUnapprovedByDefault() {
        val token = ManawanTokenBuilder(investor.party, manawan.party).withStartDate(LocalDate.of(2022,1,1)).build()
        assertEquals(ApprovalStatus.UNAPPROVED, token.approvalStatus)
    }

    @Test
    fun maxLifeCorrectlyCalculated() {
        val token = ManawanTokenBuilder(investor.party, manawan.party).withStartDate(LocalDate.of(2022,1,1)).build()
        assert(token.tokenMaxLifeMonths == token.rampUpPeriod + token.maxLeasingPeriod + token.couponPaymentOffset)
    }

    @Test
    fun maturityDateCorrectlyCalculated() {
        val token = ManawanTokenBuilder(investor.party, manawan.party).withStartDate(LocalDate.of(2022,1,1)).build()
        assert(token.maturityDate == token.startDate.plusMonths(token.tokenMaxLifeMonths.toLong()))
    }

}