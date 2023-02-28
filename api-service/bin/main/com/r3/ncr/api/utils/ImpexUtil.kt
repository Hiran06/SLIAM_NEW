package com.r3.ncr.api.utils

import org.springframework.web.multipart.MultipartFile




object ImpexUtil {

    private val trueValSet = setOf<String>("true", "yes", "1")
    fun hasCSVFormat(file: MultipartFile): Boolean {
        return "text/csv" == file.contentType
    }

    fun toBooleanVal(inputVal: String?): Boolean {
        return inputVal in trueValSet
    }

}