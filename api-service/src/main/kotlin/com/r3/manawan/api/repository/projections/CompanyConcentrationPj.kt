package com.r3.manawan.api.repository.projections

interface CompanyConcentrationPj {
    val company: String
    val totalCount: Int
    val rank: Int
}
