package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.states.ApprovalStatus
import com.r3.manawan.cordapp.states.ManawanToken
import java.time.ZoneId
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.Requirements.using
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class ManawanTokenContract : Contract {

    companion object {
        const val ID = "com.r3.manawan.cordapp.contracts.ManawanTokenContract"
    }

    interface Commands : CommandData {
        class Approve(val investorApproval: ApprovalStatus) : Commands
        class Unapprove : Commands
        class Propose : Commands
        class EditRating : Commands
        class BurnToken : Commands
        class EditWeightedCrefoScore : Commands
        class CalculateNotionalValue : Commands
        class CalculateCashValue : Commands
    }

    override fun verify(tx: LedgerTransaction) {
        val command: CommandData = tx.commands.get(0).value

        when (command) {
            is Commands.Propose                -> {
                val output: ManawanToken = tx.outputsOfType<ManawanToken>().get(0)
                requireThat {
                    "This transaction should have no input states".using(tx.inputs.isEmpty())
                    "This transaction should have one output state".using(tx.outputs.size == 1)
                    "The output state creator should not be null or empty".using(!output.createdBy.isEmpty())
                    "The output state approver should be null".using(output.approvedBy == null)
                    val tokenMaxLife = output.rampUpPeriod + output.maxLeasingPeriod + output.couponPaymentOffset
                    "Invalid value for the field tokenMaxLifeMonths. Found ${output.tokenMaxLifeMonths}. Expecting $tokenMaxLife".using(
                        tokenMaxLife == output.tokenMaxLifeMonths
                    )
                    val maturityDate = output.startDate.plusMonths(tokenMaxLife.toLong())
                    "Invalid maturity date. Found ${output.maturityDate}. Expecting $maturityDate".using(maturityDate == output.maturityDate)
                }
            }
            is Commands.Approve                -> {
                val input: ManawanToken = tx.inputsOfType<ManawanToken>().get(0)
                val output: ManawanToken = tx.outputsOfType<ManawanToken>().get(0)
                val investorStatus = command.investorApproval

                requireThat {
                    "This transaction should have one input state".using(tx.inputs.size == 1)
                    "This transaction should have one output state".using(tx.outputs.size == 1)
                    "Input and output state uuids should be the same".using(input.id == output.id)
                    "Input state approval should be UNAPPROVED".using(input.approvalStatus == ApprovalStatus.UNAPPROVED)
                    "Output state approval should be APPROVED".using(output.approvalStatus == ApprovalStatus.APPROVED)
                    "Output state approver should not be null or empty".using(!output.approvedBy.isNullOrEmpty())
                    "Output state approved date should not be null".using(output.approvedDate != null)
                    "The Investor account has approval status of $investorStatus".using(investorStatus == ApprovalStatus.APPROVED)
                    "Input state creator and output state approver should not be the same".using(
                        !input.createdBy.equals(
                            output.approvedBy,
                            true
                        )
                    )
                }
            }
            is Commands.EditRating             -> {
                val input: ManawanToken = tx.inputsOfType<ManawanToken>().get(0)
                val output: ManawanToken = tx.outputsOfType<ManawanToken>().get(0)
                requireThat {
                    "This transaction should have one input state".using(tx.inputs.size == 1)
                    "This transaction should have one output state".using(tx.outputs.size == 1)
                    "Input and output state uuids should be the same".using(input.id == output.id)
                    "Output state approval should be unchanged".using(output.approvalStatus == input.approvalStatus)
                    "Output state approver should be unchanged".using(output.approvedBy == input.approvedBy)
                    "Output state approval date should be unchanged".using(output.approvedDate == input.approvedDate)
                }
            }
            is Commands.BurnToken              -> {
                val inputGT = tx.requireSingleInputOfType<ManawanToken>()
                requireThat {
                    "This transaction should have no output states of type ManawanToken".using(tx.outputsOfType<ManawanToken>().isEmpty())
                    "TimeWindow must not be null".using(tx.timeWindow != null && tx.timeWindow!!.fromTime != null)
                    val fromTime = tx.timeWindow!!.fromTime
                    val rampUpEnd = inputGT.startDate.plusMonths(inputGT.rampUpPeriod.toLong())
                    "fromTime must be same as rampupEnd".using(rampUpEnd.atStartOfDay(
                        ZoneId.of("UTC")).toInstant() == fromTime)
                }
            }
            is Commands.EditWeightedCrefoScore -> {
                requireThat {
                    val input = tx.requireSingleInputOfType<ManawanToken>()
                    val output = tx.requireSingleOutputOfType<ManawanToken>()
                    "Input state weightedCrefoScore and output state weightedCrefoScore should not be the same".using(
                        input.weightedCrefoScore != output.weightedCrefoScore
                    )
                    "Input and output state uuids should be the same".using(input.id == output.id)
                    "Input and output state investorName should be the same".using(input.investorName == output.investorName)
                    "Input and output state crefoLowerBound should be the same".using(input.crefoLowerBound == output.crefoLowerBound)
                    "Input and output state crefoUpperBound should be the same".using(input.crefoUpperBound == output.crefoUpperBound)
                    "Input and output state approvalStatus should be the same".using(input.approvalStatus == output.approvalStatus)
                }
            }
            is Commands.CalculateNotionalValue -> {
                val input = tx.requireSingleInputOfType<ManawanToken>()
                val output = tx.requireSingleOutputOfType<ManawanToken>()
                "Input and output state uuids should be the same".using(input.id == output.id)
                "Input and output state investorName should be the same".using(input.investorName == output.investorName)
                "Input and output state crefoLowerBound should be the same".using(input.crefoLowerBound == output.crefoLowerBound)
                "Input and output state crefoUpperBound should be the same".using(input.crefoUpperBound == output.crefoUpperBound)
                "Input and output state approvalStatus should be the same".using(input.approvalStatus == output.approvalStatus)
            }

            is Commands.CalculateCashValue -> {
                val input = tx.requireSingleInputOfType<ManawanToken>()
                val output = tx.requireSingleOutputOfType<ManawanToken>()
                "Input and output state uuids should be the same".using(input.id == output.id)
                "Input and output state investorName should be the same".using(input.investorName == output.investorName)
                "Input and output state crefoLowerBound should be the same".using(input.crefoLowerBound == output.crefoLowerBound)
                "Input and output state crefoUpperBound should be the same".using(input.crefoUpperBound == output.crefoUpperBound)
                "Input and output state approvalStatus should be the same".using(input.approvalStatus == output.approvalStatus)
            }
        }
    }
}