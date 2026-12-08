package com.example.data.tuya

import android.util.Log
import com.example.data.model.DeviceCategory
import com.example.data.model.SmartDevice
import com.example.data.model.TuyaCloudConfig
import com.example.data.model.TuyaRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private const val TAG = "TuyaCloudClient"

data class TuyaTokenResult(
    val accessToken: String,
    val tuyaUid: String,
    val expireSeconds: Long
)

data class TuyaSyncResult(
    val tokenResult: TuyaTokenResult,
    val devices: List<SmartDevice>,
    val statusMessage: String
)

class TuyaCloudClient(
    clientOverride: OkHttpClient? = null
) {
    private val httpClient: OkHttpClient by lazy {
        clientOverride ?: OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
    private var cachedToken: String? = null
    private var cachedAccessId: String? = null
    private var tokenExpiresAtMs: Long = 0L

    /**
     * Quick automated Tuya Cloud OpenAPI v2.0 authentication (grant_type=1)
     * Eliminates manual OAuth browser redirects by computing HMAC-SHA256 signatures directly.
     */
    suspend fun authenticate(
        baseUrl: String,
        accessId: String,
        accessSecret: String
    ): Result<TuyaTokenResult> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = TuyaRegion.requireTrustedBaseUrl(baseUrl)
            val path = "/v1.0/token?grant_type=1"
            val json = executeSignedRequest(
                method = "GET",
                baseUrl = cleanBase,
                pathAndQuery = path,
                accessId = accessId.trim(),
                accessSecret = accessSecret.trim(),
                accessToken = null,
                bodyJson = null
            )
            if (!json.optBoolean("success", false)) {
                val msg = json.optString("msg", "Tuya authentication failed")
                val code = json.optInt("code", -1)
                return@withContext Result.failure(IllegalStateException("Tuya API ($code): $msg"))
            }
            val resultObj = json.getJSONObject("result")
            val token = resultObj.getString("access_token")
            val uid = resultObj.optString("uid", "")
            val expireTime = resultObj.optLong("expire_time", 7200L)

            cachedToken = token
            cachedAccessId = accessId.trim()
            tokenExpiresAtMs = System.currentTimeMillis() + (expireTime - 60).coerceAtLeast(60) * 1000L

            Result.success(
                TuyaTokenResult(
                    accessToken = token,
                    tuyaUid = uid,
                    expireSeconds = expireTime
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Tuya authenticate error", e)
            Result.failure(e)
        }
    }

    /**
     * Authenticates and fetches live devices from Tuya Cloud OpenAPI without manual OAuth steps.
     * Supports both explicit Tuya App UID (/v1.0/users/{uid}/devices) and project-wide device discovery.
     */
    suspend fun quickConnectAndSync(
        config: TuyaCloudConfig,
        firebaseUserId: String
    ): Result<TuyaSyncResult> = withContext(Dispatchers.IO) {
        try {
            val cleanId = config.accessId.trim()
            val cleanSecret = config.accessSecret.trim()
            require(cleanId.isNotBlank() && cleanSecret.isNotBlank()) {
                "Access ID and Access Secret are required for Tuya Cloud API"
            }

            val cleanBase = TuyaRegion.requireTrustedBaseUrl(config.baseUrl)
            val tokenResult = authenticate(cleanBase, cleanId, cleanSecret).getOrThrow()
            val effectiveUid = config.tuyaUid.trim().ifBlank { tokenResult.tuyaUid }

            val path = if (effectiveUid.isNotBlank()) {
                val safeUid = requireSafePathSegment(effectiveUid, "Tuya UID")
                "/v1.0/users/$safeUid/devices"
            } else {
                "/v1.0/iot-03/devices?page_no=1&page_size=20"
            }

            val devicesResponse = executeSignedRequest(
                method = "GET",
                baseUrl = cleanBase,
                pathAndQuery = path,
                accessId = cleanId,
                accessSecret = cleanSecret,
                accessToken = tokenResult.accessToken,
                bodyJson = null
            )

            if (!devicesResponse.optBoolean("success", false)) {
                val msg = devicesResponse.optString("msg", "Failed to list Tuya devices")
                val code = devicesResponse.optInt("code", -1)
                return@withContext Result.failure(IllegalStateException("Tuya Sync ($code): $msg"))
            }

            val rawArray: JSONArray = when {
                devicesResponse.optJSONArray("result") != null ->
                    devicesResponse.getJSONArray("result")
                devicesResponse.optJSONObject("result")?.optJSONArray("list") != null ->
                    devicesResponse.getJSONObject("result").getJSONArray("list")
                else -> JSONArray()
            }

            val parsedDevices = mutableListOf<SmartDevice>()
            for (i in 0 until rawArray.length()) {
                val item = rawArray.getJSONObject(i)
                val deviceId = item.optString("id", "")
                if (deviceId.isBlank()) continue
                val name = item.optString("name", "Tuya Device").take(60)
                val rawCategory = item.optString("category", "dj")
                val mappedCategory = mapTuyaCategory(rawCategory)
                val online = item.optBoolean("online", true)

                var powerOn = false
                var brightness = 80L
                var targetTemp = 24L
                var liveWatts = -1L
                val statusArray = item.optJSONArray("status")
                if (statusArray != null) {
                    for (j in 0 until statusArray.length()) {
                        val dp = statusArray.getJSONObject(j)
                        val dpCode = dp.optString("code", "")
                        when {
                            dpCode == "switch_led" || dpCode == "switch_1" || dpCode == "switch" ->
                                powerOn = dp.optBoolean("value", false)
                            dpCode == "bright_value" || dpCode == "bright_value_v2" ->
                                brightness = (dp.optInt("value", 800) / 10).coerceIn(0, 100).toLong()
                            dpCode == "temp_set" || dpCode == "temp_current" ->
                                targetTemp = dp.optInt("value", 24).coerceIn(16, 32).toLong()
                            dpCode == "cur_power" ->
                                liveWatts = (dp.optLong("value", 0L) / 10L).coerceIn(0L, 5000L)
                        }
                    }
                }

                parsedDevices.add(
                    SmartDevice(
                        userId = firebaseUserId,
                        name = name,
                        category = mappedCategory.key,
                        room = "Living Room",
                        deviceCountLabel = "Tuya Cloud | ${mappedCategory.displayLabel}",
                        tuyaDeviceId = deviceId,
                        powerOn = powerOn,
                        favorite = i < 4,
                        brightness = brightness,
                        targetTemp = targetTemp,
                        powerWatts = if (liveWatts >= 0L) liveWatts else estimateWatts(mappedCategory, powerOn),
                        online = online
                    )
                )
            }

            Result.success(
                TuyaSyncResult(
                    tokenResult = tokenResult.copy(tuyaUid = effectiveUid),
                    devices = parsedDevices,
                    statusMessage = if (parsedDevices.isEmpty()) {
                        "Connected to Tuya Cloud (${config.regionName}). No devices found in project yet."
                    } else {
                        "Synced ${parsedDevices.size} live devices from Tuya Cloud (${config.regionName})."
                    }
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "quickConnectAndSync failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Fetches live DP statuses for an existing Tuya Cloud device (/v1.0/iot-03/devices/{id}/status).
     */
    suspend fun fetchLiveDeviceStatus(
        config: TuyaCloudConfig,
        device: SmartDevice
    ): Result<SmartDevice> = withContext(Dispatchers.IO) {
        try {
            if (!config.linked || config.accessId.isBlank() || config.accessSecret.isBlank() || device.tuyaDeviceId.isBlank()) {
                return@withContext Result.success(device)
            }
            val cleanBase = TuyaRegion.requireTrustedBaseUrl(config.baseUrl)
            val safeDevId = requireSafePathSegment(device.tuyaDeviceId, "Tuya Device ID")
            val token = ensureValidToken(config)
            val response = executeSignedRequest(
                method = "GET",
                baseUrl = cleanBase,
                pathAndQuery = "/v1.0/iot-03/devices/$safeDevId/status",
                accessId = config.accessId.trim(),
                accessSecret = config.accessSecret.trim(),
                accessToken = token,
                bodyJson = null
            )
            if (!response.optBoolean("success", false)) {
                val msg = response.optString("msg", "Failed to read Tuya device status")
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val statusArray = response.optJSONArray("result") ?: return@withContext Result.success(device)
            var powerOn = device.powerOn
            var brightness = device.brightness
            var targetTemp = device.targetTemp
            var watts = device.powerWatts
            for (i in 0 until statusArray.length()) {
                val dp = statusArray.getJSONObject(i)
                when (dp.optString("code", "")) {
                    "switch_led", "switch_1", "switch" -> powerOn = dp.optBoolean("value", powerOn)
                    "bright_value", "bright_value_v2" -> brightness = (dp.optInt("value", 800) / 10).coerceIn(0, 100).toLong()
                    "temp_set", "temp_current" -> targetTemp = dp.optInt("value", 24).coerceIn(16, 32).toLong()
                    "cur_power" -> watts = (dp.optLong("value", 0L) / 10L).coerceIn(0L, 5000L)
                }
            }
            val mappedCategory = DeviceCategory.fromKey(device.category)
            Result.success(
                device.copy(
                    powerOn = powerOn,
                    brightness = brightness,
                    targetTemp = targetTemp,
                    powerWatts = if (watts > 0L || !powerOn) watts else estimateWatts(mappedCategory, powerOn)
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "fetchLiveDeviceStatus failed for ${device.name}: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Sends live DP commands to a Tuya Cloud device (/v1.0/iot-03/devices/{device_id}/commands).
     */
    suspend fun sendDevicePowerCommand(
        config: TuyaCloudConfig,
        tuyaDeviceId: String,
        category: String,
        powerOn: Boolean,
        brightness: Int? = null,
        targetTemp: Int? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!config.linked || config.accessId.isBlank() || config.accessSecret.isBlank() || tuyaDeviceId.isBlank()) {
                return@withContext Result.success(Unit)
            }
            val cleanBase = TuyaRegion.requireTrustedBaseUrl(config.baseUrl)
            val safeDevId = requireSafePathSegment(tuyaDeviceId, "Tuya Device ID")
            val token = ensureValidToken(config)
            val switchCode = when (category) {
                DeviceCategory.LAMP.key, DeviceCategory.LIGHT.key -> "switch_led"
                DeviceCategory.SPEAKER.key, DeviceCategory.AIR_PURIFIER.key, DeviceCategory.VACUUM.key -> "switch"
                else -> "switch_1"
            }

            val commandsArray = JSONArray().apply {
                put(JSONObject().apply {
                    put("code", switchCode)
                    put("value", powerOn)
                })
                if (brightness != null && (category == DeviceCategory.LAMP.key || category == DeviceCategory.LIGHT.key)) {
                    put(JSONObject().apply {
                        put("code", "bright_value_v2")
                        put("value", (brightness.coerceIn(10, 100) * 10))
                    })
                }
                if (targetTemp != null && (category == DeviceCategory.THERMOSTAT.key || category == DeviceCategory.AIR_PURIFIER.key)) {
                    put(JSONObject().apply {
                        put("code", "temp_set")
                        put("value", targetTemp.coerceIn(16, 32))
                    })
                }
            }
            val payload = JSONObject().apply {
                put("commands", commandsArray)
            }.toString()

            val response = executeSignedRequest(
                method = "POST",
                baseUrl = cleanBase,
                pathAndQuery = "/v1.0/iot-03/devices/$safeDevId/commands",
                accessId = config.accessId.trim(),
                accessSecret = config.accessSecret.trim(),
                accessToken = token,
                bodyJson = payload
            )
            if (!response.optBoolean("success", false)) {
                val msg = response.optString("msg", "Tuya command failed")
                return@withContext Result.failure(IllegalStateException(msg))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "sendDevicePowerCommand failed: ${e.message}")
            Result.failure(e)
        }
    }

    private fun requireSafePathSegment(raw: String, label: String): String {
        val clean = raw.trim()
        require(clean.isNotEmpty() && clean.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
            "Invalid $label format"
        }
        return clean
    }

    private suspend fun ensureValidToken(config: TuyaCloudConfig): String {
        val currentToken = cachedToken
        if (currentToken != null &&
            cachedAccessId == config.accessId.trim() &&
            System.currentTimeMillis() < tokenExpiresAtMs
        ) {
            return currentToken
        }
        return authenticate(config.baseUrl, config.accessId, config.accessSecret)
            .getOrThrow()
            .accessToken
    }

    private fun executeSignedRequest(
        method: String,
        baseUrl: String,
        pathAndQuery: String,
        accessId: String,
        accessSecret: String,
        accessToken: String?,
        bodyJson: String?
    ): JSONObject {
        val timestamp = System.currentTimeMillis().toString()
        val nonce = UUID.randomUUID().toString().replace("-", "")
        val bodyBytes = (bodyJson ?: "").toByteArray(Charsets.UTF_8)
        val contentSha256 = sha256Hex(bodyBytes)

        val canonicalUrl = canonicalizeUrl(pathAndQuery)
        val stringToSign = "$method\n$contentSha256\n\n$canonicalUrl"
        val signPayload = accessId + (accessToken ?: "") + timestamp + nonce + stringToSign
        val signature = hmacSha256UpperHex(accessSecret, signPayload)

        val requestBuilder = Request.Builder()
            .url("$baseUrl$pathAndQuery")
            .header("client_id", accessId)
            .header("sign", signature)
            .header("t", timestamp)
            .header("sign_method", "HMAC-SHA256")
            .header("nonce", nonce)

        if (!accessToken.isNullOrBlank()) {
            requestBuilder.header("access_token", accessToken)
        }

        if (method == "POST" || method == "PUT") {
            val mediaType = "application/json; charset=utf-8".toMediaType()
            requestBuilder.method(method, (bodyJson ?: "{}").toRequestBody(mediaType))
        } else {
            requestBuilder.get()
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (raw.isBlank()) {
                throw IllegalStateException("Empty Tuya response (HTTP ${response.code})")
            }
            return JSONObject(raw)
        }
    }

    private fun canonicalizeUrl(pathAndQuery: String): String {
        val qIndex = pathAndQuery.indexOf('?')
        if (qIndex < 0) return pathAndQuery
        val path = pathAndQuery.substring(0, qIndex)
        val query = pathAndQuery.substring(qIndex + 1)
        if (query.isBlank()) return path
        val sortedParams = query.split("&")
            .filter { it.isNotBlank() }
            .sortedBy { it.substringBefore('=') }
            .joinToString("&")
        return "$path?$sortedParams"
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun hmacSha256UpperHex(secret: String, data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val rawHmac = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return rawHmac.joinToString("") { "%02X".format(it) }
    }

    private fun mapTuyaCategory(raw: String): DeviceCategory = when (raw.lowercase()) {
        "dj", "dd", "dc", "xdd", "fwd" -> DeviceCategory.LAMP
        "sd" -> DeviceCategory.VACUUM
        "sp", "ipc", "camera" -> DeviceCategory.CCTV
        "zn", "yy" -> DeviceCategory.SPEAKER
        "td", "fs" -> DeviceCategory.LIGHT
        "kj", "cs" -> DeviceCategory.AIR_PURIFIER
        "wk", "kt" -> DeviceCategory.THERMOSTAT
        else -> DeviceCategory.LAMP
    }

    private fun estimateWatts(category: DeviceCategory, powerOn: Boolean): Long {
        if (!powerOn) return 0L
        return when (category) {
            DeviceCategory.LAMP -> 14L
            DeviceCategory.VACUUM -> 42L
            DeviceCategory.CCTV -> 8L
            DeviceCategory.SPEAKER -> 12L
            DeviceCategory.LIGHT -> 18L
            DeviceCategory.AIR_PURIFIER -> 38L
            DeviceCategory.THERMOSTAT -> 120L
        }
    }
}
