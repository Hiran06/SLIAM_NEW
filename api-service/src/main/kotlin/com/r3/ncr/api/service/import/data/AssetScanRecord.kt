package com.r3.ncr.api.service.import.data

import java.time.LocalDate

data class AssetScanRecord (
    val srNbr: String? = null,
    val taskNbr: String? = null,
    val siteNbr: String? = null,
    val scanLatitude: String? = null,
    val scanLongitude: String? = null,
    val endDate: String? = null,
    val serialNbr: String? = null,
    val pid: String? = null,
    val accuracy: String? = null,
    val mcn: String? = null,
    val coverageCd: String? = null,
)