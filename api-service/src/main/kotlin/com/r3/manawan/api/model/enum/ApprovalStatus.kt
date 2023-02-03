package com.r3.manawan.api.model.enum

enum class ApprovalStatus {
    NotApproved,
    Approved;

    fun convertToCordaEnum(): com.r3.manawan.cordapp.states.ApprovalStatus {
        when(this) {
            Approved -> return com.r3.manawan.cordapp.states.ApprovalStatus.APPROVED
            NotApproved -> return com.r3.manawan.cordapp.states.ApprovalStatus.UNAPPROVED
        }
    }
}