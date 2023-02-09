package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.ManawanTokenBuilder
import com.r3.manawan.cordapp.states.ApprovalStatus
import java.time.LocalDate
import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import net.corda.testing.node.MockServices
import net.corda.testing.node.ledger
import org.junit.Test

class ManawanTokenContractTest {

    private val ledgerServices: MockServices = MockServices(listOf("com.r3.manawan.cordapp"))
    private var investor = TestIdentity(CordaX500Name("Investor", "Berlin", "DE"))
    private var manawan = TestIdentity(CordaX500Name("Manawan", "Berlin", "DE"))

    @Test
    fun propose_command_fails_with_input_state() {
        val inputState = ManawanTokenBuilder(investor.party, manawan.party).build()
        val outputState = ManawanTokenBuilder(investor.party, manawan.party).build()

        ledgerServices.ledger {
            transaction {
                //failing transaction
                input(ManawanTokenContract.ID, inputState)
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Propose())
                fails()
            }
        }
    }

    @Test
    fun propose_command_passes_with_correct_state() {
        val outputState = ManawanTokenBuilder(investor.party, manawan.party).build()

        ledgerServices.ledger {
            transaction {
                //passing transaction
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Propose())
                verifies()
            }
        }
    }

    @Test
    fun propose_command_fails_with_incorrect_maxLifeValue() {
        val outputState = ManawanTokenBuilder(investor.party, manawan.party).build().copy(tokenMaxLifeMonths = 123)
        val actualMaxTokenLife = outputState.rampUpPeriod +outputState.maxLeasingPeriod + outputState.couponPaymentOffset
        ledgerServices.ledger {
            transaction {
                //passing transaction
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Propose())
                `fails with`("Invalid value for the field tokenMaxLifeMonths. Found 123. Expecting $actualMaxTokenLife")
            }
        }
    }

    @Test
    fun propose_command_fails_with_incorrect_maturityDate() {
        val outputState = ManawanTokenBuilder(investor.party, manawan.party).build().copy(maturityDate = LocalDate.now())
        val actualMaturityDate = outputState.startDate.plusMonths(outputState.tokenMaxLifeMonths.toLong())

        ledgerServices.ledger {
            transaction {
                //passing transaction
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Propose())
                `fails with`("Invalid maturity date. Found ${outputState.maturityDate}. Expecting $actualMaturityDate")
            }
        }
    }

    @Test
    fun propose_command_fails_with_incorrect_output_state() {
        val inputState = ManawanTokenBuilder(investor.party, manawan.party).build()
        val outputState = ManawanTokenBuilder(investor.party, manawan.party).build()

        ledgerServices.ledger {
            transaction {
                //failing transaction - UUIDs should be the same
                input(ManawanTokenContract.ID, inputState)
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Propose())
                fails()
            }
        }
    }

    @Test
    fun approve_fails_with_incorrect_states() {
        val inputStateBuilder = ManawanTokenBuilder(investor.party, manawan.party)
        val outputStateBuilder = ManawanTokenBuilder(investor.party, manawan.party)

        ledgerServices.ledger {
            transaction {
                // failing transaction - no input state
                output(ManawanTokenContract.ID, inputStateBuilder.build())
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                fails()
            }
            transaction {
                // failing transaction - no output state
                input(ManawanTokenContract.ID, inputStateBuilder.build())
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                fails()
            }
            transaction {
                //failing transaction - state UUIDs should be the same
                input(ManawanTokenContract.ID, inputStateBuilder.build())
                output(ManawanTokenContract.ID, outputStateBuilder
                    .withApproval(ApprovalStatus.APPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                fails()
            }
            transaction {
                //failing transaction - input state should be APPROVED
                input(ManawanTokenContract.ID, inputStateBuilder
                    .withApproval(ApprovalStatus.UNAPPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                output(ManawanTokenContract.ID, outputStateBuilder.withId(inputStateBuilder.build().id)
                    .withApproval(ApprovalStatus.UNAPPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                fails()
            }
            transaction {
                //failing transaction - output state should be APPROVED
                input(ManawanTokenContract.ID, inputStateBuilder
                    .withApproval(ApprovalStatus.APPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                output(ManawanTokenContract.ID, outputStateBuilder.withId(inputStateBuilder.build().id)
                    .withApproval(ApprovalStatus.UNAPPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                fails()
            }
        }
    }

    @Test
    fun approve_verifies_with_correct_states() {
        val inputState = ManawanTokenBuilder(investor.party, manawan.party).build()
        val outputState = ManawanTokenBuilder(investor.party, manawan.party)
            .withId(inputState.id)
            .withApproval(ApprovalStatus.APPROVED, "Mr Approver", LocalDate.now())
            .withCreditRating("AA")
            .withEsgRating("AA")
            .build()

        ledgerServices.ledger {
            transaction {
                // passing transaction - state UUIDs should be the same
                input(ManawanTokenContract.ID, inputState)
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.Approve(ApprovalStatus.APPROVED))
                verifies()
            }
        }
    }


    @Test
    fun edit_rating_fails_with_incorrect_states() {
        val inputStateBuilder = ManawanTokenBuilder(investor.party, manawan.party)
        val outputStateBuilder = ManawanTokenBuilder(investor.party, manawan.party)

        ledgerServices.ledger {
            transaction {
                // failing transaction - no input state
                output(ManawanTokenContract.ID, inputStateBuilder.build())
                command(investor.publicKey, ManawanTokenContract.Commands.EditRating())
                fails()
            }
            transaction {
                // failing transaction - no output state
                input(ManawanTokenContract.ID, inputStateBuilder.build())
                command(investor.publicKey, ManawanTokenContract.Commands.EditRating())
                fails()
            }
            transaction {
                //failing transaction - state UUIDs should be the same
                input(ManawanTokenContract.ID, inputStateBuilder.build())
                output(ManawanTokenContract.ID, outputStateBuilder.build())
                command(investor.publicKey, ManawanTokenContract.Commands.EditRating())
                fails()
            }
            transaction {
                //failing transaction - output state should be UNAPPROVED
                input(ManawanTokenContract.ID, inputStateBuilder
                    .withApproval(ApprovalStatus.APPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                output(ManawanTokenContract.ID, outputStateBuilder.withId(inputStateBuilder.build().id)
                    .withApproval(ApprovalStatus.UNAPPROVED, "Mr Manawan", LocalDate.now())
                    .build())
                command(investor.publicKey, ManawanTokenContract.Commands.EditRating())
                fails()
            }
        }
    }

    @Test
    fun edit_rating_verifies_with_correct_states() {
        val inputState = ManawanTokenBuilder(investor.party, manawan.party)
            .withApproval(ApprovalStatus.APPROVED, "Mr Manawan", LocalDate.now())
            .build()
        val outputState = ManawanTokenBuilder(investor.party, manawan.party)
            .withApproval(ApprovalStatus.APPROVED, "Mr Manawan", LocalDate.now())
            .withId(inputState.id)
            .withCreditRating("AA")
            .withEsgRating("AA")
            .build()

        ledgerServices.ledger {
            transaction {
                // passing transaction - state UUIDs should be the same
                input(ManawanTokenContract.ID, inputState)
                output(ManawanTokenContract.ID, outputState)
                command(investor.publicKey, ManawanTokenContract.Commands.EditRating())
                verifies()
            }
        }
    }

}