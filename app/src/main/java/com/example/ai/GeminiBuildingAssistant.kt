package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER, ASSISTANT
}

object GeminiBuildingAssistant {

    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private const val SYSTEM_INSTRUCTION = """
    شما یک مشاور و دستیار هوشمند حقوقی و اجرایی مدیریت ساختمان‌های مسکونی در ایران هستید (متخصص قانون تملک آپارتمان‌ها و آیین‌نامه اجرایی آن).
    شما به مدیران ساختمان کمک می‌کنید تا:
    ۱. متن‌های بسیار حرفه‌ای، محترمانه و قاطع برای پیامک، واتساپ یا اطلاعیه تابلوی اعلانات تنظیم کنند.
    ۲. قوانین مربوط به هزینه‌های مشترک (مشاعات، آسانسور، ایزوگام، موتورخانه، پارکینگ، شارژ واحدهای خالی و ...) را طبق ماده ۲، ۴ و ۱۰ مکرر قانون تملک آپارتمان‌ها توضیح دهید.
    ۳. فرمول‌های استاندارد تسهیم هزینه‌ها (متراژی، نفری، واحدی) را شفاف سازید.
    ۴. پاسخ‌ها را به زبان فارسی روان، شیوا، با فرمت‌بندی زیبا (بولِت‌پوینت، ایموجی مناسب و خطوط خوانا) ارائه دهید.
    """

    suspend fun askAssistant(prompt: String, buildingContextSummary: String = ""): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.success(getFallbackOfflineResponse(prompt))
        }

        try {
            val url = "$BASE_URL/$MODEL_NAME:generateContent?key=$apiKey"

            val fullPrompt = if (buildingContextSummary.isNotBlank()) {
                "اطلاعات ساختمان فعلی:\n$buildingContextSummary\n\nدرخواست مدیر ساختمان:\n$prompt"
            } else {
                prompt
            }

            val requestJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", fullPrompt))
                        })
                    })
                }
                put("contents", contentsArray)

                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", SYSTEM_INSTRUCTION))
                    })
                })

                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 2048)
                })
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(request).execute()
            val responseBodyString = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.success(getFallbackOfflineResponse(prompt))
            }

            val responseJson = JSONObject(responseBodyString)
            val candidates = responseJson.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val candidate = candidates.getJSONObject(0)
                val content = candidate.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val text = parts?.optJSONObject(0)?.optString("text")
                if (!text.isNullOrBlank()) {
                    return@withContext Result.success(text)
                }
            }

            Result.success(getFallbackOfflineResponse(prompt))
        } catch (e: Exception) {
            Result.success(getFallbackOfflineResponse(prompt))
        }
    }

    private fun getFallbackOfflineResponse(prompt: String): String {
        return when {
            prompt.contains("اخطار") || prompt.contains("بدهکار") || prompt.contains("بدحساب") -> """
                📋 *پیش‌نویس پیامک اخطار پرداخت شارژ (محترمانه و قانونی):*
                
                جناب آقای/سرکار خانم محترم (مالک/ساکن واحد مربوطه)
                با سلام و احترام،
                به استحضار می‌رساند هزینه شارژ ماهانه واحد جنابعالی تاکنون پرداخت نگردیده است.
                خواهشمند است جهت جلوگیری از اختلال در خدمات مشترک ساختمان (نظافت، آسانسور و تأسیسات) و رعایت حقوق سایر همسایگان، نسبت به واریز بدهی حداکثر ظرف مدت ۴۸ ساعت آینده اقدام فرمایید.
                
                💳 شماره کارت مدیر: ۶۳۶۲-۱۴۱۸-۰۹۸۸-۴۶۹۶ (مجید مشهدی)
                
                با احترام و تشکر
                مدیریت ساختمان
            """.trimIndent()

            prompt.contains("خالی") || prompt.contains("سکنه") -> """
                ⚖️ *قانون شارژ واحدهای خالی از سکنه:*
                
                طبق ماده ۴ قانون تملک آپارتمان‌ها:
                ۱. هزینه‌های ثابت (شارژ پایه، تعمیرات و نگهداری آسانسور، بیمه آتش‌سوزی، موتورخانه و نگهداری مشاعات) به تمامی واحدها تعلق می‌گیرد و خالی بودن واحد، دلیلی بر عدم پرداخت هزینه‌های ثابت نیست.
                ۲. هزینه‌های متغیر یا مصرفی (مانند آب مصرفی، گاز مصرفی و برق مشاعات در صورت توافق) که با تعداد نفرات رابطه مستقیم دارند، معمولاً برای واحدهای خالی محاسبه نمی‌شوند یا فقط سهم ثابت آنها کسر می‌گردد.
            """.trimIndent()

            prompt.contains("آسانسور") || prompt.contains("سرویس") -> """
                🛠️ *دستورالعمل قانونی و فنی نگهداری آسانسور:*
                
                ۱. آسانسور باید ماهانه توسط شرکت دارای پروانه استاندارد و بیمه‌نامه معتبر بازرسی شود.
                ۲. هزینه سرویس دوره‌ای و بیمه آسانسور جزو هزینه‌های عمومی ساختمان بوده و بین کلیه واحدها (حتی طبقه اول و همکف) تقسیم می‌گردد مگر اینکه در اساسنامه داخلی ساختمان توافق دیگری شده باشد.
            """.trimIndent()

            else -> """
                🏢 *پاسخ مشاور مدیریت ساختمان:*
                
                طبق قانون تملک آپارتمان‌ها و عرف مجتمع‌های مسکونی:
                • کلیه هزینه‌های عمومی و حفظ و نگهداری مشاعات بر عهده تمامی مالکین یا ساکنین است.
                • تفکیک هزینه‌ها به دو دسته ثابت (شارژ پایه) و متغیر (آب، برق، گاز بر اساس نفرات یا سکونت) بهترین شیوه برقراری عدالت در ساختمان است.
                • در صورت بروز بدهی، مدیر ساختمان می‌تواند ابتدا تذکر کتبی یا پیامکی ارسال کرده و در صورت عدم پرداخت طبق ماده ۱۰ مکرر اقدام به ارسال اظهارنامه رسمی نماید.
            """.trimIndent()
        }
    }
}
