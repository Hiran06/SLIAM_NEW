package com.r3.ncr.api.repository.projections

interface CombinedServiceProjection {
    val serviceType: String?
    val serviceDescription: String?
    val serviceNbr: String?
    val contractModifier: String?
    val contractNbr: String?
    val serviceStatus: String?
    val recommendedAction: String?
}

