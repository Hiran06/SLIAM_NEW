package com.r3.manawan.api.repository.projections

interface IndustryConcentrationPj {
    val customerIndustryCode: String
    val totalCount: Int
    val rank: Int
}