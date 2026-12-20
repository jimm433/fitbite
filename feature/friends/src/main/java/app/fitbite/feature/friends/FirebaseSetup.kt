package app.fitbite.feature.friends

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.json.JSONObject

/**
 * 不用 google-services Gradle 外掛：直接讀 assets/google-services.json 初始化 Firebase。
 * 檔案不存在時好友功能顯示「尚未開通」，其他功能照常。
 */
internal object FirebaseSetup {
    private const val CONFIG_ASSET = "google-services.json"

    data class Config(val options: FirebaseOptions, val webClientId: String?)

    @Volatile private var cached: Config? = null
    @Volatile private var checked = false

    /** 初始化並回傳設定；沒有設定檔或格式不對時回 null。 */
    fun init(context: Context): Config? {
        if (checked) return cached
        synchronized(this) {
            if (checked) return cached
            val config = try {
                val text = context.assets.open(CONFIG_ASSET).bufferedReader().use { it.readText() }
                parse(text, context.packageName)
            } catch (_: Exception) {
                null
            }
            if (config != null && FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context.applicationContext, config.options)
            }
            cached = config
            checked = true
            return config
        }
    }

    private fun parse(text: String, packageName: String): Config? {
        val root = JSONObject(text)
        val projectInfo = root.getJSONObject("project_info")
        val clients = root.getJSONArray("client")
        val client = (0 until clients.length())
            .map { clients.getJSONObject(it) }
            .firstOrNull {
                it.getJSONObject("client_info").getJSONObject("android_client_info")
                    .optString("package_name") == packageName
            } ?: return null
        val appId = client.getJSONObject("client_info").getString("mobilesdk_app_id")
        val apiKey = client.getJSONArray("api_key").getJSONObject(0).getString("current_key")
        // client_type 3 是「網頁用戶端」，Google 登入需要它的 ID。
        var webClientId: String? = null
        client.optJSONArray("oauth_client")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optInt("client_type") == 3) webClientId = o.getString("client_id")
            }
        }
        if (webClientId == null) {
            client.optJSONObject("services")?.optJSONObject("appinvite_service")
                ?.optJSONArray("other_platform_oauth_client")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        if (o.optInt("client_type") == 3) webClientId = o.getString("client_id")
                    }
                }
        }
        val options = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .setProjectId(projectInfo.getString("project_id"))
            .setGcmSenderId(projectInfo.optString("project_number"))
            .setStorageBucket(projectInfo.optString("storage_bucket"))
            .build()
        return Config(options, webClientId)
    }
}
