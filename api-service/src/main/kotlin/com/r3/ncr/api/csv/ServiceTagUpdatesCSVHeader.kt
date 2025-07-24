package com.r3.ncr.api.csv

enum class ServiceTagUpdatesCSVHeader(val header: String, val field: String) {
    customerNbr("Customer No.", "customerNbr"),
    customerName("Customer Name", "customerName"),
    productId("Product ID", "productId"),
    serialNbr("Serial Number", "serialNbr"),
    oldServiceTag("Current Service Tag", "oldServiceTag"),
    newServiceTag("Requested Service Tag", "newServiceTag"),
    updateRequestTimestamp("Requested Date", "updateRequestTimestamp"),
    updateRequestedBy("Requestor", "updateRequestedBy"),
    updateCompleteTimestamp("Completed Date", "updateCompleteTimestamp"),
    status("Status", "status"),
    note("Note", "note")
}