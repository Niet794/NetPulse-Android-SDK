#  NetPulse — Lightweight Android Network Inspector SDK

[![](https://jitpack.io)](https://jitpack.io)

**NetPulse** is an open-source, lightweight in-app HTTP inspector library for Android built with **Kotlin**, **OkHttp Interceptors**, and **Jetpack Compose**. It empowers Android developers and QA testers to inspect live API calls, HTTP status codes, response latency, headers, and formatted JSON payloads directly on the device—without needing a USB connection or Logcat.

---

## Key Features
* **1-Line OkHttp Integration:** Plug `NetPulseInterceptor(context)` into any `OkHttpClient`.
* **Full Payload & Header Inspection:** Tap any request to inspect **Overview**, **Request**, and **Response** tabs with auto-formatted JSON (`JSONObject` / `JSONArray`).
* **Smart Search & Filters:** Filter live traffic by endpoint URL, HTTP method, `200 OK`, `Failed`, or `Slow (>1000ms)` requests.
* **1-Tap Bug Sharing:** Export and share complete API failure reports directly via WhatsApp, Slack, or Email.
* **Memory-Safe & Isolated:** Uses `applicationContext` to avoid UI leaks, `response.peekBody()` to safely read streams without breaking Retrofit, and `taskAffinity` + `singleTop` to keep the host app's back stack clean.

---

## Installation (Gradle Kotlin DSL)

### 1. Add JitPack repository in `settings.gradle.kts`
```kotlin
dependencyResolutionManagement {
    repositories {
        maven { url = uri("https://jitpack.io") }
    }
}
```

### 2. Add NetPulse dependency in `app/build.gradle.kts`
```kotlin
dependencies {
    implementation("com.github.Niet794:NetPulse-Android-SDK:v1.0.0")
}
```

---

## Quick Usage

```kotlin
val okHttpClient = OkHttpClient.Builder()
    .addInterceptor(NetPulseInterceptor(context))
    .build()

val retrofit = Retrofit.Builder()
    .baseUrl("https://example.com")
    .client(okHttpClient)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
```

---

##  Architecture
* **`:netpulse` (`com.android.library`):** Core SDK library (`NetPulseInterceptor`, `NetPulseRepository` with `StateFlow`, `NetPulseNotificationHelper`, and `NetPulseActivity` in Jetpack Compose).
* **`:app` (Sample Playground):** Demo app testing `200 OK`, `404 Not Found`, and network timeout/failure scenarios.
