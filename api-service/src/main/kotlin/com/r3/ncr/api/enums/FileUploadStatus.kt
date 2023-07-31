package com.r3.ncr.api.enums

enum class FileUploadStatus {
    FilePersisted,
    NonStarted,
    InProcessQueue,
    InProgress,
    Completed,
    Aborted,
    Paused,
    Failed
}

enum class FileImpexAction {
    UPLOAD,
    DOWNLOAD
}