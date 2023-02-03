package com.r3.manawan.api.client.dto


import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.cordapp.states.BasisTokenData
import com.r3.manawan.cordapp.states.BurnReason
import java.util.UUID
import net.corda.core.contracts.StateAndRef

fun BasisToken.convertToData(): BasisTokenData =
    BasisTokenData(
        UUID.fromString(originatorId),
        businessType,
        name1 ?: "N/A",
        customerId,
        customerIndustryCode,
        crefoScore,
        UUID.randomUUID(),
        assetPurchasePrice,
        assetPurchaseCurrency,
        legalContractStartDate,
        legalContractTermMoths,
        legalContractType,
        legalContractResidualValue,
        legalContractMonthlyRate,
        legalContractMonthlyInsuranceRate,
        legalContractLeasingFactor
    )

fun BasisToken.convertToDto(): BasisTokenDto =
    BasisTokenDto(
        id = id.toString(),
        originatorId = UUID.fromString(originatorId),
        businessType = businessType,
        manawanTokenId = manawanTokenId.toString(),
        customer = CustomerDto(
            id = customerId.toString(),
            givenName = "",
            name1 = "",
            address = AddressDto(
                streetAddress = "",
                city = "",
                postalCode = "",
                country = ""
            ),
            industryCode = customerIndustryCode,
            crefoScore = CrefoScoreDto(
                id = UUID.randomUUID().toString(),
                pd = 0.toBigDecimal(),
                score = crefoScore
            ),
            taxId = "",
            vatId = ""
        ),
        asset = AssetDto(
            assetClass = "",
            model = "",
            serial = "",
            purchasePrice = assetPurchasePrice,
            purchaseCurrency = assetPurchaseCurrency
        ),
        contract = LeasingContractDto(
            contractStartDate = legalContractStartDate,
            contractTermMonths = legalContractTermMoths,
            contractType = legalContractType,
            residualValue = legalContractResidualValue,
            monthlyRate = legalContractMonthlyRate,
            monthlyInsuranceRate = legalContractMonthlyInsuranceRate,
            leasingFactor = legalContractLeasingFactor
        ),
        paymentState = paymentState
    )


fun com.r3.manawan.cordapp.states.BasisToken.convertToStateDto(): BasisTokenStateDto = BasisTokenStateDto(originatorId = originatorId, ledgerId = id.toString(), manawanTokenId = manawanTokenId.toString(), paymentStateStatus = paymentStateStatus)

fun BurnReason.convertToStateDto(): BurnReasonStateDto = BurnReasonStateDto(ledgerId = id.toString(), tokenId = basisTokenId.toString(), burnReason = burnReason.toString())

fun StateAndRef<com.r3.manawan.cordapp.states.BasisToken>.convertToDto(): BasisTokenDto = with(state.data) { convertToDto() }

fun List<BasisToken>.toBasisTokenDto() =
    map { token ->
        BasisTokenDto(
            originatorId = UUID.nameUUIDFromBytes(token.originatorId.toByteArray()),
            businessType = token.businessType,
            customer = CustomerDto(
                id = token.customerId,
                givenName = token.customerGivenName,
                name1 = token.name1,
                name2 = token.name2,
                name3 = token.name3,
                address = AddressDto(
                    streetAddress = token.streetAddress,
                    city = token.city,
                    postalCode = token.postalCode,
                    country = token.country
                ),
                taxId = token.taxId,
                vatId = token.vatId,
                crefoScore = CrefoScoreDto(
                    id = token.crefoId,
                    pd = token.crefoPd,
                    score = token.crefoScore
                ),
                industryCode = token.customerIndustryCode
            ),
            asset = AssetDto(
                assetClass = token.assetClass,
                model = token.assetModel,
                serial = token.assetSerial,
                purchasePrice = token.assetPurchasePrice,
                purchaseCurrency = token.assetPurchaseCurrency
            ),
            contract = LeasingContractDto(
                contractStartDate = token.legalContractStartDate,
                contractTermMonths = token.legalContractTermMoths,
                contractType = token.legalContractType,
                residualValue = token.legalContractResidualValue,
                monthlyRate = token.legalContractMonthlyRate,
                monthlyInsuranceRate = token.legalContractMonthlyInsuranceRate,
                leasingFactor = token.legalContractLeasingFactor
            ),
            id = token.id,
            manawanTokenId = token.manawanTokenId,
            paymentState = token.paymentState
        )
    }