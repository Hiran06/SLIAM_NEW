package com.r3.ncr.api.utils

import com.google.common.io.ByteStreams
import org.springframework.util.DigestUtils
import org.springframework.web.multipart.MultipartFile
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest


object ImpexUtil {

    private const val EMAIL_REGEX = "^[A-Za-z](.*)([@]{1})(.{1,})(\\.)(.{1,})";

    fun getCheckSum(ins: InputStream): String {
        return DigestUtils.md5DigestAsHex(ins)
    }

    fun isEmailValid(email: String): Boolean {
        return EMAIL_REGEX.toRegex().matches(email);
    }

    fun splitToArray(inputString: String, delimiter: String = ","): Array<String> = inputString.split(delimiter).toTypedArray()

    fun splitToList(inputString: String, delimiter: String = ","): List<String> = inputString.split(delimiter)

}