package app.fitbite.core.domain

/** 好友通知分類：讓使用者自己關掉不想收的類型。好友邀請不在分類裡，永遠會通知。 */
enum class FriendNotifyKind(val label: String, val desc: String, val ids: Set<Int>) {
    MESSAGES("留言", "好友傳來的聊天訊息", setOf(4101)),
    INTERACTIONS("收到的互動", "加油、提醒記錄、晚安、早餐叫醒等", setOf(4100, 4109)),
    CHALLENGES("挑戰", "挑戰邀請、提醒、最後一天、全員完成", setOf(4102, 4104, 4105, 4110, 4114)),
    CELEBRATIONS("生日、紀念日、節日", "好友生日、好友紀念日、聖誕、新年與年末道謝", setOf(4108, 4113, 4117, 4118, 4122, 4125, 4126)),
    FRIEND_NEWS("好友近況", "里程碑、一起記錄、歡迎回來、好友的小目標、今日一問、互相關心里程碑", setOf(4103, 4107, 4111, 4116, 4119, 4120, 4128, 4129, 4131)),
    GENTLE("溫和提醒", "好久不見、一起記錄快斷了、選小目標、一起早點睡、週日辛苦了、好友累了、互相關心快斷了", setOf(4112, 4115, 4121, 4123, 4124, 4127, 4130)),
    ;

    companion object {
        fun of(id: Int): FriendNotifyKind? = entries.firstOrNull { id in it.ids }

        /** 夜間勿擾：晚上 11 點到早上 7 點。 */
        fun isQuietHour(hour: Int): Boolean = hour >= 23 || hour < 7

        /** 「今天先安靜」：只在按下的那一天有效，隔天自動恢復。 */
        fun isSnoozed(snoozeDay: Long?, today: Long): Boolean = snoozeDay != null && snoozeDay == today
    }
}
