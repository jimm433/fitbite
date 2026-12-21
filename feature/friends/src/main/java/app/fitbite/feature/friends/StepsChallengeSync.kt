package app.fitbite.feature.friends

import android.content.Context
import app.fitbite.core.domain.Challenge
import app.fitbite.feature.health.HealthRepository
import app.fitbite.feature.health.HealthState

/** 讀 Health Connect 今天的步數，達標就幫「一起走路」挑戰打勾。只上傳「有沒有達標」，不上傳步數。 */
internal object StepsChallengeSync {
    suspend fun run(context: Context) {
        try {
            val state = HealthRepository(context.applicationContext).load()
            if (state is HealthState.Connected && Challenge.stepsDone(state.today.steps)) {
                FriendsRepository.getInstance(context).markStepsDoneToday()
            }
        } catch (_: Exception) {
            // 沒授權、背景不能讀或離線：下次打開好友頁再試。
        }
    }
}
