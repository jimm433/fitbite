package app.fitbite.core.data

import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.model.Food
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 用條碼查包裝食品的營養標示。資料來自 Open Food Facts（免費、公開的食品資料庫），
 * 只送出條碼本身，不帶任何個人資料。
 */
object BarcodeLookup {
    sealed interface Result {
        data class Found(val food: Food) : Result
        /** 資料庫裡沒有這個商品，或沒有熱量資料。 */
        data object NotFound : Result
        /** 沒有網路或連線失敗。 */
        data object Offline : Result
    }

    private const val FIELDS = "product_name,product_name_zh,product_name_zh-TW,brands,serving_size,serving_quantity,nutriments"

    suspend fun lookup(code: String): Result = withContext(Dispatchers.IO) {
        val conn = try {
            (URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=$FIELDS").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "FitBite/1.0 (Android; personal diet diary)")
            }
        } catch (e: Exception) {
            return@withContext Result.Offline
        }
        try {
            val code200 = conn.responseCode
            if (code200 == 404) return@withContext Result.NotFound
            if (code200 !in 200..299) return@withContext Result.Offline
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            if (json.optInt("status", 0) != 1) return@withContext Result.NotFound
            val p = json.optJSONObject("product") ?: return@withContext Result.NotFound
            val n = p.optJSONObject("nutriments") ?: return@withContext Result.NotFound
            val name = listOf("product_name_zh-TW", "product_name_zh", "product_name")
                .map { p.optString(it) }.firstOrNull { it.isNotBlank() }
            val serving = p.optDouble("serving_quantity").takeIf { !it.isNaN() }
                ?: BarcodeFood.parseServingGrams(p.optString("serving_size"))
            val food = BarcodeFood.toFood(
                code = code,
                name = name,
                brand = p.optString("brands").substringBefore(','),
                kcal100 = n.num("energy-kcal_100g"),
                kj100 = n.num("energy-kj_100g") ?: n.num("energy_100g"),
                protein100 = n.num("proteins_100g"),
                fat100 = n.num("fat_100g"),
                carb100 = n.num("carbohydrates_100g"),
                sugar100 = n.num("sugars_100g"),
                fiber100 = n.num("fiber_100g"),
                sodium100g = n.num("sodium_100g"),
                servingG = serving,
            )
            if (food == null) Result.NotFound else Result.Found(food)
        } catch (e: Exception) {
            Result.Offline
        } finally {
            conn.disconnect()
        }
    }

    private fun JSONObject.num(key: String): Double? =
        if (has(key)) optDouble(key).takeIf { !it.isNaN() } else null
}
