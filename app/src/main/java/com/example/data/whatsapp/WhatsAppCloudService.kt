package com.example.data.whatsapp

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.data.model.WhatsAppDeliveryStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WhatsAppDispatchResult(
    val status: WhatsAppDeliveryStatus,
    val formattedMessage: String,
    val gatewayMessageId: String? = null,
    val errorReason: String? = null
)

class WhatsAppCloudService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val CONFIGURED_SENDER_NUMBER = "DEAL FIX Official Desk"
        const val TEMPLATE_NAME = "dealfix_welcome"
        private const val TAG = "WhatsAppCloud"

        fun formatWelcomeMessage(
            template: String,
            userName: String,
            memberId: String,
            city: String,
            state: String,
            websiteUrl: String
        ): String {
            return template
                .replace("[USER NAME]", userName.ifBlank { "Member" })
                .replace("[MEMBER ID]", memberId.ifBlank { "Pending" })
                .replace("[CITY, STATE]", listOf(city, state).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "India" })
                .replace("[WEBSITE URL]", websiteUrl.ifBlank { "https://dealfix.in" })
        }

        fun normalizeIndianE164Digits(mobile: String): String {
            val digits = mobile.filter { it.isDigit() }
            return when {
                digits.length == 10 -> "91$digits"
                digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
                else -> digits
            }
        }
    }

    private fun cleanSecret(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty() || trimmed.startsWith("MY_WHATSAPP_") || trimmed == "null") "" else trimmed
    }

    fun isConfigured(): Boolean =
        cleanSecret(BuildConfig.WHATSAPP_PHONE_NUMBER_ID).isNotEmpty() &&
            cleanSecret(BuildConfig.WHATSAPP_ACCESS_TOKEN).isNotEmpty()

    suspend fun sendWelcomeMessage(
        profile: UserProfile,
        config: PlatformConfig
    ): WhatsAppDispatchResult = withContext(Dispatchers.IO) {
        val cityState = listOf(profile.city, profile.state).filter { it.isNotBlank() }.joinToString(", ")
        val messageBody = formatWelcomeMessage(
            template = config.whatsappTemplate,
            userName = profile.displayName,
            memberId = profile.memberId,
            city = profile.city,
            state = profile.state,
            websiteUrl = config.websiteUrl
        )

        if (!profile.mobileVerified) {
            return@withContext WhatsAppDispatchResult(
                status = WhatsAppDeliveryStatus.FAILED,
                formattedMessage = messageBody,
                errorReason = "Mobile number must be verified before sending WhatsApp welcome message."
            )
        }
        if (!profile.whatsappConsent) {
            return@withContext WhatsAppDispatchResult(
                status = WhatsAppDeliveryStatus.FAILED,
                formattedMessage = messageBody,
                errorReason = "User has not accepted WhatsApp communication consent."
            )
        }

        val phoneNumberId = cleanSecret(BuildConfig.WHATSAPP_PHONE_NUMBER_ID)
        val accessToken = cleanSecret(BuildConfig.WHATSAPP_ACCESS_TOKEN)
        if (phoneNumberId.isEmpty() || accessToken.isEmpty()) {
            return@withContext WhatsAppDispatchResult(
                status = WhatsAppDeliveryStatus.PENDING_CONFIG,
                formattedMessage = messageBody,
                errorReason = "WhatsApp Business Cloud API credentials (WHATSAPP_PHONE_NUMBER_ID / WHATSAPP_ACCESS_TOKEN) are not configured in AI Studio Secrets for $CONFIGURED_SENDER_NUMBER."
            )
        }

        val recipientDigits = normalizeIndianE164Digits(profile.mobileNumber)
        val payload = JSONObject().apply {
            put("messaging_product", "whatsapp")
            put("recipient_type", "individual")
            put("to", recipientDigits)
            put("type", "template")
            put("template", JSONObject().apply {
                put("name", TEMPLATE_NAME)
                put("language", JSONObject().apply { put("code", "en") })
                put("components", JSONArray().apply {
                    put(JSONObject().apply {
                        put("type", "body")
                        put("parameters", JSONArray().apply {
                            put(JSONObject().apply { put("type", "text"); put("text", profile.displayName) })
                            put(JSONObject().apply { put("type", "text"); put("text", profile.memberId) })
                            put(JSONObject().apply { put("type", "text"); put("text", cityState.ifBlank { "India" }) })
                            put(JSONObject().apply { put("type", "text"); put("text", config.websiteUrl) })
                        })
                    })
                })
            })
        }

        val url = "https://graph.facebook.com/v21.0/$phoneNumberId/messages"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return@withContext try {
            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val json = JSONObject(bodyString)
                    val wamid = json.optJSONArray("messages")?.optJSONObject(0)?.optString("id")
                    WhatsAppDispatchResult(
                        status = WhatsAppDeliveryStatus.SENT,
                        formattedMessage = messageBody,
                        gatewayMessageId = wamid
                    )
                } else {
                    val errMsg = try {
                        JSONObject(bodyString).optJSONObject("error")?.optString("message")
                    } catch (_: Exception) {
                        null
                    } ?: "HTTP ${response.code}: ${response.message}"
                    Log.w(TAG, "WhatsApp Cloud API error: $errMsg")
                    WhatsAppDispatchResult(
                        status = WhatsAppDeliveryStatus.FAILED,
                        formattedMessage = messageBody,
                        errorReason = errMsg
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "WhatsApp Cloud API network exception", e)
            WhatsAppDispatchResult(
                status = WhatsAppDeliveryStatus.FAILED,
                formattedMessage = messageBody,
                errorReason = e.localizedMessage ?: "Network error calling WhatsApp Cloud API"
            )
        }
    }
}
