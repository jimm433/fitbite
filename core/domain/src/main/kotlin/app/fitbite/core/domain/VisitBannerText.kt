package app.fitbite.core.domain

/** 首頁好友來訪橫幅的主句：一定看得出是誰送的。 */
object VisitBannerText {
    fun of(type: FriendInteraction, fromName: String, mascotName: String, text: String): String =
        if (type == FriendInteraction.VISIT) "${fromName}帶著${mascotName}來找你玩！" else "$fromName：$text"
}
