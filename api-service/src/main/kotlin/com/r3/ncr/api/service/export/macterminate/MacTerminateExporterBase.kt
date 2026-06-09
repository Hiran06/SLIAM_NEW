package com.r3.ncr.api.service.export.macterminate

import com.r3.ncr.api.service.export.BaseBulkExporter

abstract class MacTerminateBulkExporter : BaseBulkExporter() {
    protected val macTerminateHeaderArray = arrayOf(
        "Row # * ",
        "Transaction Type *",
        "Country Code *",
        "Terminate Level *",
        "Customer Number *",
        "Contract Number *",
        "Modifier Number *",
        "Suspend Credits",
        "Service Line Number",
        "Service Name",
        "Site Number",
        "Subline Number",
        "Covered Site?",
        "Product ID",
        "Serial Number",
        "Item Instance Number",
        "Termination Date *",
        "Termination Reason *",
        "Termination Authorization *"
    )
}