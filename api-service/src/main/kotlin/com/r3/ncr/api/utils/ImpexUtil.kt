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

    private val trueValSet = setOf<String>("true", "yes", "1")
    private const val EMAIL_REGEX = "^[A-Za-z](.*)([@]{1})(.{1,})(\\.)(.{1,})";

    fun hasCSVFormat(file: MultipartFile): Boolean {
        return "text/csv" == file.contentType
    }

    fun getCheckSum(file: File) = MessageDigest.getInstance("MD5").digest(ByteStreams.toByteArray(file.inputStream())).toString()

    fun toBooleanVal(inputVal: String?): Boolean {
        return inputVal?.toLowerCase() in trueValSet
    }

    fun isEmailValid(email: String): Boolean {
        return EMAIL_REGEX.toRegex().matches(email);
    }

    fun toLocalDateTime(
        dateString: String,
        dateFormats: Array<String> = arrayOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "yy/MM/dd")
    ): LocalDateTime {
        val date: Date = DateUtils.parseDate(dateString, *dateFormats)
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
    }

    fun splitToArray(inputString: String, delimiter: String = ","): Array<String> = inputString.split(delimiter).toTypedArray()

    fun splitToList(inputString: String, delimiter: String = ","): List<String> = inputString.split(delimiter)

}