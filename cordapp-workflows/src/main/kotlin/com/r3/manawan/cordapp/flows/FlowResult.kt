package com.r3.manawan.cordapp.flows

import net.corda.core.serialization.CordaSerializable

@CordaSerializable
enum class StatusCode(val code: Int, val msg: String) {
    SUCCESS(0, "Success!"),

    CONTRACT_VERIFICATION_FAILURE(1000, "EC-1000: Contract {{0}} failed to verify command {{1}}"),

    // Manawan token errors
    UNKNOWN_manawan_TOKEN(1100, "EC-1100: ManawanToken with id {{0}} not found."),
    NO_ELIGIBLE_manawan_TOKEN(1101, "EC-1101: No eligible ManawanToken found for CREFO score {{0}}"),
    UNCONSUMED_BASIS_TOKENS_EXIST(1102, "EC-1102: Cannot burn ManawanToken {{0}} as unconsumed BasisTokens exist"),

    // Account errors
    UNKNOWN_ACCOUNT(1200, "EC-1200: No account found with name {{0}}"),

    // Basis token errors
    UNKNOWN_BASIS_TOKEN(1300, "EC-1300: BasisToken with id {{0}} not found."),

    // Payment errors
    UNKNOWN_PAYMENT(1400, "EC-1300: Payment with id {{0}} not found."),

    // General errors
    LIST_IS_EMPTY(1900, "The list should not be empty"),

    FLOW_CHECK_FAILURE(2000, "EC-1000: Contract {{0}} failed to verify command {{1}}");

    fun resolveMessage(vararg args: String): String {
        var constructedMessage = msg
        args.forEachIndexed { index, arg ->
            constructedMessage = constructedMessage.replace("{{$index}}", arg)
        }
        return constructedMessage
    }
}

@CordaSerializable
sealed class FlowResult<T>(val code: Int, open val result: T?, open val msg: String, open val e: Exception?) {

    fun isEqual(statusCode: StatusCode) : Boolean { return code == statusCode.code }

    @CordaSerializable
    class Success<T>(override val result: T) :
        FlowResult<T>(StatusCode.SUCCESS.code, result, StatusCode.SUCCESS.msg,null)

    @CordaSerializable
    class Error<T>(val statusCode: StatusCode, override val e: Exception?, override val msg: String) :
        FlowResult<T>(statusCode.code, null, msg ,e) {
            constructor(statusCode: StatusCode, e: Exception?, vararg args: String) : this(statusCode, e, statusCode.resolveMessage(*args))
        }
}