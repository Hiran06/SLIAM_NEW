package com.r3.ncr.api.service.import

import com.r3.ncr.api.dto.ImportExecutionResponse
import java.io.File
import java.io.InputStream

abstract class BaseBulkImporter {

    abstract fun processImportFile(modifiedBy: String, inputStream: InputStream): ImportExecutionResponse

}