package com.netpulse.sdk

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Immutable
data class NetworkLog(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val method: String,
    val statusCode: Int?,
    val durationMs: Long,
    val requestHeaders: String = "",
    val requestBody: String = "",
    val responseHeaders: String = "",
    val responseBody: String = "",
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    val isSuccess: Boolean
        get() = statusCode != null && statusCode in 200..299

    val isSlow: Boolean
        get() = durationMs > 1000L

    val formattedTime: String
        get() = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date(timestamp))

    val shortEndpoint: String
        get() = url.substringAfter("//").substringAfter("/", "/")

    fun toShareableReport(): String = buildString {
        appendLine("=== NetPulse API Report ===")
        appendLine("URL: $method $url")
        appendLine("Status: ${statusCode ?: "FAILED"} (${durationMs}ms)")
        appendLine("Time: $formattedTime")
        if (!errorMessage.isNullOrBlank()) appendLine("Error: $errorMessage")
        if (requestHeaders.isNotBlank()) appendLine("\n--- Request Headers ---\n$requestHeaders")
        if (requestBody.isNotBlank()) appendLine("\n--- Request Body ---\n$requestBody")
        if (responseHeaders.isNotBlank()) appendLine("\n--- Response Headers ---\n$responseHeaders")
        if (responseBody.isNotBlank()) appendLine("\n--- Response Body ---\n$responseBody")
    }
}
