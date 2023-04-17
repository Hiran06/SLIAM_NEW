package com.r3.ncr.api.utils

import com.google.common.io.ByteStreams
import org.apache.commons.lang3.time.DateUtils
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.*


object ImpexUtil {

    private const val EMAIL_REGEX = "^[A-Za-z](.*)([@]{1})(.{1,})(\\.)(.{1,})";

    fun hasCSVFormat(file: MultipartFile): Boolean {
        return "text/csv" == file.contentType
    }

    fun getCheckSum(ins: InputStream) = MessageDigest.getInstance("MD5").digest(ByteStreams.toByteArray(ins)).toString()

    fun isEmailValid(email: String): Boolean {
        return EMAIL_REGEX.toRegex().matches(email);
    }

    fun splitToArray(inputString: String, delimiter: String = ","): Array<String> = inputString.split(delimiter).toTypedArray()

    fun splitToList(inputString: String, delimiter: String = ","): List<String> = inputString.split(delimiter)

}