package app.fitbite.feature.friends

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** 底部「好友」分頁的小紅點文字（還沒看過的好友互動數）；沒有就是 null。 */
@Composable
fun rememberFriendsBadge(): String? {
    val context = LocalContext.current
    val flow = remember {
        val repo = FriendsRepository.getInstance(context)
        if (!repo.available) flowOf(0) else repo.inbox.map { list -> list.count { !it.read } }
    }
    val unread by flow.collectAsState(initial = 0)
    return app.fitbite.core.domain.InboxBadge.label(unread)
}
