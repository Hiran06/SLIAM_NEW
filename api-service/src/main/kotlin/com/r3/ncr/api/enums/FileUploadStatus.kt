package com.r3.ncr.api.enums

enum class FileUploadStatus {
    FilePersisted,
    NonStarted,
    InProgress,
    Completed,
    Aborted,
    Paused
}

enum class FileImpexAction {
    UPLOAD,
    DOWNLOAD
}