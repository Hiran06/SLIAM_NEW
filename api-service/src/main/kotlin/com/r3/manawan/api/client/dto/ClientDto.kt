package com.r3.manawan.api.client.dto

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.cordapp.states.PaymentStateStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class ManawanTokenDto(
    val id: UUID?,
    val investorName: String,
    val startDate: LocalDate,
    val crefoLowerBound: Int,
    val crefoUpperBound: Int,
    val companyMaxConcentrationPercent: Int,
    val industryMaxConcentrationPercent: Int,
    val plannedNominal: Int,
    val rampUpPeriod: Int,
    val nominalCouponPercent: Double,
    val couponPaymentFrequencyMonths: Int,
    val approvalStatus: TokenApproval = TokenApproval.UNAPPROVED,
    val rating: TokenRatingDto,
    val createdBy: String = "",
    val createdDate: LocalDate = LocalDate.now(),
    val approvedBy: String? = null,
    val approvedDate: LocalDate? = null,
    val updatedDate: LocalDate? = null,
    val assetType: String,
    val tokenName: String,
    val assetResidualValuePercent: Int,
    val originatorNames: List<String>,
    val discountPercent: Double,
    val maxLeasingPeriod: Int,
    val couponPaymentOffset: Int,
    val upfrontFeePercent: Double,
    val runningFeePercent: Double,
    val cashPayoutPercent: Double,
    val maxAverageCrefoScore: Int,
    val weightedCrefoScore: Double = 0.0,
    val notionalValue: Double? = null
)

fun ManawanTokenDto.addCreatedBy(createdBy: String) = copy(createdBy = createdBy)

data class TokenRatingDto(
    val creditRating: String,
    val esgRating: String
)

enum class TokenApproval {
    UNAPPROVED, APPROVED
}

data class BasisTokenDto(
    val originatorId: UUID,
    val businessType: String,
    val customer: CustomerDto,
    val asset: AssetDto,
    val contract: LeasingContractDto,
    val id: String?,
    val manawanTokenId: String?,
    val paymentState: PaymentStateStatus?
)

data class BasisTokenStateDto(
    val originatorId: UUID,
    val ledgerId: String,
    val manawanTokenId: String?,
    val paymentStateStatus: PaymentStateStatus
)

data class BurnReasonStateDto(
    val tokenId: String,
    val ledgerId: String,
    val burnReason: String
)

data class LeasingContractDto(
    val contractStartDate: LocalDate,
    val contractTermMonths: Int,
    val contractType: String,
    val residualValue: BigDecimal,
    val monthlyRate: BigDecimal,
    val monthlyInsuranceRate: BigDecimal,
    val leasingFactor: BigDecimal
)

data class CustomerDto(
    val id: String,
    val givenName: String? = null,
    val name1: String? = null,
    val name2: String? = null,
    val name3: String? = null,
    val address: AddressDto,
    val taxId: String,
    val vatId: String,
    val crefoScore: CrefoScoreDto,
    val industryCode: String
)

data class CrefoScoreDto(
    val id: String,
    val pd: BigDecimal,
    val score: Int
)

data class AddressDto(
    val streetAddress: String,
    val city: String,
    val postalCode: String,
    val country: String
)

data class AssetDto(
    val assetClass: String,
    val model: String,
    val serial: String,
    val purchasePrice: BigDecimal,
    val purchaseCurrency: String
)

data class BasisTokenUploads(
    val status: String,
    val percentComplete: Int,
    val created: Int,
    val refused: Int,
    val id: String,
    val createdDate: LocalDate,
    val updatedDate: LocalDate
)

fun BasisToken.toDto(): BasisTokenDto {
    val crefo = CrefoScoreDto(
        id = crefoId,
        pd = crefoPd,
        score = crefoScore
    )

    val address = AddressDto(
        streetAddress = streetAddress,
        city = city,
        postalCode = postalCode,
        country = country
    )

    val customer = CustomerDto(
        id = customerId,
        givenName = customerGivenName,
        name1 = name1,
        name2 = name2,
        name3 = name3,
        address = address,
        taxId = taxId,
        vatId = vatId,
        crefoScore = crefo,
        industryCode = customerIndustryCode
    )

    val asset = AssetDto(
        assetClass = assetClass,
        model = assetModel,
        serial = assetSerial,
        purchasePrice = assetPurchasePrice,
        purchaseCurrency = assetPurchaseCurrency
    )

    val contract = LeasingContractDto(
        contractStartDate = legalContractStartDate,
        contractTermMonths = legalContractTermMoths,
        contractType = legalContractType,
        residualValue = legalContractResidualValue,
        monthlyRate = legalContractMonthlyRate,
        monthlyInsuranceRate = legalContractMonthlyInsuranceRate,
        leasingFactor = legalContractLeasingFactor
    )

    return BasisTokenDto(
        originatorId = UUID.fromString(originatorId),
        businessType = businessType,
        customer = customer,
        asset = asset,
        contract = contract,
        id = null,
        manawanTokenId = manawanTokenId,
        paymentState = null
    )
}