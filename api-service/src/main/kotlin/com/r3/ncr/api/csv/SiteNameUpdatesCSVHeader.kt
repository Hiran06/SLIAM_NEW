package com.r3.ncr.api.csv

enum class SiteNameUpdatesCSVHeader(val header: String, val field: String) {
    customerNbr("Customer No.", "customerNbr"),
    customerName("Customer Name", "customerName"),
    siteId("Site ID", "siteId"),
    addressLine1("Address Line1", "addressLine1"),
    addressLine2("Address Line2", "addressLine2"),
    city("City", "city"),
    state("State", "state"),
    oldSiteName("Current Site Name", "oldSiteName"),
    newSiteName("Requested Site Name", "newSiteName"),
    updateRequestTimestamp("Requested Date", "updateRequestTimestamp"),
    updateRequestedBy("Requestor", "updateRequestedBy"),
    updateCompleteTimestamp("Completed Date", "updateCompleteTimestamp"),
    status("Status", "status"),
    note("Note", "note")
}