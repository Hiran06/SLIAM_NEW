package com.r3.manawan.api.repository

import com.r3.manawan.api.model.Approval
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ApprovalRepository : JpaRepository<Approval, String?>