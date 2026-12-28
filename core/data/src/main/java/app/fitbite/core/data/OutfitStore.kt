package app.fitbite.core.data

import android.content.Context
import app.fitbite.core.model.Coat
import app.fitbite.core.model.Outfit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 夥伴現在的裝扮，存在本機。 */
class OutfitStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("outfit", Context.MODE_PRIVATE)
    private val _outfit = MutableStateFlow(
        Outfit(
            hat = Outfit.Hat.entries.firstOrNull { it.name == prefs.getString("hat", null) } ?: Outfit.Hat.NONE,
            scarf = Outfit.Scarf.entries.firstOrNull { it.name == prefs.getString("scarf", null) } ?: Outfit.Scarf.GREEN,
            prop = Outfit.Prop.entries.firstOrNull { it.name == prefs.getString("prop", null) } ?: Outfit.Prop.NONE,
            coats = prefs.getString("coats", null).orEmpty().split(',').mapNotNull { name -> Coat.entries.firstOrNull { it.name == name } }.toSet(),
        ),
    )
    val outfit: StateFlow<Outfit> = _outfit.asStateFlow()

    fun wear(outfit: Outfit) {
        prefs.edit()
            .putString("hat", outfit.hat.name)
            .putString("scarf", outfit.scarf.name)
            .putString("prop", outfit.prop.name)
            .putString("coats", outfit.coats.joinToString(",") { it.name })
            .apply()
        _outfit.value = outfit
    }

    companion object {
        @Volatile
        private var instance: OutfitStore? = null

        fun getInstance(context: Context): OutfitStore =
            instance ?: synchronized(this) { instance ?: OutfitStore(context.applicationContext).also { instance = it } }
    }
}
