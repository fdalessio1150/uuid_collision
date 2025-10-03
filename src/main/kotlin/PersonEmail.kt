package br.com.poc

import java.util.UUID

data class PersonEmail(
    val randomId: UUID,
    val personId: UUID,
    val tenantId: UUID,
    val email: String,
    val emailMd5: String,
    val emailId: UUID
)
