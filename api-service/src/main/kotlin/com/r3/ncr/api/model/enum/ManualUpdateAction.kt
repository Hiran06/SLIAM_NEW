package com.r3.ncr.api.model.enum

enum class ManualUpdateAction {
    ADD, MOVE, CANCEL, ADD_AND_MOVE
}

enum class ManualUpdateStatus {
    Submitted, Reviewing, Processing, Completed, Canceled
}