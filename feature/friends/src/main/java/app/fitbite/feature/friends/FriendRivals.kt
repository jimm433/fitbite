package app.fitbite.feature.friends

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.FriendNicknames
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.FriendNickname
import kotlinx.coroutines.flow.flowOf

/** 可以拿來練習對戰的朋友夥伴；暫停分享的朋友不列。 */
@Composable
fun rememberFriendRivals(): List<Battle.Rival> {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    val friends by remember { if (repo.available) repo.friendStatuses else flowOf(emptyList()) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val nicknames by remember { FriendNicknames.getInstance(context) }.all.collectAsStateWithLifecycle()
    return friends.filterNot { it.paused }.map { Battle.Rival(FriendNickname.display(it.name, nicknames[it.uid]), mascotOf(it.mascot), it.petLevel) }
}
