package com.r3.manawan.api.client.dto

import com.r3.manawan.cordapp.states.AssetType
import net.corda.core.contracts.StateAndRef
import com.r3.manawan.cordapp.states.ManawanToken
import com.r3.manawan.cordapp.states.ManawanTokenData

fun ManawanTokenDto.convertFromDto(): ManawanTokenData =
    ManawanTokenData(
        investorName = investorName,
        startDate = startDate,
        crefoLowerBound = crefoLowerBound,
        crefoUpperBound = crefoUpperBound,
        companyMaxConcentrationPercent = companyMaxConcentrationPercent,
        industryMaxConcentrationPercent = industryMaxConcentrationPercent,
        plannedNominal = plannedNominal,
        rampUpPeriod = rampUpPeriod,
        nominalCouponPercent = nominalCouponPercent,
        couponPaymentFrequencyMonths = couponPaymentFrequencyMonths,
        creditRating = rating.creditRating,
        esgRating = rating.esgRating,
        createdBy = createdBy,
        assetType = AssetType.valueOf(assetType),
        tokenName = tokenName,
        assetResidualValuePercent = assetResidualValuePercent,
        originatorNames = originatorNames,
        discountPercent = discountPercent,
        maxLeasingPeriod = maxLeasingPeriod,
        couponPaymentOffset = couponPaymentOffset,
        upfrontFeePercent = upfrontFeePercent,
        runningFeePercent = runningFeePercent,
        cashPayoutPercent = cashPayoutPercent,
        maxAverageCrefoScore = maxAverageCrefoScore
    )

fun ManawanToken.convertToDto(): ManawanTokenDto =
    ManawanTokenDto(
        id = id,
        investorName = investorName,
        startDate = startDate,
        crefoLowerBound = crefoLowerBound,
        crefoUpperBound = crefoUpperBound,
        companyMaxConcentrationPercent = companyMaxConcentrationPercent,
        industryMaxConcentrationPercent = industryMaxConcentrationPercent,
        plannedNominal = plannedNominal,
        rampUpPeriod = rampUpPeriod,
        nominalCouponPercent = nominalCouponPercent,
        couponPaymentFrequencyMonths = couponPaymentFrequencyMonths,
        approvalStatus = TokenApproval.valueOf(approvalStatus.name),
        rating = TokenRatingDto(creditRating, esgRating),
        createdBy = createdBy,
        createdDate = createdDate,
        approvedBy = approvedBy,
        approvedDate = approvedDate,
        updatedDate = updatedDate,
        assetType = assetType.toString(),
        tokenName = tokenName,
        assetResidualValuePercent = assetResidualValuePercent,
        originatorNames = originatorNames,
        discountPercent = discountPercent,
        maxLeasingPeriod = maxLeasingPeriod,
        couponPaymentOffset = couponPaymentOffset,
        upfrontFeePercent = upfrontFeePercent,
        runningFeePercent = runningFeePercent,
        cashPayoutPercent = cashPayoutPercent,
        maxAverageCrefoScore = maxAverageCrefoScore,
        notionalValue = notionalValue
    )

fun StateAndRef<ManawanToken>.convertToDto(): ManawanTokenDto = with(state.data) { convertToDto() }
