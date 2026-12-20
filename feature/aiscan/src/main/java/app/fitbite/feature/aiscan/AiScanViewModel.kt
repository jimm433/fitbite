package app.fitbite.feature.aiscan

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.MealScan
import app.fitbite.core.model.MealType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

sealed interface ScanPhase {
    data object Idle : ScanPhase
    data object Working : ScanPhase
    data class Result(val items: List<MealScan.Item>, val selected: Set<Int>) : ScanPhase
    data class Failed(val message: String) : ScanPhase
    data class Saved(val count: Int, val meal: MealType) : ScanPhase
}

class AiScanViewModel(
    private val app: Application,
    private val settings: AiSettings,
    private val diary: DiaryRepository,
) : ViewModel() {

    private val client = GeminiClient()

    /** null = 讀取中；"" = 尚未設定。 */
    val apiKey: StateFlow<String?> = settings.apiKey
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _phase = MutableStateFlow<ScanPhase>(ScanPhase.Idle)
    val phase: StateFlow<ScanPhase> = _phase.asStateFlow()

    private val _photo = MutableStateFlow<Bitmap?>(null)
    val photo: StateFlow<Bitmap?> = _photo.asStateFlow()

    val meal = MutableStateFlow(DiaryMath.defaultMealType(LocalTime.now().hour))

    fun saveKey(key: String) {
        viewModelScope.launch { settings.setApiKey(key) }
    }

    fun clearKey() {
        viewModelScope.launch { settings.setApiKey(null) }
    }

    fun analyze(uri: Uri) {
        if (_phase.value == ScanPhase.Working) return
        _phase.value = ScanPhase.Working
        viewModelScope.launch {
            _phase.value = try {
                val (bitmap, jpeg) = PhotoLoader.load(app, uri)
                _photo.value = bitmap
                val key = settings.apiKey.first() ?: throw GeminiClient.ScanError.BadKey()
                val items = client.scan(jpeg, key, settings.model.first())
                if (items.isEmpty()) {
                    ScanPhase.Failed("照片裡沒有認出食物，換個角度或光線再拍一次。")
                } else {
                    ScanPhase.Result(items, items.indices.toSet())
                }
            } catch (e: GeminiClient.ScanError) {
                ScanPhase.Failed(e.message.orEmpty())
            } catch (e: Exception) {
                ScanPhase.Failed("讀不到這張照片，換一張試試。")
            }
        }
    }

    fun toggle(index: Int) {
        val r = _phase.value as? ScanPhase.Result ?: return
        _phase.value = r.copy(selected = if (index in r.selected) r.selected - index else r.selected + index)
    }

    fun addToDiary() {
        val r = _phase.value as? ScanPhase.Result ?: return
        val chosen = r.items.filterIndexed { i, _ -> i in r.selected }
        if (chosen.isEmpty()) return
        val mealType = meal.value
        viewModelScope.launch {
            val day = LocalDate.now().toEpochDay()
            val now = System.currentTimeMillis()
            chosen.forEachIndexed { i, item -> diary.add(MealScan.toEntry(item, mealType, day, now + i)) }
            _phase.value = ScanPhase.Saved(chosen.size, mealType)
        }
    }

    fun reset() {
        _phase.value = ScanPhase.Idle
        _photo.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                AiScanViewModel(app, AiSettings(app), DiaryRepository.getInstance(app))
            }
        }
    }
}
