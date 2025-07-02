package com.r3.ncr.api.csv

enum class CustomerAssetCSVHeader(val header: String, val field: String) {
    addressLine1("Address Line1", "addressLine1"),
    addressLine2("Address Line2", "addressLine2"),
    city("City", "city"),
    state("State", "state"),
    siteName("Site Name", "siteName"),
    ncrSiteId("Site Number", "ncrSiteId"),
    serialNbr("Serial Number", "serialNbr"),
    productId("PID", "productId"),
    installedTs("Install Date", "installedTs"),
    serviceTag("Service Tag", "serviceTag"),
    customerNbr("Customer Number", "customerNbr"),
    entitlement("Entitlement (Y/N)", "entitlement"),

}