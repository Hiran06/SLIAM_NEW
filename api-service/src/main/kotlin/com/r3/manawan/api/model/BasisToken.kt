package com.r3.manawan.api.model

import com.r3.manawan.api.model.enum.PaymentMethod
import com.r3.manawan.api.model.enum.Status
import com.r3.manawan.cordapp.states.PaymentStateStatus
import java.math.BigDecimal
import java.time.LocalDate
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.ManyToOne
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "basistokens")
data class BasisToken(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String?,

    @Column(name = "originator_id")
    val originatorId: String,

    @Column(name = "business_type", nullable = false)
    val businessType: String,

    @Column(name = "customer_id", nullable = false)
    val customerId: String,

    @Column(name = "customer_given_name", nullable = true)
    val customerGivenName: String?,

    @Column(name = "customer_name_1", nullable = true)
    val name1: String?,

    @Column(name = "customer_name_2", nullable = true)
    val name2: String?,

    @Column(name = "customer_name_3", nullable = true)
    val name3: String?,

    @Column(name = "customer_street_address", nullable = false)
    val streetAddress: String,

    @Column(name = "customer_city", nullable = false)
    val city: String,

    @Column(name = "customer_postal_code", nullable = false)
    val postalCode: String,

    @Column(name = "customer_country", nullable = false)
    val country: String,

    @Column(name = "customer_tax_id", nullable = false)
    val taxId: String,

    @Column(name = "customer_vat_id", nullable = false)
    val vatId: String,

    @Column(name = "crefo_id", nullable = false)
    val crefoId: String,

    @Column(name = "crefo_pd", nullable = false)
    val crefoPd: BigDecimal,

    @Column(name = "crefo_score", nullable = false)
    val crefoScore: Int,

    @Column(name = "date_index", nullable=false)
    val dateIndex: LocalDate,

    @Column(name = "customer_industry_code", nullable = false)
    val customerIndustryCode: String,

    @Column(name = "commercial_register", nullable = false)
    val commercialRegister: String,

    @Column(name = "commercial_register_number", nullable = false)
    val commercialRegisterNumber: String,

    @Column(name = "contract_number", nullable = false)
    val contractNumber: Int?,

    @Column(name = "payment_cycle", nullable = true)
    val paymentCycle: Int,

    @Column(name = "payment_method", nullable = true)
    @Enumerated(EnumType.STRING)
    val paymentMethod: PaymentMethod,

    @Column(name = "activation_date", nullable = true)
    val activationDate: LocalDate,

    @Column(name = "date_order_income", nullable = true)
    val dateOrderIncome: LocalDate,

    @Column(name = "asset_class", nullable = false)
    val assetClass: String,

    @Column(name = "asset_model", nullable = false)
    val assetModel: String,

    @Column(name = "asset_serial", nullable = false)
    val assetSerial: String,

    @Column(name = "asset_purchase_price", nullable = false)
    val assetPurchasePrice: BigDecimal,

    @Column(name = "asset_purchase_currency", nullable = false)
    val assetPurchaseCurrency: String,

    @Column(name = "legal_contract_start_date", nullable = false)
    val legalContractStartDate: LocalDate,

    @Column(name = "legal_contract_end_date", nullable = false)
    val legalContractEndDate: LocalDate,

    @Column(name = "legal_contract_delivery_date", nullable = false)
    val deliveryDate: LocalDate,

    @Column(name = "legal_contract_term_moths", nullable = false)
    val legalContractTermMoths: Int,

    @Column(name = "legal_contract_type", nullable = false)
    val legalContractType: String,

    @Column(name = "legal_contract_residual_value", nullable = false)
    val legalContractResidualValue: BigDecimal,

    @Column(name = "legal_contract_monthly_rate", nullable = false)
    val legalContractMonthlyRate: BigDecimal,

    @Column(name = "legal_contract_monthly_insurance_rate", nullable = false)
    val legalContractMonthlyInsuranceRate: BigDecimal,

    @Column(name = "legal_contract_leasing_factor", nullable = false)
    val legalContractLeasingFactor: BigDecimal,

    @Column(name = "original_claim", nullable = false)
    val originalClaim: BigDecimal,

    @Column(name = "remaining_term", nullable = false)
    val remainingTerm: Int,

    @Column(name = "outstanding_claim", nullable = false)
    val outstandingClaim: BigDecimal,

    @Column(name = "overdue_payments", nullable = false)
    val overduePayments: Int,

    @Column(name = "contract_status", nullable = false)
    val contractStatus: Int,

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    val status: Status?,

    @Column(name = "ledger_id")
    val ledgerId: String?,

    @ManyToOne
    @JoinColumn(name = "file_id", referencedColumnName = "id")
    val fileStorage: FileStorage? = null,

    @Column(name = "manawan_token_id")
    val manawanTokenId: String? = null,

    @Column(name = "payment_state")
    @Enumerated(EnumType.STRING)
    val paymentState: PaymentStateStatus?
)