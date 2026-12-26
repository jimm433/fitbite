package app.fitbite.core.domain

import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.MealType

/**
 * 每個人的預設好友：自己的夥伴。只在手機本機算出來，不是真的帳號，
 * 所以不進 [FriendStatus] 清單，也不會算進好友數、徽章、挑戰或排名。
 */
data class PetFriend(
    val mascot: Mascot,
    val level: Int,
    val bondStage: String,
    val action: MascotAction,
    val line: String,
    val pettedToday: Boolean,
) {
    companion object {
        /** [hour] 是換算過作息的鐘點；[petDays] 是摸摸的累積天數。 */
        fun of(
            mascot: Mascot,
            loggedDays: Int,
            petDays: Int,
            pettedToday: Boolean,
            mealsLogged: Set<MealType>,
            waterMl: Int,
            waterGoalMl: Int,
            hour: Int,
        ): PetFriend {
            val needs = PetCare.needs(mealsLogged, waterMl, waterGoalMl, steps = null)
            val missing = needs.filterNot { it.done }
            val night = MascotMood.pick(hour, 0, 0).takeIf { it.action == MascotAction.SLEEP }
            return PetFriend(
                mascot = mascot,
                level = PetGrowth.of(loggedDays).level,
                bondStage = PetCare.bond(petDays).stage,
                action = when {
                    night != null -> night.action
                    missing.isEmpty() -> MascotAction.CHEER
                    missing.size == needs.size && hour < 10 -> MascotAction.WAVE
                    missing.first().key == "meal" -> MascotAction.MEAL
                    else -> MascotAction.WATER
                },
                line = night?.message ?: PetCare.line(mascot.nameZh, needs, hour),
                pettedToday = pettedToday,
            )
        }
    }
}
