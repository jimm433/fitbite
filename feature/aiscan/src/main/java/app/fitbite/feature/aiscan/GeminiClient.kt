package app.fitbite.feature.aiscan

import android.util.Base64
import app.fitbite.core.domain.MealScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 直接呼叫 Gemini API（generateContent），不經過自己的伺服器。 */
internal class GeminiClient {

    sealed class ScanError(message: String) : Exception(message) {
        class BadKey : ScanError("API 金鑰無效，請重新設定。")
        class Quota : ScanError("今天的免費額度可能用完了，稍後再試。")
        class Network : ScanError("連不上網路，請確認連線後再試。")
        class Other(detail: String) : ScanError("辨識失敗：$detail")
    }

    suspend fun scan(jpeg: ByteArray, apiKey: String, model: String): List<MealScan.Item> = withContext(Dispatchers.IO) {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            conn.outputStream.use { it.write(requestBody(jpeg).toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            when {
                code == 400 && text.contains("API_KEY", ignoreCase = true) -> throw ScanError.BadKey()
                code == 401 || code == 403 -> throw ScanError.BadKey()
                code == 429 -> throw ScanError.Quota()
                code !in 200..299 -> throw ScanError.Other(errorMessage(text) ?: "HTTP $code")
            }
            MealScan.clean(parse(text))
        } catch (e: ScanError) {
            throw e
        } catch (e: IOException) {
            throw ScanError.Network()
        } catch (e: Exception) {
            throw ScanError.Other(e.message ?: e.javaClass.simpleName)
        } finally {
            conn.disconnect()
        }
    }

    private fun requestBody(jpeg: ByteArray): JSONObject {
        val number = JSONObject().put("type", "NUMBER")
        val item = JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("name", JSONObject().put("type", "STRING"))
                    .put("grams", number)
                    .put("kcal", number)
                    .put("protein_g", number)
                    .put("carb_g", number)
                    .put("fat_g", number),
            )
            .put("required", JSONArray(listOf("name", "grams", "kcal", "protein_g", "carb_g", "fat_g")))
        return JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", MealScan.PROMPT))
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", Base64.encodeToString(jpeg, Base64.NO_WRAP)),
                                ),
                            ),
                    ),
                ),
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", JSONObject().put("type", "ARRAY").put("items", item)),
            )
    }

    private fun parse(body: String): List<MealScan.RawItem> {
        val parts = JSONObject(body)
            .optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts") ?: return emptyList()
        val text = (0 until parts.length()).joinToString("") { parts.optJSONObject(it)?.optString("text").orEmpty() }
        val array = JSONArray(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```"))
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            MealScan.RawItem(
                name = o.optString("name").takeIf { it.isNotBlank() },
                grams = o.optNumber("grams"),
                kcal = o.optNumber("kcal"),
                proteinG = o.optNumber("protein_g"),
                carbG = o.optNumber("carb_g"),
                fatG = o.optNumber("fat_g"),
            )
        }
    }

    private fun JSONObject.optNumber(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null

    private fun errorMessage(body: String): String? =
        runCatching { JSONObject(body).getJSONObject("error").getString("message") }.getOrNull()?.take(120)
}
