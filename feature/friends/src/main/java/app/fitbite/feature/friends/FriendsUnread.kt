package app.fitbite.feature.friends

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** 底部「好友」分頁的小紅點文字：有新東西的好友和群組，加上等我回覆的邀請；沒有就是 null。 */
@Composable
fun rememberFriendsBadge(): String? {
    val context = LocalContext.current
    val flow = remember {
        val repo = FriendsRepository.getInstance(context)
        if (!repo.available) {
            flowOf(0)
        } else {
            combine(repo.friendships, repo.inbox, repo.lastMessages, repo.groups, ChatReadState.version) { friendships, inbox, last, groups, _ ->
                val now = System.currentTimeMillis()
                friendships.count { f ->
                    if (!f.accepted) return@count f.incoming
                    inbox.any { it.fromUid == f.otherUid && !it.read } ||
                        FriendTimeline.isUnread(last[f.otherUid], ChatReadState.readAt(context, f.otherUid), now)
                } + groups.count { FriendTimeline.isUnread(last[it.id], ChatReadState.readAt(context, it.id), now) }
            }
        }
    }
    val unread by flow.collectAsState(initial = 0)
    return app.fitbite.core.domain.InboxBadge.label(unread)
}
