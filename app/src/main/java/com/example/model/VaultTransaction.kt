package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class VaultTransaction(
    val id: String = "",
    val amount: Int = 0,
    val reason: String = "",
    val date: String = ""
)

