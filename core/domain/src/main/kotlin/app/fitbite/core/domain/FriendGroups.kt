package app.fitbite.core.domain

/** 幫好友分組（家人、同事…），只存在自己手機，用來篩選好友清單。 */
object FriendGroups {
    val PRESETS = listOf("家人", "朋友", "同事", "同學")

    /** 清單上方的篩選選項：「全部」加上有人用到的分組（照預設順序）；都沒分組就不顯示。 */
    fun filterOptions(groups: Map<String, String>): List<String> {
        val used = groups.values.toSet()
        val options = PRESETS.filter { it in used }
        return if (options.isEmpty()) emptyList() else listOf(ALL) + options
    }

    fun filter(friends: List<FriendStatus>, groups: Map<String, String>, selected: String?): List<FriendStatus> =
        if (selected == null || selected == ALL) friends else friends.filter { groups[it.uid] == selected }

    /** 選了某個分組時顯示的一句：「家人今天 2/3 位記錄了」，暫停分享的不算；全員都記了換成鼓勵句。 */
    fun todayLine(friends: List<FriendStatus>, today: Long, group: String?): String? {
        if (group == null || group == ALL) return null
        val sharing = friends.filter { !it.paused }
        if (sharing.isEmpty()) return null
        val logged = sharing.count { it.loggedOn(today) }
        return if (logged == sharing.size) "${group}今天全員都記錄了 🎉"
        else "${group}今天 $logged/${sharing.size} 位記錄了"
    }

    /** 今天全員（至少 2 位、暫停分享的不算）都記錄了的分組，照預設順序。 */
    fun allLoggedGroups(friends: List<FriendStatus>, groups: Map<String, String>, today: Long): List<String> =
        PRESETS.filter { g ->
            val sharing = friends.filter { groups[it.uid] == g && !it.paused }
            sharing.size >= 2 && sharing.all { it.loggedOn(today) }
        }

    const val ALL = "全部"
}
