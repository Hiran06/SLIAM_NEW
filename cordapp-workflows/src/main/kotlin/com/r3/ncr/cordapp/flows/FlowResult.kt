package com.r3.ncr.cordapp.flows

import net.corda.core.serialization.CordaSerializable

@CordaSerializable
enum class StatusCode(val code: Int, val msg: String) {
    SUCCESS(0, "Success!"),

    CONTRACT_VERIFICATION_FAILURE(1000, "EC-1000: Contract {{0}} failed to verify command {{1}}"),

    NO_CUSTOMER_TO_ASSET(1100, "EC-1100: Customer must be present on Asset to initiate Update Proposal"),

    DUPLICATE_ASSET(1200, "EC-1200: Asset with SerialNbr {{0}} already exist"),

    // General errors
    LIST_IS_EMPTY(1300, "The list should not be empty"),

    FLOW_CHECK_FAILURE(1400, "EC-1400: Contract {{0}} failed to verify command {{1}}");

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