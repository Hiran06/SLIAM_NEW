package com.r3.manawan.api.repository

import com.r3.manawan.api.model.BasisToken
import com.r3.manawan.api.model.FileStorage
import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.api.service.BasisTokenQueryCriteria
import com.r3.manawan.api.service.BasisTokenQuerySpecificationBuilder
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.junit.jupiter.SpringExtension

@ExtendWith(SpringExtension::class)
@DataJpaTest
open class BasisTokenRepositoryTest {

    @Autowired
    lateinit var basisTokenRepository: BasisTokenRepository

    @Autowired
    lateinit var fileRepository: FileRepository

    fun buildToken(originatorId: String, status: Status, contractNumber: Int, fileStorage: FileStorage) : BasisToken {

        return BasisToken(
            id = null,
            originatorId = originatorId,
            businessType = "String",
            customerId = UUID.randomUUID().toString(),
            customerGivenName = null,
            name1 = null,
            name2 = null,
            name3 = null,
            streetAddress = "100 High St",
            city = "Berlin",
            postalCode = "AAA",
            country = "DE",
            taxId = "123",
            vatId = "123",
            crefoId = "123",
            crefoPd = BigDecimal.valueOf(0),
            crefoScore = 100,
            dateIndex = LocalDate.now(),
            customerIndustryCode = "Leasing",
            commercialRegister = "ABC",
            commercialRegisterNumber = "ABC",
            contractNumber = contractNumber,
            paymentCycle = 1,
            paymentMethod = PaymentMethod.L,
            activationDate = LocalDate.now(),
            dateOrderIncome = LocalDate.now(),
            assetClass = "Bike",
            assetModel = "Cube Stereo",
            assetSerial = "12345",
            assetPurchasePrice = BigDecimal.valueOf(2000.00),
            assetPurchaseCurrency = "EUR",
            legalContractStartDate = LocalDate.now(),
            legalContractEndDate = LocalDate.now().plusYears(2),
            deliveryDate = LocalDate.now(),
            legalContractTermMoths = 24,
            legalContractType = "",
            legalContractResidualValue = BigDecimal.valueOf(100.00),
            legalContractMonthlyRate = BigDecimal.valueOf(10.0),
            legalContractMonthlyInsuranceRate = BigDecimal.valueOf(1.0),
            legalContractLeasingFactor = BigDecimal.valueOf(1.0),
            originalClaim = BigDecimal.valueOf(2000.00),
            remainingTerm = 24,
            outstandingClaim = BigDecimal.valueOf(2000.00),
            overduePayments = 0,
            contractStatus = 0,
            status = status,
            ledgerId = null,
            fileStorage = fileStorage,
            manawanTokenId = null,
            paymentState = null
        )
    }

    @Test
    @DirtiesContext
    fun test_repo_save_and_find_by_id() {
        val originatorId = UUID.randomUUID().toString()
        val file1 = fileRepository.saveAndFlush(FileStorage())
        val token = basisTokenRepository.save(buildToken(originatorId, Status.NonStarted, 1, file1))
        assertEquals(token.id, basisTokenRepository.findById(token.id!!).get().id)
    }

    @Test
    @DirtiesContext
    fun test_repo_save_and_find_by_example() {
        val file1 = fileRepository.saveAndFlush(FileStorage())
        val file2 = fileRepository.saveAndFlush(FileStorage())

        basisTokenRepository.save(buildToken("originator1", Status.Completed, 11, file1))
        basisTokenRepository.save(buildToken("originator1", Status.Completed, 12, file1))
        basisTokenRepository.save(buildToken("originator1", Status.Aborted, 13, file2))
        basisTokenRepository.save(buildToken("originator2", Status.NonStarted, 21, file2))
        basisTokenRepository.flush()

        assertEquals(3, basisTokenRepository.findAll(
            BasisTokenQuerySpecificationBuilder.build(BasisTokenQueryCriteria(originatorId = "originator1"))).size)
        assertEquals(1, basisTokenRepository.findAll(
            BasisTokenQuerySpecificationBuilder.build(BasisTokenQueryCriteria(originatorId = "originator1", status = Status.Aborted))).size)
        assertEquals(2, basisTokenRepository.findAll(
            BasisTokenQuerySpecificationBuilder.build(BasisTokenQueryCriteria(fileId = file1.id))).size)
        assertEquals(1, basisTokenRepository.findAll(
            BasisTokenQuerySpecificationBuilder.build(BasisTokenQueryCriteria(contractNumber = 11))).size)
    }
}