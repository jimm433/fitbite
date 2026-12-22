package app.fitbite.core.domain

/** 發起挑戰時推薦一種：只看好友願意分享的狀態（有沒有記錄、喝水有沒有達標），不看飲食數字。 */
object ChallengeSuggestion {
    data class Suggestion(val type: Challenge.Type, val reason: String)

    fun of(friends: List<FriendStatus>, today: Long): Suggestion {
        val active = friends.filterNot { it.paused }
        if (active.isEmpty()) return Suggestion(Challenge.Type.LOG, "從最簡單的「一起記錄」開始吧")
        val half = (active.size + 1) / 2
        val quiet = active.count { (it.lastLoggedDay ?: Long.MIN_VALUE) < today - 1 }
        if (quiet >= half) return Suggestion(Challenge.Type.LOG, "最近有些好友比較少記錄，一起把習慣找回來")
        val dry = active.count { it.waterDoneDay != today && it.waterDoneDay != today - 1 }
        if (dry >= half) return Suggestion(Challenge.Type.WATER, "大家最近比較少喝水達標，一起多喝水")
        return Suggestion(Challenge.Type.BREAKFAST, "大家都有在記錄，試試一起好好吃早餐")
    }
}
