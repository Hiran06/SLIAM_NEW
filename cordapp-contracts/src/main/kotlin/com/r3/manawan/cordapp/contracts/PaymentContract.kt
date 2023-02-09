package com.r3.manawan.cordapp.contracts

import com.r3.manawan.cordapp.states.BurnReason
import com.r3.manawan.cordapp.states.BurnReasons
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.Payment
import com.r3.manawan.cordapp.states.PaymentState
import com.r3.manawan.cordapp.states.PaymentStatus
import net.corda.core.contracts.CommandData
import net.corda.core.contracts.Contract
import net.corda.core.contracts.requireSingleCommand
import net.corda.core.contracts.requireThat
import net.corda.core.transactions.LedgerTransaction

class PaymentContract : Contract {

    companion object {
        const val ID = "com.r3.manawan.cordapp.contracts.PaymentContract"
    }

    interface Commands : CommandData {
        class IssuePayments : Commands
        class ConfirmPayment : Commands
        class DirectConfirmPayment : Commands
        class BurnLeasingPayments : Commands
        class BurnProcessingPayment: Commands
    }

    override fun verify(tx: LedgerTransaction) {
        val command = tx.commands.requireSingleCommand<Commands>()
        when (command.value) {
            is Commands.IssuePayments        -> {
                val outputs = tx.outputsOfType<Payment>()
                tx.requireZeroInputsOfType<Payment>()
                requireThat {
                    "This transaction should have no input states".using(tx.inRefsOfType<Payment>().isEmpty())
                    outputs.forEach { payment ->
                        if(payment.type == PaymentStatus.DEFAULT_PAYMENT || payment.type == PaymentStatus.EARLY_REPAYMENT) {
                            "The output state should be ${PaymentState.PROCESSING}".using(payment.state == PaymentState.PROCESSING)
                        } else {
                            "The output state should be ${PaymentState.SCHEDULED}".using(payment.state == PaymentState.SCHEDULED)
                        }
                        "The output state scheduledAmount should be bigger than 0".using(payment.scheduledAmount > 0)
                        "The output state paidDate should be null".using(payment.paidDate == null)
                        "The output state paidAmount should be 0".using(payment.paidAmount == 0.0)
                        "The output state confirmedByUsername should be null".using(payment.confirmedByUsername == null)
                    }
                }
            }
            is Commands.ConfirmPayment -> {
                val output = tx.requireSingleOutputOfType<Payment>()
                val input = tx.requireSingleInputOfType<Payment>()
                requireThat {
                    "The id should not be change".using(output.id == input.id)
                    "The type should not be change".using(output.type == input.type)
                    "The tokenId should not be change".using(output.tokenId == input.tokenId)
                    "The createdDate should not be change".using(output.createdDate == input.createdDate)
                    "The scheduledDate should not be change".using(output.scheduledDate == input.scheduledDate)
                    "The scheduledAmount should not be change".using(output.scheduledAmount == input.scheduledAmount)
                    "The output state paidDate should not be null".using(output.paidDate != null)
                    "The output state confirmedByUsername should not be null".using(output.confirmedByUsername != null)
                    "The output state paidAmount should be greater than 0".using(output.paidAmount > 0.0)
                }
            }

            is Commands.DirectConfirmPayment -> {
                val referenceManawanToken = tx.requireSingleReferenceOfType<ManawanToken>()
                val payment = tx.requireSingleOutputOfType<Payment>()
                tx.requireZeroInputsOfType<Payment>()
                requireThat {
                    "This transaction should have no input states of type Payment".using(tx.inputs.isEmpty())
                    "The output state should be ${PaymentState.DIRECTLY_CONFIRMED}".using(payment.state == PaymentState.DIRECTLY_CONFIRMED)
                    val expectedAmount =
                        (referenceManawanToken.notionalValue)!!.times((referenceManawanToken.runningFeePercent) * 0.01)
                    "The output state scheduledAmount should be greater than 0".using(payment.scheduledAmount > 0)
                    "The output state scheduledAmount should be $expectedAmount".using(payment.scheduledAmount == expectedAmount)
                    "The output state confirmedByUsername should be null".using(payment.confirmedByUsername == null)
                    "The referenced tokenId must be equal to the id provided in payment state".using(
                        referenceManawanToken.id == payment.tokenId
                    )
                }
            }

            is Commands.BurnLeasingPayments  -> {
                val payments = tx.inputsOfType<Payment>()
                val burnReason = tx.requireSingleReferenceOfType<BurnReason>()
                requireThat {
                    "This transaction should have no output states".using(tx.outputs.isEmpty())
                    payments.forEach {
                        "The input payment state should be ${PaymentState.SCHEDULED}".using(it.state == PaymentState.SCHEDULED)
                        "The input payment state should be ${PaymentStatus.LEASING_PAYMENT}".using(it.type == PaymentStatus.LEASING_PAYMENT)
                        "The leasing payment should be for token with id ${burnReason.basisTokenId}".using(it.tokenId == burnReason.basisTokenId)
                    }
                    "The basisToken should be prematurely terminated or default".using(burnReason.burnReason == BurnReasons.EarlyRepayment || burnReason.burnReason == BurnReasons.Default )
                }
            }

            is Commands.BurnProcessingPayment  -> {
                val payments = tx.inputsOfType<Payment>()
                requireThat {
                    "This transaction should have no output states of type Payment".using(tx.outputsOfType<Payment>().isEmpty())
                    payments.forEach {
                        "The input payment state should be ${PaymentState.PROCESSING}".using(it.state == PaymentState.PROCESSING)
                        "The input payment state should be ${PaymentStatus.DEFAULT_PAYMENT} or ${PaymentStatus.EARLY_REPAYMENT}".using(it.type == PaymentStatus.DEFAULT_PAYMENT || it.type == PaymentStatus.EARLY_REPAYMENT)
                    }
                }
            }
        }
    }
}