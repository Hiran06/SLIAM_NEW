package com.r3.ncr.cordapp.contracts

import net.corda.core.identity.CordaX500Name
import net.corda.testing.core.TestIdentity
import net.corda.testing.node.MockServices
import net.corda.testing.node.ledger
import org.junit.Test
import com.r3.ncr.cordapp.AssetBuilder
import com.r3.ncr.cordapp.AssetProposalStateBuilder
import com.r3.ncr.cordapp.states.asset.AssetProposalState
import com.r3.ncr.cordapp.states.asset.AssetState

class AssetContractTest {

    private val ledgerServices: MockServices = MockServices(listOf("com.r3.ncr.cordapp"))

    private var ncr = TestIdentity(CordaX500Name("NCR", "London", "GB"))
    private var client = TestIdentity(CordaX500Name("Client", "London", "GB"))

    @Test
    fun propose_issue_command_fails_with_input_state() {
        val proposalState : AssetProposalState = AssetProposalStateBuilder(ncr = ncr.party, client = client.party, proposer = ncr.party, proposee = client.party, actionOwner = client.party).build()
        val assetState : AssetState = AssetBuilder(ncr = ncr.party, client = client.party, actionOwner = ncr.party).build()
        ledgerServices.ledger {
            // Should fail as provides input state
            transaction {
                //failing transaction
                input(AssetProposalContract.ID, proposalState)
                output(AssetProposalContract.ID, proposalState)
                output(AssetContract.ID, assetState)

                command(ncr.publicKey, AssetProposalContract.Commands.ProposeIssue())
                fails()
            }
        }
    }

    @Test
    fun propose_issue_command_passes_with_no_input_state() {
        val assetProposalState : AssetProposalState = AssetProposalStateBuilder(ncr = ncr.party, client = client.party, proposer = ncr.party, proposee = client.party, actionOwner = client.party).build()
        val assetState : AssetState = AssetBuilder(ncr = ncr.party, client = client.party, actionOwner = ncr.party).build()
        ledgerServices.ledger {
            // Should fail as provides input state
            transaction {
                //failing transaction
                output(AssetProposalContract.ID, assetProposalState)
                output(AssetContract.ID, assetState)
                command(ncr.publicKey, AssetProposalContract.Commands.ProposeIssue())
                verifies()
            }
        }
    }

}