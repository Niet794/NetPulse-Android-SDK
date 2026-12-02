package com.netpulse.sdk

import android.content.Context
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class NetPulseInterceptor(context: Context) : Interceptor {

    private val appContext = context.applicationContext
    private val notificationHelper = NetPulseNotificationHelper(appContext)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        val method = request.method
        val reqHeaders = request.headers.toString().trim()
        val reqBody = extractRequestBody(request)
        val startNs = System.nanoTime()

        return try {
            val response = chain.proceed(request)
            val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)
            val resHeaders = response.headers.toString().trim()
            val rawBody = try {
                response.peekBody(250_000L).string()
            } catch (_: Exception) {
                ""
            }

            val log = NetworkLog(
                url = url,
                method = method,
                statusCode = response.code,
                durationMs = durationMs,
                requestHeaders = reqHeaders,
                requestBody = formatJsonIfPossible(reqBody),
                responseHeaders = resHeaders,
                responseBody = formatJsonIfPossible(rawBody),
                errorMessage = if (!response.isSuccessful) response.message.ifEmpty { "HTTP Error ${response.code}" } else null
            )

            NetPulseRepository.addLog(log)
            notificationHelper.showLogNotification(log)
            response
        } catch (e: IOException) {
            val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)

            val errorLog = NetworkLog(
                url = url,
                method = method,
                statusCode = null,
                durationMs = durationMs,
                requestHeaders = reqHeaders,
                requestBody = formatJsonIfPossible(reqBody),
                errorMessage = e.localizedMessage ?: "Network / Timeout Error"
            )

            NetPulseRepository.addLog(errorLog)
            notificationHelper.showLogNotification(errorLog)
            throw e
        }
    }

    private fun extractRequestBody(request: Request): String {
        val body = request.body ?: return ""
        return try {
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8()
        } catch (_: Exception) {
            ""
        }
    }

    private fun formatJsonIfPossible(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }
}
