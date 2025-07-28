package com.r3.ncr.api.utils

import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

object CSVBuilder {
    fun <T : Any> convertToCSV(enumClass: Class<out Enum<*>>, data: List<T>, dataClass: Class<T>): String {
        val enumConstants = enumClass.enumConstants ?: return ""
        val headerFieldMap = enumConstants.map { e ->
            val enumKClass = e::class
            val props = enumKClass.memberProperties.associateBy { it.name }
            val headerProp = props["header"]
            val fieldProp = props["field"]

            headerProp?.isAccessible = true
            fieldProp?.isAccessible = true

            val headerValue = headerProp?.call(e)?.toString() ?: ""
            val fieldName = fieldProp?.call(e)?.toString() ?: ""

            headerValue to fieldName
        }

        val kDataClass = dataClass.kotlin
        val dataProps = kDataClass.memberProperties.associateBy { it.name }

        val csvBuilder = StringBuilder()
        val headers = headerFieldMap.map { it.first }
        csvBuilder.append(headers.joinToString (separator = ",")).append("\n")

        for (item in data) {
            val row = headerFieldMap.map { (_, fieldName) ->
                val value = dataProps[fieldName]?.apply { isAccessible = true }?.call(item)
                if (value is String)
                    CsvUtils.escapeCsvField(value)
                else
                    value ?: ""
            }
            csvBuilder.append(row.joinToString(",")).append("\n")
        }
        return csvBuilder.toString()
    }
}