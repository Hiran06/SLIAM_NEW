package com.r3.ncr.api.repository.converter

import com.r3.ncr.api.enums.FileImpexAction
import javax.persistence.AttributeConverter
import javax.persistence.Converter

@Converter
class ImpexActionAttributeConverter : AttributeConverter<FileImpexAction, String> {
    override fun convertToDatabaseColumn(attribute: FileImpexAction): String {
        return when (attribute){
            FileImpexAction.DOWNLOAD -> "D"
            else -> "U"
        }
    }

    override fun convertToEntityAttribute(dbData: String): FileImpexAction {
        return when (dbData){
            "D" -> FileImpexAction.DOWNLOAD
            else -> FileImpexAction.UPLOAD
        }
    }
}