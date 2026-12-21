package app.fitbite.core.domain

import app.fitbite.core.model.MascotAction

/** 好友卡上的夥伴依好友今天的狀態換動作，一眼就知道好友在幹嘛。 */
object FriendPetAction {
    fun of(friend: FriendStatus, today: Long, hour: Int): MascotAction = when {
        friend.paused -> MascotAction.SLEEP
        Birthday.isToday(friend.birthday, today) -> MascotAction.REWARD
        FriendSquad.milestoneOf(friend, today) != null -> MascotAction.REWARD
        friend.mealsOn(today).isNotEmpty() -> MascotAction.MEAL
        friend.loggedOn(today) && friend.waterDoneOn(today) -> MascotAction.CHEER
        friend.waterDoneOn(today) -> MascotAction.WATER
        friend.loggedOn(today) -> MascotAction.CHEER
        hour >= 23 || hour < 6 -> MascotAction.SLEEP
        else -> MascotAction.WAVE
    }
}
