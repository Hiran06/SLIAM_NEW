package com.r3.ncr.cordapp.flows

import net.corda.core.serialization.CordaSerializable

@CordaSerializable
enum class StatusCode(val code: Int, val msg: String) {
    SUCCESS(0, "Success!"),

    CONTRACT_VERIFICATION_FAILURE(1000, "EC-1000: Contract {{0}} failed to verify command {{1}}"),
    NO_CUSTOMER_TO_ASSET(1100, "EC-1100: Customer must be present on Asset to initiate Update Proposal"),
    DUPLICATE_ASSET(1200, "EC-1200: Asset with SerialNbr {{0}} already exist"),
    LIST_IS_EMPTY(1300, "The list should not be empty"),
    FLOW_CHECK_FAILURE(1400, "EC-1400: Contract {{0}} failed to verify command {{1}}"),
    NO_SUCH_ASSET(1500, "EC-1500: No Such Asset with Id {{0}} exist"),
    DUPLICATE_CONTRACT(1600, "EC-1600: Contract with ContractNbr {{0}} already exist"),
    ASSET_WITHOUT_CUSTOMER(1700, "EC-1500: No customer assigned to Asset with Id {{0}} exist"),
    NO_SUCH_CONTRACT(1800, "EC-1800: No Such Contract with Id {{0}} exist"),
    NO_SUCH_PROPOSAL(1900, "EC-1900: No Such Proposal with Id {{0}} exist"),
    OPEN_PROPOSAL_EXIST(2000, "EC-2000: Open Proposal Exist for AssetID {{0}}"),
    NOTHING_TO_UPDATE(2100, "EC-2100: Nothing to Update for Id {{0}}"),
    CUSTOMER_MOVE_NOT_ALLOWED(2300, "EC-2300: Customer Move Not Allowed for Id {{0}}"),
    SOMETHING_WENT_WRONG(2200, "EC-2200: Something went wrong");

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
        FlowResult<T>(StatusCode.SUCCESS.code, result, StatusCode.SUCCESS.msg,null){
        override fun toString(): String {
            return "Success(result=$result)"
        }
    }

    @CordaSerializable
    class Error<T>(private val statusCode: StatusCode, override val e: Exception? = null, override val result: T? = null, override val msg: String) :
        FlowResult<T>(statusCode.code, result, msg , e) {
            constructor(statusCode: StatusCode, e: Exception? = null, result: T? = null, vararg args: String) : this(statusCode, e, result, statusCode.resolveMessage(*args))
            override fun toString(): String {
                return "Error(statusCode=$statusCode, e=$e, msg='$msg')"
            }

    }
}