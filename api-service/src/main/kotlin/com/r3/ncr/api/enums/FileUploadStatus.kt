package com.r3.ncr.api.enums

enum class FileUploadStatus {
    FilePersisted,
    InProcessQueue,
    InProgress,
    Completed,
    Aborted,
    Failed
}

enum class FileImpexAction {
    UPLOAD,
    DOWNLOAD
}

enum class ImportEngineProcessingStatus {
    NoBatchJobToProcess,
    BatchJobInProcess,
    BatchJobInPipeline

}
