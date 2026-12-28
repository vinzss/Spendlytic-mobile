package com.spendlytic.mobile.core.network

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("status") val status: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("data") val data: T? = null
) {
    val isSuccess: Boolean
        get() = status.equals("success", ignoreCase = true)

    fun errorMessage(fallback: String = "Terjadi kesalahan pada server."): String =
        message?.takeIf { it.isNotBlank() }
            ?: error?.takeIf { it.isNotBlank() }
            ?: fallback
}
