package com.r3.manawan.api.model

import com.fasterxml.jackson.annotation.JsonIgnore
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.JoinColumns
import javax.persistence.ManyToOne
import javax.persistence.Table
import org.hibernate.annotations.GenericGenerator

@Entity
@Table(name = "manawan_company_concentration")
class ManawanTokenCompanyConcentration(

    @Id
    @Column(name = "id")
    @GeneratedValue(generator = "system-uuid")
    @GenericGenerator(name = "system-uuid", strategy = "uuid2")
    val id: String?,

    @Column(name = "company")
    val company: String,

    @Column(name = "total_count")
    val totalCount: Int,

    @Column(name="company_percentage")
    val companyPercentage: Double,

    @Column(name = "rank")
    val rank: Int,

    @JsonIgnore
    @ManyToOne
    @JoinColumns(
        JoinColumn(name = "manawan_token_id", referencedColumnName = "id"),
        JoinColumn(name = "date", referencedColumnName = "date")
    )
    val monthlyReport: ManawanTokenMonthlyReport?
)
