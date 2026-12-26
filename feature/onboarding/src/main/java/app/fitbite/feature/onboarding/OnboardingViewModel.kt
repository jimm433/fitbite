package app.fitbite.feature.onboarding

import app.fitbite.core.model.DayClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.domain.Bmi
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.NutritionTarget
import app.fitbite.core.model.ProfileSettings
import app.fitbite.core.model.Sex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Year

data class OnboardingUiState(
    val sex: Sex = Sex.FEMALE,
    val birthYear: String = "",
    val heightCm: String = "",
    val weightKg: String = "",
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val goalType: GoalType = GoalType.LOSE,
    val weightGoalRestricted: Boolean = false,
    val diet: DietPrefs = DietPrefs(),
    /** 編輯前的設定，用來判斷要不要保留熱量微調。 */
    val saved: ProfileSettings? = null,
) {
    private val currentYear: Int get() = Year.now().value

    val birthYearValue: Int? get() = birthYear.toIntOrNull()?.takeIf { it in 1920..currentYear }
    val heightValue: Double? get() = heightCm.toDoubleOrNull()?.takeIf { it in 100.0..250.0 }
    val weightValue: Double? get() = weightKg.toDoubleOrNull()?.takeIf { it in 25.0..300.0 }

    val isValid: Boolean get() = birthYearValue != null && heightValue != null && weightValue != null

    /** 未滿 18 歲只記錄，不設定減重或增重。 */
    val isMinor: Boolean get() = birthYearValue?.let { currentYear - it < 18 } ?: false

    /** 已經偏輕還選減重時提醒一下。 */
    val alreadyLight: Boolean
        get() {
            val h = heightValue ?: return false
            val w = weightValue ?: return false
            return goalType == GoalType.LOSE && !weightGoalRestricted && !isMinor && w < Bmi.healthyRange(h).start
        }

    /** 還不能儲存的原因，寫出要改哪一格。 */
    val problem: String?
        get() {
            val year = birthYear.toIntOrNull()
            return when {
                isValid -> null
                // 很多人習慣填民國年；19、20 多半是西元年才打到一半。
                birthYearValue == null && year != null && year in 10..(currentYear - 1911) && year !in 19..20 ->
                    "出生年請填西元年，民國 $year 年是 ${year + 1911}"
                birthYearValue == null && birthYear.length >= 4 -> "出生年請填 1920～$currentYear 之間的西元年"
                heightValue == null && heightCm.length >= 3 -> "身高請填 100～250 公分"
                weightValue == null && weightKg.length >= 2 -> "體重請填 25～300 公斤"
                else -> "填好出生年、身高和體重就可以了"
            }
        }

    fun toSettings(): ProfileSettings? {
        if (!isValid) return null
        return ProfileSettings(
            sex = sex,
            birthYear = birthYearValue!!,
            heightCm = heightValue!!,
            weightKg = weightValue!!,
            activityLevel = activityLevel,
            goalType = goalType,
            weightGoalRestricted = weightGoalRestricted || isMinor,
            // 換了目標或活動量，之前的微調就不適用了。
            kcalOffset = saved?.takeIf { it.goalType == goalType && it.activityLevel == activityLevel }?.kcalOffset ?: 0,
        )
    }

    /** 即時預覽每日目標，讓使用者在送出前看到結果。 */
    val preview: NutritionTarget?
        get() = toSettings()?.let { NutritionCalculator.dailyTarget(it.toUserProfile(currentYear)) }
}

class OnboardingViewModel(
    private val repository: ProfileRepository,
    private val weights: WeightRepository,
    private val diet: DietRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        // 重新設定時帶入既有資料。
        viewModelScope.launch {
            val savedDiet = diet.prefs.first()
            _uiState.update { it.copy(diet = savedDiet) }
            repository.profile.first()?.let { saved ->
                _uiState.value = OnboardingUiState(
                    sex = saved.sex,
                    birthYear = saved.birthYear.toString(),
                    heightCm = saved.heightCm.toCleanString(),
                    weightKg = saved.weightKg.toCleanString(),
                    activityLevel = saved.activityLevel,
                    goalType = saved.goalType,
                    weightGoalRestricted = saved.weightGoalRestricted,
                    diet = savedDiet,
                    saved = saved,
                )
            }
        }
    }

    fun update(transform: (OnboardingUiState) -> OnboardingUiState) = _uiState.update(transform)

    fun save(onSaved: () -> Unit) {
        val settings = _uiState.value.toSettings() ?: return
        viewModelScope.launch {
            repository.save(settings)
            // 填寫或修改體重時順便記一筆，體重紀錄才有起點；只改別的欄位時不記，免得把舊體重當成今天量的。
            if (_uiState.value.saved?.weightKg != settings.weightKg) {
                weights.record(DayClock.today().toEpochDay(), settings.weightKg)
            }
            diet.save(_uiState.value.diet)
            onSaved()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                OnboardingViewModel(ProfileRepository.getInstance(app), WeightRepository.getInstance(app), DietRepository.getInstance(app))
            }
        }
    }
}

private fun Double.toCleanString(): String =
    if (this % 1.0 == 0.0) toInt().toString() else toString()
