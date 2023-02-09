package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.BasisTokenBuilder
import com.r3.manawan.cordapp.ManawanTokenBuilder
import com.r3.manawan.cordapp.PaymentStateBuilder
import com.r3.manawan.cordapp.states.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenStatus
import com.r3.manawan.cordapp.states.ManawanToken
import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import net.corda.testing.node.MockServices
import net.corda.testing.node.ledger
import org.junit.Test
import java.util.UUID
import com.r3.manawan.cordapp.states.BasisTokenStatus.*
import com.r3.manawan.cordapp.states.PaymentState

class BasisTokenContractTest {

    private val ledgerServices: MockServices = MockServices(listOf("com.r3.manawan.cordapp"))

    var originator = TestIdentity(CordaX500Name("Bikeleasing", "Uslar", "DE"))
    var investor = TestIdentity(CordaX500Name("Investor", "Uslar", "DE"))
    var manawan = TestIdentity(CordaX500Name("Manawan", "Berlin", "DE"))

    @Test
    fun issue_command_fails_with_input_state() {
        val state : BasisToken = BasisTokenBuilder(originator.party, manawan.party).build()
        ledgerServices.ledger {
            // Should fail as provides input state
            transaction {
                //failing transaction
                input(BasisTokenContract.ID, state)
                output(BasisTokenContract.ID, state)
                command(originator.publicKey, BasisTokenContract.Commands.Issue())
                fails()
            }
        }
    }

    @Test
    fun issue_command_passes_with_no_input_state() {
        val state : BasisToken = BasisTokenBuilder(originator.party, manawan.party)
            .withTermMonths(1).build()

        ledgerServices.ledger {
            transaction {
                //passing transaction
                output(BasisTokenContract.ID, state)
                command(originator.publicKey, BasisTokenContract.Commands.Issue())
                verifies()
            }
        }
    }

    @Test
    fun issue_fails_with_output_state_of_incorrect_type() {
        val outputState: ManawanToken = ManawanTokenBuilder(originator.party, manawan.party).build()
        val payment1 = PaymentStateBuilder(originator.party, manawan.party).build()

        ledgerServices.ledger {
            transaction {
                //failing transaction
                output(BasisTokenContract.ID, outputState)
                output(BasisTokenContract.ID, payment1)
                command(originator.publicKey, BasisTokenContract.Commands.Issue())
                fails()
            }
        }
    }

    @Test
    fun `fill fails with incorrect input and output states`() {
        val inputBasisTokenState: BasisToken = BasisTokenBuilder(originator.party, manawan.party).build()

        ledgerServices.ledger {
            transaction {
                output(BasisTokenContract.ID, inputBasisTokenState)
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Because no input state
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState)
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Because no output state
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState.copy(status = FILLED_INTO_manawan_TOKEN))
                output(BasisTokenContract.ID, inputBasisTokenState.copy(status = FILLED_INTO_manawan_TOKEN))
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Because input BasisToken status is not CREATED
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState)
                output(BasisTokenContract.ID, inputBasisTokenState)
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Because output BasisTokenState is not MATCHED
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState)
                output(
                    BasisTokenContract.ID,
                    inputBasisTokenState.copy(id = UUID.randomUUID(), status = FILLED_INTO_manawan_TOKEN)
                )
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Fails because BasisToken ids are not the same
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState.copy(manawanTokenId = UUID.randomUUID()))
                output(BasisTokenContract.ID, inputBasisTokenState.copy(status = FILLED_INTO_manawan_TOKEN))
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Fails because input state manawanTokenId is not null
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState)
                output(BasisTokenContract.ID, inputBasisTokenState.copy(status = FILLED_INTO_manawan_TOKEN))
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                fails() // Fails because output state manawanTokenId is null
            }
            transaction {
                input(BasisTokenContract.ID, inputBasisTokenState)
                output(BasisTokenContract.ID, inputBasisTokenState.copy(manawanTokenId = UUID.randomUUID(), status = FILLED_INTO_manawan_TOKEN))
                command(originator.publicKey, BasisTokenContract.Commands.FillIntoManawanToken())
                verifies()
            }
        }
    }

    @Test
    fun `post update fails with incorrect input and output states`() {
        val badState: ManawanToken = ManawanTokenBuilder(originator.party, manawan.party).build()
        val builder: BasisTokenBuilder =
            BasisTokenBuilder(originator.party, manawan.party)
                .withStatus(BasisTokenStatus.CREATED)

        ledgerServices.ledger {
            transaction {
                // fails as input state is not a basistoken
                input(BasisTokenContract.ID, builder.build())
                output(BasisTokenContract.ID, badState)
                command(originator.publicKey, BasisTokenContract.Commands.PostUpdate())
                fails()
            }
            transaction {
                // fails as output state is not a basistoken
                input(BasisTokenContract.ID, badState)
                output(BasisTokenContract.ID, builder.build())
                command(originator.publicKey, BasisTokenContract.Commands.PostUpdate())
                fails()
            }
            transaction {
                // fails as input and output states don't have the same id
                input(BasisTokenContract.ID, builder.build())
                output(BasisTokenContract.ID, builder.withId(UUID.randomUUID()).build())
                command(originator.publicKey, BasisTokenContract.Commands.PostUpdate())
                fails()
            }
            transaction {
                // fails as input token is not filled
                input(BasisTokenContract.ID, builder.build())
                output(BasisTokenContract.ID, builder.withStatus(FILLED_INTO_manawan_TOKEN).build())
                command(originator.publicKey, BasisTokenContract.Commands.PostUpdate())
                fails()
            }
            transaction {
                // fails as output token is not filled
                input(BasisTokenContract.ID, builder.withStatus(FILLED_INTO_manawan_TOKEN).build())
                output(BasisTokenContract.ID, builder.build())
                command(originator.publicKey, BasisTokenContract.Commands.PostUpdate())
                fails()
            }
        }
    }
}